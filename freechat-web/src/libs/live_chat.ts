export interface LiveVoiceOption {
  id: string;
  name: string;
  languages: string[];
  description?: string;
}

export interface LiveModelCapability {
  modelId: string;
  provider: string;
  name: string;
  type: string;
  defaultBaseUrl: string;
  supportsAudioInput: boolean;
  supportsVideoInput: boolean;
  supportsScreenShare: boolean;
  supportsClientDelegation: boolean;
  voices: LiveVoiceOption[];
  speechEagernessOptions: string[];
  defaultVoice: string;
  defaultSpeechEagerness: string;
}

export interface LiveParamsConfig {
  baseUrl?: string;
  voice?: string;
  speechEagerness?: 'low' | 'medium' | 'high';
  enableVideoInput?: boolean;
  enableScreenShare?: boolean;
  videoRequiresByok?: boolean;
  idleTimeoutSeconds?: number;
}

export interface LiveBackendFields {
  enableLive?: boolean;
  liveModelId?: string;
  liveApiKeyName?: string;
  liveApiKeyValue?: string;
  liveParams?: string;
  liveInitQuota?: number;
  liveQuotaType?: string;
}

export interface LiveChatContextFields {
  liveApiKeyName?: string;
  liveApiKeyValue?: string;
  liveQuota?: number;
  liveQuotaType?: string;
}

export interface LiveChatSessionFields {
  isLiveEnabled?: boolean;
  liveProvider?: string;
  liveVideoEnabled?: boolean;
  liveScreenEnabled?: boolean;
  isCustomizedLiveApiKeyEnabled?: boolean;
}

export interface ImageChatContextFields {
  imageApiKeyName?: string;
  imageApiKeyValue?: string;
}

export interface ImageChatSessionFields {
  isImageEnabled?: boolean;
  imageProvider?: string;
  isCustomizedImageApiKeyEnabled?: boolean;
}

export interface LiveMemoryUsageFields {
  liveUsageSeconds?: number | string;
}

export interface LiveAdmissionResponse {
  liveId: string;
  runId: string;
  chatId: string;
  generation: number;
  connectionGeneration: number;
  provider: string;
  modelId: string;
  state: string;
  billingMode: 'CHATTER_BYOK' | 'CREATOR_QUOTA';
  reservedSliceSeconds: number;
  deadline?: string;
  answerSdp?: string;
  ephemeralToken?: string;
  wsUrl?: string;
  sessionConfig?: Record<string, unknown>;
  tokenExpiresAt?: string;
  sidebandActive: boolean;
  reused: boolean;
}

export type LiveControlAction =
  | 'stopPlayback'
  | 'cancelTask'
  | 'modifyTask'
  | 'mute'
  | 'video'
  | 'screen'
  | 'close';

export type LiveBackgroundPolicy = 'CONTINUE' | 'CANCEL';

export interface LiveControlCommand {
  commandId: string;
  connectionGeneration: number;
  action: LiveControlAction;
  enabled?: boolean;
  targetTaskRunId?: string;
  expectedTargetVersion?: number;
  newGoal?: string;
  backgroundPolicy?: LiveBackgroundPolicy;
}

export interface LiveMediaTrackLike {
  kind: 'audio' | 'video';
  enabled: boolean;
  stop: () => void;
}

export interface LiveTransportClient {
  sendControl: (
    chatId: string,
    liveId: string,
    command: LiveControlCommand
  ) => Promise<void>;
}

export interface LiveSessionClientState {
  chatId: string;
  liveId: string;
  connectionGeneration: number;
  muted: boolean;
  videoOn: boolean;
  screenOn: boolean;
  playbackActive: boolean;
  closed: boolean;
  quotaWarningRemainingSeconds: number | null;
  quotaExhausted: boolean;
  byokPromptReason: 'LIVE_QUOTA_EXHAUSTED' | 'LIVE_VIDEO_REQUIRES_BYOK' | null;
  activeTaskIds: string[];
}

export function parseLiveParams(raw?: string): LiveParamsConfig {
  if (!raw) {
    return {
      speechEagerness: 'medium',
      enableVideoInput: false,
      enableScreenShare: false,
      videoRequiresByok: true,
      idleTimeoutSeconds: 120,
    };
  }
  try {
    const parsed = JSON.parse(raw) as LiveParamsConfig;
    return {
      baseUrl: parsed.baseUrl || undefined,
      voice: parsed.voice || undefined,
      speechEagerness: parsed.speechEagerness || 'medium',
      enableVideoInput: Boolean(parsed.enableVideoInput),
      enableScreenShare: Boolean(parsed.enableScreenShare),
      videoRequiresByok:
        parsed.videoRequiresByok === undefined
          ? true
          : Boolean(parsed.videoRequiresByok),
      idleTimeoutSeconds: parsed.idleTimeoutSeconds ?? 120,
    };
  } catch {
    return {
      speechEagerness: 'medium',
      enableVideoInput: false,
      enableScreenShare: false,
      videoRequiresByok: true,
      idleTimeoutSeconds: 120,
    };
  }
}

export function formatLiveUsageLabel(
  context?: LiveChatContextFields,
  memoryUsage?: LiveMemoryUsageFields,
  unit = 'min'
): string {
  if (
    context?.liveApiKeyName ||
    context?.liveApiKeyValue ||
    context?.liveQuotaType === 'none' ||
    !context?.liveQuota
  ) {
    return '-';
  }
  const usedSeconds = Number(memoryUsage?.liveUsageSeconds ?? 0);
  const usedMinutes = Math.round((usedSeconds / 60) * 10) / 10;
  const quotaMinutes = Math.round((context.liveQuota / 60) * 10) / 10;
  return `${usedMinutes}/${quotaMinutes} ${unit}`;
}

export async function fetchLiveCapabilities(
  serverUrl: string,
  provider?: string
): Promise<LiveModelCapability[]> {
  const query = provider ? `?provider=${encodeURIComponent(provider)}` : '';
  const url = `${serverUrl || ''}/api/v3/ai/live/capabilities${query}`;
  const resp = await fetch(url, { credentials: 'include' });
  if (!resp.ok) {
    return [];
  }
  return (await resp.json()) as LiveModelCapability[];
}

export function createHttpLiveTransport(serverUrl: string): LiveTransportClient {
  return {
    async sendControl(chatId, liveId, command) {
      const url = `${serverUrl || ''}/api/v3/chat/live/${encodeURIComponent(chatId)}/${encodeURIComponent(liveId)}/control`;
      const resp = await fetch(url, {
        method: 'POST',
        credentials: 'include',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(command),
      });
      if (!resp.ok) {
        const body = await resp.json().catch(() => ({}));
        const err = new Error(body.message || `Live control failed (${resp.status})`) as Error & {
          status?: number;
          errorCode?: string;
        };
        err.status = resp.status;
        err.errorCode = body.errorCode;
        throw err;
      }
    },
  };
}

/**
 * Independent Live session controller enforcing L04 (5 independent controls:
 * stopPlayback / cancelTask / mute / videoOff / close) and L08 (track cleanup & reconnect generation).
 */
export class LiveSessionController {
  private state: LiveSessionClientState;
  private readonly transport: LiveTransportClient;
  private audioTracks: LiveMediaTrackLike[];
  private videoTracks: LiveMediaTrackLike[];
  private seq = 0;

  constructor(
    chatId: string,
    liveId: string,
    connectionGeneration: number,
    transport: LiveTransportClient,
    options?: {
      audioTracks?: LiveMediaTrackLike[];
      videoTracks?: LiveMediaTrackLike[];
      activeTaskIds?: string[];
    }
  ) {
    this.transport = transport;
    this.audioTracks = [...(options?.audioTracks ?? [])];
    this.videoTracks = [...(options?.videoTracks ?? [])];
    this.state = {
      chatId,
      liveId,
      connectionGeneration,
      muted: false,
      videoOn: this.videoTracks.length > 0,
      screenOn: false,
      playbackActive: true,
      closed: false,
      quotaWarningRemainingSeconds: null,
      quotaExhausted: false,
      byokPromptReason: null,
      activeTaskIds: [...(options?.activeTaskIds ?? [])],
    };
  }

  snapshot(): LiveSessionClientState {
    return {
      ...this.state,
      activeTaskIds: [...this.state.activeTaskIds],
    };
  }

  private nextCommandId(): string {
    this.seq += 1;
    return `${this.state.liveId}-cmd-${this.seq}`;
  }

  /** Stops character voice playback only; NEVER cancels background tasks or closes session (L04). */
  async stopPlayback(): Promise<void> {
    this.state.playbackActive = false;
    await this.transport.sendControl(this.state.chatId, this.state.liveId, {
      commandId: this.nextCommandId(),
      connectionGeneration: this.state.connectionGeneration,
      action: 'stopPlayback',
    });
  }

  /** Cancels a specific background task only; NEVER stops voice playback or closes session (L04). */
  async cancelTask(
    targetTaskRunId: string,
    expectedTargetVersion: number
  ): Promise<void> {
    await this.transport.sendControl(this.state.chatId, this.state.liveId, {
      commandId: this.nextCommandId(),
      connectionGeneration: this.state.connectionGeneration,
      action: 'cancelTask',
      targetTaskRunId,
      expectedTargetVersion,
    });
    this.state.activeTaskIds = this.state.activeTaskIds.filter(
      (id) => id !== targetTaskRunId
    );
  }

  /** Mutes/unmutes microphone tracks only; NEVER stops playback, cancels tasks, or closes session (L04). */
  async setMuted(muted: boolean): Promise<void> {
    this.state.muted = muted;
    for (const track of this.audioTracks) {
      track.enabled = !muted;
    }
    await this.transport.sendControl(this.state.chatId, this.state.liveId, {
      commandId: this.nextCommandId(),
      connectionGeneration: this.state.connectionGeneration,
      action: 'mute',
      enabled: muted,
    });
  }

  /** Turns off camera video: MUST call stop() on every video MediaStreamTrack; leaves audio & tasks intact (L04). */
  async videoOff(): Promise<void> {
    for (const track of this.videoTracks) {
      track.stop();
    }
    this.videoTracks = [];
    this.state.videoOn = false;
    await this.transport.sendControl(this.state.chatId, this.state.liveId, {
      commandId: this.nextCommandId(),
      connectionGeneration: this.state.connectionGeneration,
      action: 'video',
      enabled: false,
    });
  }

  /** Closes voice/video session with explicit backgroundPolicy (default CONTINUE preserves tasks, L04). */
  async close(
    backgroundPolicy: LiveBackgroundPolicy = 'CONTINUE',
    targetTaskRunId?: string,
    expectedTargetVersion?: number
  ): Promise<void> {
    for (const track of this.audioTracks) {
      track.stop();
    }
    for (const track of this.videoTracks) {
      track.stop();
    }
    this.audioTracks = [];
    this.videoTracks = [];
    this.state.videoOn = false;
    this.state.screenOn = false;
    this.state.playbackActive = false;
    this.state.closed = true;
    await this.transport.sendControl(this.state.chatId, this.state.liveId, {
      commandId: this.nextCommandId(),
      connectionGeneration: this.state.connectionGeneration,
      action: 'close',
      backgroundPolicy,
      targetTaskRunId,
      expectedTargetVersion,
    });
    if (backgroundPolicy === 'CANCEL' && targetTaskRunId) {
      this.state.activeTaskIds = this.state.activeTaskIds.filter(
        (id) => id !== targetTaskRunId
      );
    }
  }

  /** Handles live.quota_warning / live.quota_exhausted SSE events and maps error codes to BYOK guidance. */
  handleServerEvent(eventType: string, payload?: Record<string, unknown>): void {
    if (eventType === 'live.quota_warning') {
      const rem = Number(payload?.remainingSeconds ?? 30);
      this.state.quotaWarningRemainingSeconds = Number.isFinite(rem) ? rem : 30;
    } else if (eventType === 'live.quota_exhausted') {
      this.state.quotaExhausted = true;
      this.state.byokPromptReason = 'LIVE_QUOTA_EXHAUSTED';
      for (const track of this.audioTracks) {
        track.stop();
      }
      for (const track of this.videoTracks) {
        track.stop();
      }
      this.audioTracks = [];
      this.videoTracks = [];
      this.state.closed = true;
    }
  }

  handleErrorCode(errorCode?: string): void {
    if (
      errorCode === 'LIVE_QUOTA_EXHAUSTED' ||
      errorCode === 'LIVE_VIDEO_REQUIRES_BYOK'
    ) {
      this.state.byokPromptReason = errorCode;
    }
  }

  /** Advances connection generation on reconnect; clears old video tracks (L08). */
  reconnect(newLiveId: string, nextConnectionGeneration: number): void {
    for (const track of this.videoTracks) {
      track.stop();
    }
    this.videoTracks = [];
    this.state = {
      ...this.state,
      liveId: newLiveId,
      connectionGeneration: nextConnectionGeneration,
      videoOn: false,
      screenOn: false,
      closed: false,
      quotaWarningRemainingSeconds: null,
      quotaExhausted: false,
    };
  }
}
