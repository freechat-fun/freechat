import { LiveAdmissionResponse } from './live_chat';

export type LiveCallMode = 'audio' | 'video';

export type LiveCallPhase =
  | 'idle'
  | 'connecting'
  | 'connected'
  | 'reconnecting'
  | 'ended'
  | 'error';

export interface LiveCaptionItem {
  id: string;
  role: 'user' | 'assistant' | 'system';
  text: string;
  timestamp: number;
}

export interface LiveCallError {
  code: string;
  message: string;
  requiresByok?: boolean;
}

export interface LiveCallCallbacks {
  onPhaseChange?: (phase: LiveCallPhase) => void;
  onAdmission?: (admission: LiveAdmissionResponse) => void;
  onLocalStream?: (stream: MediaStream | null) => void;
  onCaption?: (item: LiveCaptionItem) => void;
  onQuotaWarning?: (remainingSeconds: number) => void;
  onAssistantSpeaking?: (speaking: boolean) => void;
  onError?: (error: LiveCallError) => void;
  onEnded?: (reason?: string) => void;
}

export function supportsBrowserMediaDevices(): boolean {
  return (
    typeof navigator !== 'undefined' &&
    typeof navigator.mediaDevices !== 'undefined' &&
    typeof navigator.mediaDevices.getUserMedia === 'function'
  );
}

export function supportsBrowserScreenShare(): boolean {
  return (
    typeof navigator !== 'undefined' &&
    typeof navigator.mediaDevices !== 'undefined' &&
    typeof navigator.mediaDevices.getDisplayMedia === 'function'
  );
}

function randomId(prefix: string): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return `${prefix}_${crypto.randomUUID().replace(/-/g, '')}`;
  }
  return `${prefix}_${Date.now()}_${Math.random().toString(36).slice(2, 10)}`;
}

function extractModelNameFromId(modelId: string): string {
  const withoutProvider = modelId.replace(/^\[[^\]]+\]/, '');
  const pipeIdx = withoutProvider.indexOf('|');
  return pipeIdx >= 0 ? withoutProvider.slice(0, pipeIdx) : withoutProvider;
}

function arrayBufferToBase64(buffer: ArrayBuffer): string {
  const bytes = new Uint8Array(buffer);
  let binary = '';
  const chunkSize = 0x8000;
  for (let i = 0; i < bytes.length; i += chunkSize) {
    binary += String.fromCharCode(
      ...bytes.subarray(i, Math.min(i + chunkSize, bytes.length))
    );
  }
  return btoa(binary);
}

function base64ToInt16Array(base64: string): Int16Array {
  const binary = atob(base64);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) {
    bytes[i] = binary.charCodeAt(i);
  }
  return new Int16Array(bytes.buffer);
}

function downsampleTo16kPcm16(
  input: Float32Array,
  inputSampleRate: number
): Int16Array {
  const targetRate = 16000;
  if (inputSampleRate === targetRate) {
    const out = new Int16Array(input.length);
    for (let i = 0; i < input.length; i++) {
      const s = Math.max(-1, Math.min(1, input[i]));
      out[i] = s < 0 ? s * 0x8000 : s * 0x7fff;
    }
    return out;
  }
  const ratio = inputSampleRate / targetRate;
  const newLength = Math.max(1, Math.round(input.length / ratio));
  const out = new Int16Array(newLength);
  let offsetResult = 0;
  let offsetBuffer = 0;
  while (offsetResult < newLength) {
    const nextOffsetBuffer = Math.min(
      input.length,
      Math.round((offsetResult + 1) * ratio)
    );
    let accum = 0;
    let count = 0;
    for (let i = offsetBuffer; i < nextOffsetBuffer; i++) {
      accum += input[i];
      count++;
    }
    const sample = count > 0 ? accum / count : 0;
    const clamped = Math.max(-1, Math.min(1, sample));
    out[offsetResult] = clamped < 0 ? clamped * 0x8000 : clamped * 0x7fff;
    offsetResult++;
    offsetBuffer = nextOffsetBuffer;
  }
  return out;
}

export class LiveMediaClient {
  private readonly serverUrl: string;
  private readonly chatId: string;
  private readonly providerHint?: string;
  private readonly callbacks: LiveCallCallbacks;

  private phase: LiveCallPhase = 'idle';
  private admission: LiveAdmissionResponse | null = null;
  private localStream: MediaStream | null = null;
  private screenStream: MediaStream | null = null;
  private facingMode: 'user' | 'environment' = 'user';
  private muted = false;
  private videoEnabled = false;
  private screenSharing = false;
  private disposed = false;

  // OpenAI / DashScope WebRTC state
  private pc: RTCPeerConnection | null = null;
  private dataChannel: RTCDataChannel | null = null;
  private remoteAudioEl: HTMLAudioElement | null = null;
  private disconnectGraceTimer: number | null = null;
  private dashScopeChannels: Set<RTCDataChannel> = new Set();
  private dashScopeEventChannel: RTCDataChannel | null = null;
  private dashScopeAudioSender: RTCRtpSender | null = null;
  private dashScopeVideoSender: RTCRtpSender | null = null;
  private dashScopeSessionCreated = false;
  private dashScopeUpdateSent = false;
  private dashScopeMediaStarted = false;
  private dashScopeServerConfigured = false;
  private dashScopeSessionConfig: Record<string, unknown> | null = null;
  private dashScopeAssistantTextById: Map<string, string> = new Map();
  private dashScopeConnectTimer: number | null = null;
  private dashScopeInitFallbackTimer: number | null = null;
  private dashScopeVideoAttachTimer: number | null = null;

  // Google Gemini WebSocket + Audio state
  private geminiWs: WebSocket | null = null;
  private audioCtx: AudioContext | null = null;
  private micSource: MediaStreamAudioSourceNode | null = null;
  private micProcessor: ScriptProcessorNode | null = null;
  private silentGain: GainNode | null = null;
  private nextPlayTime = 0;
  private activeSources: Set<AudioBufferSourceNode> = new Set();

  // Video frame sampler (used for Gemini Live and OpenAI gpt-realtime image frames)
  private frameTimer: number | null = null;
  private frameVideoEl: HTMLVideoElement | null = null;

  // Server metadata SSE (quota warnings / forced cutoff)
  private eventSource: EventSource | null = null;

  // Caption buffer for streaming deltas
  private activeUserCaptionId: string | null = null;
  private activeUserCaptionText = '';
  private activeAssistantCaptionId: string | null = null;
  private activeAssistantCaptionText = '';
  private seenTranscriptEventIds: Set<string> = new Set();

  constructor(options: {
    serverUrl: string;
    chatId: string;
    providerHint?: string;
    callbacks: LiveCallCallbacks;
  }) {
    this.serverUrl = options.serverUrl;
    this.chatId = options.chatId;
    this.providerHint = options.providerHint;
    this.callbacks = options.callbacks;
  }

  private setPhase(next: LiveCallPhase): void {
    this.phase = next;
    this.callbacks.onPhaseChange?.(next);
  }

  private emitError(code: string, message: string, requiresByok = false): void {
    this.setPhase('error');
    this.callbacks.onError?.({ code, message, requiresByok });
  }

  private createOrResumeAudioContext(): AudioContext {
    if (!this.audioCtx) {
      const AudioCtx =
        window.AudioContext ||
        (window as unknown as { webkitAudioContext: typeof AudioContext })
          .webkitAudioContext;
      this.audioCtx = new AudioCtx();
    }
    if (this.audioCtx.state === 'suspended') {
      void this.audioCtx.resume().catch(() => {});
    }
    return this.audioCtx;
  }

  async start(mode: LiveCallMode): Promise<void> {
    if (this.disposed) {
      return;
    }
    this.setPhase('connecting');
    this.videoEnabled = mode === 'video';

    if (!supportsBrowserMediaDevices()) {
      const insecureHint =
        typeof window !== 'undefined' && !window.isSecureContext
          ? ' Microphone/camera access requires HTTPS on mobile or non-localhost origins.'
          : '';
      this.emitError(
        'MEDIA_UNSUPPORTED',
        `Browser media devices are unavailable.${insecureHint}`
      );
      return;
    }

    // Unlock audio synchronously within user gesture for iOS Safari
    try {
      this.createOrResumeAudioContext();
    } catch {
      // Ignore if AudioContext creation is deferred
    }

    try {
      this.localStream = await navigator.mediaDevices.getUserMedia({
        audio: {
          echoCancellation: true,
          noiseSuppression: true,
          autoGainControl: true,
        },
        video:
          mode === 'video'
            ? {
                facingMode: this.facingMode,
                width: { ideal: 640 },
                height: { ideal: 480 },
              }
            : false,
      });
      this.callbacks.onLocalStream?.(this.localStream);
    } catch (err) {
      const msg =
        err instanceof Error ? err.message : 'Failed to access microphone/camera';
      this.emitError('MEDIA_PERMISSION_DENIED', msg);
      return;
    }

    try {
      const wantsDashScopeOffer = this.providerHint === 'dash_scope';
      const wantsOpenAiOffer =
        !wantsDashScopeOffer && this.providerHint !== 'google_ai';
      let offerSdp: string | undefined;

      if (wantsDashScopeOffer) {
        offerSdp = await this.prepareDashScopePeerConnection(mode === 'video');
      } else if (wantsOpenAiOffer) {
        offerSdp = await this.prepareOpenAiPeerConnection(mode === 'video');
      }

      const admission = await this.admitSession(mode, offerSdp);
      if (this.disposed) {
        await this.sendControl('close').catch(() => {});
        return;
      }
      this.admission = admission;
      this.callbacks.onAdmission?.(admission);
      this.subscribeServerEvents(admission);

      if (admission.provider === 'google_ai') {
        this.teardownPeerConnection();
        await this.connectGeminiWebSocket(admission);
      } else if (admission.provider === 'dash_scope') {
        if (!this.pc) {
          this.emitError(
            'LIVE_CONNECT_FAILED',
            'WebRTC peer connection was not initialized for DashScope Live.'
          );
          return;
        }
        await this.finalizeDashScopeWebRtc(admission);
      } else if (admission.provider === 'open_ai') {
        if (!this.pc) {
          // Provider hint was wrong; reconnect cleanly with SDP
          this.emitError(
            'LIVE_CONNECT_FAILED',
            'WebRTC peer connection was not initialized for OpenAI Live.'
          );
          return;
        }
        await this.finalizeOpenAiWebRtc(admission);
      } else {
        this.emitError(
          'LIVE_PROTOCOL_UNSUPPORTED',
          `Unsupported Live provider: ${admission.provider}`
        );
      }
    } catch (err) {
      if (this.disposed) {
        return;
      }
      const typed = err as {
        code?: string;
        message?: string;
        requiresByok?: boolean;
      };
      this.emitError(
        typed?.code || 'LIVE_CONNECT_FAILED',
        typed?.message || 'Failed to start Live call.',
        Boolean(typed?.requiresByok)
      );
      this.cleanupMediaAndTransport();
    }
  }

  private async admitSession(
    mode: LiveCallMode,
    offerSdp?: string
  ): Promise<LiveAdmissionResponse> {
    const resp = await fetch(`${this.serverUrl}/api/v3/chat/live/${this.chatId}`, {
      method: 'POST',
      credentials: 'include',
      headers: {
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({
        clientRequestId: randomId('live'),
        consentVersion: 'v1',
        mode,
        offerSdp,
        audioInput: true,
        videoInput: mode === 'video',
        screenInput: false,
      }),
    });

    if (!resp.ok) {
      let errorCode = `HTTP_${resp.status}`;
      let message = `Live admission failed (HTTP ${resp.status})`;
      try {
        const errBody = (await resp.json()) as {
          errorCode?: string;
          message?: string;
        };
        if (errBody.errorCode) errorCode = errBody.errorCode;
        if (errBody.message) message = errBody.message;
      } catch {
        // Ignore JSON parse error
      }
      const requiresByok =
        errorCode === 'LIVE_VIDEO_REQUIRES_BYOK' ||
        errorCode === 'LIVE_QUOTA_EXHAUSTED';
      throw { code: errorCode, message, requiresByok };
    }

    return (await resp.json()) as LiveAdmissionResponse;
  }

  private async prepareDashScopePeerConnection(
    includeVideoTrack: boolean
  ): Promise<string> {
    const pc = new RTCPeerConnection({
      iceServers: [
        { urls: 'stun:stun.l.google.com:19302' },
        { urls: 'stun:stun.cloudflare.com:3478' },
        { urls: 'stun:stun.qq.com:3478' },
      ],
    });
    this.pc = pc;
    this.dashScopeChannels.clear();
    this.dashScopeEventChannel = null;
    this.dashScopeAudioSender = null;
    this.dashScopeVideoSender = null;
    this.dashScopeSessionCreated = false;
    this.dashScopeUpdateSent = false;
    this.dashScopeMediaStarted = false;
    this.dashScopeServerConfigured = false;
    this.dashScopeSessionConfig = null;
    this.dashScopeAssistantTextById.clear();
    if (this.dashScopeConnectTimer !== null) {
      window.clearTimeout(this.dashScopeConnectTimer);
      this.dashScopeConnectTimer = null;
    }
    if (this.dashScopeInitFallbackTimer !== null) {
      window.clearTimeout(this.dashScopeInitFallbackTimer);
      this.dashScopeInitFallbackTimer = null;
    }

    const audioEl = document.createElement('audio');
    audioEl.autoplay = true;
    audioEl.setAttribute('playsinline', 'true');
    audioEl.style.display = 'none';
    document.body.appendChild(audioEl);
    this.remoteAudioEl = audioEl;
    const remoteAudioStream = new MediaStream();

    pc.ontrack = (event) => {
      if (this.disposed) return;
      if (event.track.kind === 'audio') {
        if (event.streams && event.streams[0]) {
          audioEl.srcObject = event.streams[0];
        } else {
          remoteAudioStream.addTrack(event.track);
          audioEl.srcObject = remoteAudioStream;
        }
        void audioEl.play().catch(() => {});
      }
    };

    const handleConnectedState = () => {
      if (this.disconnectGraceTimer !== null) {
        window.clearTimeout(this.disconnectGraceTimer);
        this.disconnectGraceTimer = null;
      }
      if (this.dashScopeServerConfigured) {
        this.tryStartServerConfiguredDashScopeMedia();
      } else {
        this.tryInitializeDashScopeModel();
        this.scheduleDashScopeInitFallback();
      }
    };

    const handleDisconnectedState = () => {
      this.setPhase('reconnecting');
      if (this.disconnectGraceTimer === null) {
        this.disconnectGraceTimer = window.setTimeout(() => {
          this.disconnectGraceTimer = null;
          if (
            !this.disposed &&
            this.pc &&
            (this.pc.connectionState === 'disconnected' ||
              this.pc.connectionState === 'failed' ||
              this.pc.iceConnectionState === 'disconnected' ||
              this.pc.iceConnectionState === 'failed')
          ) {
            this.emitError('LIVE_DISCONNECTED', 'WebRTC connection was lost.');
          }
        }, 8000);
      }
    };

    const handleFailedState = () => {
      if (this.disconnectGraceTimer !== null) {
        window.clearTimeout(this.disconnectGraceTimer);
        this.disconnectGraceTimer = null;
      }
      if (this.dashScopeConnectTimer !== null) {
        window.clearTimeout(this.dashScopeConnectTimer);
        this.dashScopeConnectTimer = null;
      }
      this.emitError('LIVE_DISCONNECTED', 'WebRTC connection was lost.');
    };

    pc.onconnectionstatechange = () => {
      if (this.disposed) return;
      if (pc.connectionState === 'connected') {
        handleConnectedState();
      } else if (pc.connectionState === 'disconnected') {
        handleDisconnectedState();
      } else if (pc.connectionState === 'failed') {
        handleFailedState();
      }
    };

    // iOS WebKit / Safari may advance iceConnectionState before connectionState.
    pc.oniceconnectionstatechange = () => {
      if (this.disposed) return;
      if (
        pc.iceConnectionState === 'connected' ||
        pc.iceConnectionState === 'completed'
      ) {
        handleConnectedState();
      } else if (pc.iceConnectionState === 'disconnected') {
        handleDisconnectedState();
      } else if (pc.iceConnectionState === 'failed') {
        handleFailedState();
      }
    };

    // DashScope WebRTC requires transceivers negotiated first, with tracks attached only after session.updated.
    // Qwen-Audio-Live (qwen-audio-4-live) also requires an m=video section in the Offer SDP even for audio-only calls.
    const audioTransceiver = pc.addTransceiver('audio', {
      direction: 'sendrecv',
    });
    this.dashScopeAudioSender = audioTransceiver.sender;
    if (includeVideoTrack) {
      const videoTransceiver = pc.addTransceiver('video', {
        direction: 'sendonly',
      });
      this.dashScopeVideoSender = videoTransceiver.sender;
    } else {
      pc.addTransceiver('video', {
        direction: 'recvonly',
      });
    }

    // Listen for server-created DataChannel (DashScope pushes events on "txt") as well as client channel.
    pc.ondatachannel = ({ channel }) => this.bindDashScopeDataChannel(channel);
    const clientChannel = pc.createDataChannel('oai-events');
    this.dataChannel = clientChannel;
    this.bindDashScopeDataChannel(clientChannel);

    const offer = await pc.createOffer();
    await pc.setLocalDescription(offer);

    // Wait briefly for STUN ICE candidates (max 1.5s) for smooth mobile/iOS NAT traversal
    await new Promise<void>((resolve) => {
      if (pc.iceGatheringState === 'complete') {
        resolve();
        return;
      }
      const timer = window.setTimeout(resolve, 1500);
      pc.onicegatheringstatechange = () => {
        if (pc.iceGatheringState === 'complete') {
          window.clearTimeout(timer);
          resolve();
        }
      };
    });

    return pc.localDescription?.sdp || offer.sdp || '';
  }

  private bindDashScopeDataChannel(channel: RTCDataChannel): void {
    this.dashScopeChannels.add(channel);
    const onOpen = () => {
      if (this.disposed) return;
      if (
        !this.dashScopeEventChannel ||
        channel.label === 'txt' ||
        this.dashScopeEventChannel.readyState !== 'open'
      ) {
        this.dashScopeEventChannel = channel;
      }
      if (this.dashScopeServerConfigured) {
        this.tryStartServerConfiguredDashScopeMedia();
      } else {
        this.tryInitializeDashScopeModel();
        this.scheduleDashScopeInitFallback();
      }
    };
    channel.onopen = onOpen;
    channel.onmessage = ({ data }) => {
      if (this.disposed) return;
      if (typeof data === 'string') {
        this.handleDashScopeDataChannelMessage(data, channel);
      } else if (data instanceof ArrayBuffer) {
        const text = new TextDecoder().decode(new Uint8Array(data));
        this.handleDashScopeDataChannelMessage(text, channel);
      } else if (typeof Blob !== 'undefined' && data instanceof Blob) {
        void data.text().then((text) => {
          if (!this.disposed) {
            this.handleDashScopeDataChannelMessage(text, channel);
          }
        });
      }
    };
    channel.onclose = () => {
      this.dashScopeChannels.delete(channel);
      if (channel === this.dashScopeEventChannel) {
        this.dashScopeEventChannel = null;
      }
    };
    if (channel.readyState === 'open') {
      onOpen();
    }
  }

  private async finalizeDashScopeWebRtc(
    admission: LiveAdmissionResponse
  ): Promise<void> {
    if (!this.pc || !admission.answerSdp) {
      throw {
        code: 'LIVE_PROTOCOL_UNSUPPORTED',
        message: 'Missing WebRTC SDP answer from DashScope.',
      };
    }
    const hasClientSessionConfig = Boolean(
      admission.sessionConfig && Object.keys(admission.sessionConfig).length > 0
    );
    this.dashScopeServerConfigured =
      Boolean(admission.sidebandActive) && !hasClientSessionConfig;
    this.dashScopeSessionConfig = hasClientSessionConfig
      ? (admission.sessionConfig ?? {})
      : null;
    const normalizedAnswer =
      admission.answerSdp.trim().replace(/\r?\n/g, '\r\n') + '\r\n';
    await this.pc.setRemoteDescription({
      type: 'answer',
      sdp: normalizedAnswer,
    });
    if (this.dashScopeServerConfigured) {
      this.tryStartServerConfiguredDashScopeMedia();
    } else {
      this.tryInitializeDashScopeModel();
      this.scheduleDashScopeInitFallback();
    }

    if (this.dashScopeConnectTimer !== null) {
      window.clearTimeout(this.dashScopeConnectTimer);
    }
    this.dashScopeConnectTimer = window.setTimeout(() => {
      this.dashScopeConnectTimer = null;
      if (this.disposed || this.dashScopeMediaStarted) {
        return;
      }
      const conn = this.pc?.connectionState ?? 'none';
      const ice = this.pc?.iceConnectionState ?? 'none';
      const dcStates = Array.from(this.dashScopeChannels)
        .map((c) => `${c.label}:${c.readyState}`)
        .join(',');
      this.emitError(
        'LIVE_CONNECT_TIMEOUT',
        `DashScope WebRTC connection timed out (conn=${conn}, ice=${ice}, dc=${dcStates || 'none'}, serverConfigured=${this.dashScopeServerConfigured}, created=${this.dashScopeSessionCreated}, updated=${this.dashScopeUpdateSent}).`
      );
    }, 15000);
  }

  private tryStartServerConfiguredDashScopeMedia(): void {
    if (
      this.disposed ||
      !this.dashScopeServerConfigured ||
      this.dashScopeMediaStarted ||
      !this.pc?.remoteDescription
    ) {
      return;
    }
    if (
      !this.isDashScopeTransportReady() ||
      !this.pickDashScopeEventChannel()
    ) {
      return;
    }
    void this.startSendingDashScopeMedia();
  }

  private pickDashScopeEventChannel(): RTCDataChannel | null {
    if (
      this.dashScopeEventChannel &&
      this.dashScopeEventChannel.readyState === 'open'
    ) {
      return this.dashScopeEventChannel;
    }
    const openChannels = Array.from(this.dashScopeChannels).filter(
      (ch) => ch.readyState === 'open'
    );
    return (
      openChannels.find((ch) => ch.label === 'txt') ?? openChannels[0] ?? null
    );
  }

  private isDashScopeTransportReady(): boolean {
    if (!this.pc) {
      return false;
    }
    return (
      this.pc.connectionState === 'connected' ||
      this.pc.iceConnectionState === 'connected' ||
      this.pc.iceConnectionState === 'completed'
    );
  }

  private scheduleDashScopeInitFallback(): void {
    if (
      this.disposed ||
      this.dashScopeUpdateSent ||
      this.dashScopeInitFallbackTimer !== null ||
      !this.dashScopeSessionConfig
    ) {
      return;
    }
    if (!this.pickDashScopeEventChannel() && !this.isDashScopeTransportReady()) {
      return;
    }
    // If DataChannel opens without an explicit session.created event within 2.5s, proactively send session.update.
    this.dashScopeInitFallbackTimer = window.setTimeout(() => {
      this.dashScopeInitFallbackTimer = null;
      if (!this.disposed && !this.dashScopeUpdateSent) {
        this.tryInitializeDashScopeModel(true);
      }
    }, 2500);
  }

  private tryInitializeDashScopeModel(forceWithoutCreated = false): void {
    if (
      this.disposed ||
      this.dashScopeUpdateSent ||
      !this.dashScopeSessionConfig ||
      !this.pc
    ) {
      return;
    }
    if (!this.dashScopeSessionCreated && !forceWithoutCreated) {
      return;
    }
    // Once session.created arrived over an open DataChannel, DTLS/SCTP is already established even if
    // iOS WebKit connectionState lags behind iceConnectionState.
    const channel = this.pickDashScopeEventChannel();
    if (!channel) {
      return;
    }
    if (this.dashScopeInitFallbackTimer !== null) {
      window.clearTimeout(this.dashScopeInitFallbackTimer);
      this.dashScopeInitFallbackTimer = null;
    }
    this.dashScopeEventChannel = channel;
    this.dashScopeUpdateSent = true;
    try {
      channel.send(
        JSON.stringify({
          event_id: randomId('evt'),
          type: 'session.update',
          session: this.dashScopeSessionConfig,
        })
      );
    } catch {
      this.dashScopeUpdateSent = false;
    }
  }

  private async startSendingDashScopeMedia(): Promise<void> {
    if (this.disposed || this.dashScopeMediaStarted) {
      return;
    }
    this.dashScopeMediaStarted = true;
    if (this.dashScopeConnectTimer !== null) {
      window.clearTimeout(this.dashScopeConnectTimer);
      this.dashScopeConnectTimer = null;
    }
    if (this.dashScopeInitFallbackTimer !== null) {
      window.clearTimeout(this.dashScopeInitFallbackTimer);
      this.dashScopeInitFallbackTimer = null;
    }
    const audioTrack = this.localStream?.getAudioTracks()[0] ?? null;
    if (audioTrack && this.dashScopeAudioSender) {
      audioTrack.enabled = !this.muted;
      await this.dashScopeAudioSender.replaceTrack(audioTrack).catch(() => {});
    }
    if (this.videoEnabled && this.dashScopeVideoSender) {
      // DashScope WebRTC rejects video frames that arrive before the first audio packet
      // ("Error append image before append audio."); delay attaching the video track slightly
      // so initial audio frames reach the gateway first.
      if (this.dashScopeVideoAttachTimer !== null) {
        window.clearTimeout(this.dashScopeVideoAttachTimer);
      }
      this.dashScopeVideoAttachTimer = window.setTimeout(() => {
        this.dashScopeVideoAttachTimer = null;
        if (this.disposed || !this.videoEnabled || !this.dashScopeVideoSender) {
          return;
        }
        const videoTrack = this.localStream?.getVideoTracks()[0] ?? null;
        if (videoTrack) {
          void this.dashScopeVideoSender.replaceTrack(videoTrack).catch(() => {});
        }
      }, 400);
    }
    if (!this.disposed) {
      this.setPhase('connected');
    }
  }

  private sendDashScopeEvent(payload: Record<string, unknown>): void {
    const channel = this.pickDashScopeEventChannel();
    if (channel && channel.readyState === 'open') {
      try {
        channel.send(
          JSON.stringify({
            event_id: randomId('evt'),
            ...payload,
          })
        );
      } catch {
        // Best-effort
      }
    }
  }

  private handleDashScopeDataChannelMessage(
    raw: string,
    channel: RTCDataChannel
  ): void {
    try {
      const msg = JSON.parse(raw) as Record<string, unknown>;
      const type = String(msg.type || '');
      const eventId = msg.event_id ? String(msg.event_id) : undefined;
      if (type === 'session.created') {
        this.dashScopeSessionCreated = true;
        this.dashScopeEventChannel = channel;
        if (!this.dashScopeServerConfigured) {
          this.tryInitializeDashScopeModel();
        }
      } else if (type === 'session.updated') {
        void this.startSendingDashScopeMedia();
      } else if (type === 'session.input_transcript.delta') {
        this.appendStreamingCaption('user', String(msg.delta || ''), eventId);
      } else if (type === 'session.output_transcript.delta') {
        this.appendStreamingCaption(
          'assistant',
          String(msg.delta || ''),
          eventId
        );
      } else if (type === 'session.input_transcript.done') {
        this.activeUserCaptionId = null;
        this.activeUserCaptionText = '';
      } else if (type === 'session.output_transcript.done') {
        this.activeAssistantCaptionId = null;
        this.activeAssistantCaptionText = '';
        this.callbacks.onAssistantSpeaking?.(false);
      } else if (type === 'session.closed') {
        this.cleanupMediaAndTransport();
        if (!this.disposed) {
          this.setPhase('ended');
          this.callbacks.onEnded?.(
            typeof msg.reason === 'string' && msg.reason
              ? msg.reason
              : 'PROVIDER_CLOSED'
          );
        }
      } else if (type === 'error') {
        const errObj = msg.error as
          | { code?: string; message?: string }
          | undefined;
        const errMsg =
          errObj?.message ||
          (typeof msg.message === 'string'
            ? msg.message
            : 'DashScope realtime session error');
        // DashScope's WebRTC-to-Realtime bridge emits a non-fatal protocol warning whenever
        // a video RTP frame arrives while the server-side audio buffer is empty (at startup,
        // during mute, or between turns). The WebRTC session remains healthy, so do not
        // flip the call UI into an error state.
        if (/append image before append audio/i.test(errMsg)) {
          return;
        }
        if (this.dashScopeConnectTimer !== null) {
          window.clearTimeout(this.dashScopeConnectTimer);
          this.dashScopeConnectTimer = null;
        }
        if (this.dashScopeInitFallbackTimer !== null) {
          window.clearTimeout(this.dashScopeInitFallbackTimer);
          this.dashScopeInitFallbackTimer = null;
        }
        this.emitError(errObj?.code || 'LIVE_PROVIDER_ERROR', errMsg);
      } else if (
        type === 'conversation.item.input_audio_transcription.delta'
      ) {
        // DashScope sends cumulative preview fields: text (confirmed prefix) + stash (provisional suffix),
        // keyed by item_id — must replace in-place rather than append.
        const itemId = msg.item_id ? String(msg.item_id) : '';
        const hasCumulativeFields =
          typeof msg.text === 'string' || typeof msg.stash === 'string';
        if (hasCumulativeFields) {
          const preview = `${typeof msg.text === 'string' ? msg.text : ''}${
            typeof msg.stash === 'string' ? msg.stash : ''
          }`.trim();
          if (preview) {
            const captionId = itemId
              ? `ds_u_${itemId}`
              : (this.activeUserCaptionId ?? randomId('cap_u'));
            this.activeUserCaptionId = captionId;
            this.activeUserCaptionText = preview;
            this.callbacks.onCaption?.({
              id: captionId,
              role: 'user',
              text: preview,
              timestamp: Date.now(),
            });
          }
        } else if (typeof msg.delta === 'string' && msg.delta) {
          this.appendStreamingCaption('user', msg.delta, eventId);
        }
      } else if (
        type === 'conversation.item.input_audio_transcription.completed'
      ) {
        const transcript = String(msg.transcript || '').trim();
        if (transcript) {
          const itemId = msg.item_id ? String(msg.item_id) : '';
          const captionId = itemId
            ? `ds_u_${itemId}`
            : (this.activeUserCaptionId ?? randomId('cap_u'));
          this.callbacks.onCaption?.({
            id: captionId,
            role: 'user',
            text: transcript,
            timestamp: Date.now(),
          });
          if (this.activeUserCaptionId === captionId) {
            this.activeUserCaptionId = null;
            this.activeUserCaptionText = '';
          }
        }
      } else if (
        type === 'response.audio_transcript.delta' ||
        type === 'response.text.delta'
      ) {
        const delta = String(msg.delta || '');
        if (delta) {
          const itemId = msg.item_id
            ? String(msg.item_id)
            : msg.response_id
              ? String(msg.response_id)
              : '';
          if (itemId) {
            if (eventId && this.seenTranscriptEventIds.has(eventId)) {
              return;
            }
            if (eventId) {
              this.seenTranscriptEventIds.add(eventId);
            }
            const captionId = `ds_a_${itemId}`;
            const nextText =
              (this.dashScopeAssistantTextById.get(captionId) ?? '') + delta;
            this.dashScopeAssistantTextById.set(captionId, nextText);
            this.callbacks.onAssistantSpeaking?.(true);
            this.callbacks.onCaption?.({
              id: captionId,
              role: 'assistant',
              text: nextText,
              timestamp: Date.now(),
            });
          } else {
            this.appendStreamingCaption('assistant', delta, eventId);
          }
        }
      } else if (
        type === 'response.audio_transcript.done' ||
        type === 'response.text.done'
      ) {
        const finalText = String(msg.transcript || msg.text || '').trim();
        const itemId = msg.item_id
          ? String(msg.item_id)
          : msg.response_id
            ? String(msg.response_id)
            : '';
        if (finalText && itemId) {
          const captionId = `ds_a_${itemId}`;
          this.dashScopeAssistantTextById.set(captionId, finalText);
          this.callbacks.onCaption?.({
            id: captionId,
            role: 'assistant',
            text: finalText,
            timestamp: Date.now(),
          });
        }
        this.activeAssistantCaptionId = null;
        this.activeAssistantCaptionText = '';
        this.callbacks.onAssistantSpeaking?.(false);
      } else if (type === 'response.audio.done' || type === 'response.done') {
        this.activeAssistantCaptionId = null;
        this.activeAssistantCaptionText = '';
        this.callbacks.onAssistantSpeaking?.(false);
      } else if (type === 'input_audio_buffer.speech_started') {
        this.activeAssistantCaptionId = null;
        this.activeAssistantCaptionText = '';
        this.callbacks.onAssistantSpeaking?.(false);
      }
    } catch {
      // Ignore malformed data channel frame
    }
  }

  private async prepareOpenAiPeerConnection(
    includeVideoTrack: boolean
  ): Promise<string> {
    const pc = new RTCPeerConnection({
      iceServers: [{ urls: 'stun:stun.l.google.com:19302' }],
    });
    this.pc = pc;

    const audioEl = document.createElement('audio');
    audioEl.autoplay = true;
    audioEl.setAttribute('playsinline', 'true');
    this.remoteAudioEl = audioEl;

    pc.ontrack = (event) => {
      if (event.streams && event.streams[0]) {
        audioEl.srcObject = event.streams[0];
      } else {
        const stream = new MediaStream([event.track]);
        audioEl.srcObject = stream;
      }
      void audioEl.play().catch(() => {});
    };

    pc.onconnectionstatechange = () => {
      if (this.disposed) return;
      if (pc.connectionState === 'connected') {
        if (this.disconnectGraceTimer !== null) {
          window.clearTimeout(this.disconnectGraceTimer);
          this.disconnectGraceTimer = null;
        }
        this.setPhase('connected');
      } else if (pc.connectionState === 'disconnected') {
        // WebRTC 'disconnected' is transient during ICE candidate switches / brief NAT blips;
        // show reconnecting state and only surface an error if it does not recover within 8s.
        this.setPhase('reconnecting');
        if (this.disconnectGraceTimer === null) {
          this.disconnectGraceTimer = window.setTimeout(() => {
            this.disconnectGraceTimer = null;
            if (
              !this.disposed &&
              this.pc &&
              (this.pc.connectionState === 'disconnected' ||
                this.pc.connectionState === 'failed')
            ) {
              this.emitError('LIVE_DISCONNECTED', 'WebRTC connection was lost.');
            }
          }, 8000);
        }
      } else if (pc.connectionState === 'failed') {
        if (this.disconnectGraceTimer !== null) {
          window.clearTimeout(this.disconnectGraceTimer);
          this.disconnectGraceTimer = null;
        }
        this.emitError('LIVE_DISCONNECTED', 'WebRTC connection was lost.');
      }
    };

    const audioTracks = this.localStream?.getAudioTracks() ?? [];
    for (const track of audioTracks) {
      pc.addTrack(track, this.localStream!);
    }
    if (includeVideoTrack) {
      const videoTracks = this.localStream?.getVideoTracks() ?? [];
      for (const track of videoTracks) {
        pc.addTrack(track, this.localStream!);
      }
    }

    const dc = pc.createDataChannel('oai-events');
    this.dataChannel = dc;
    dc.onmessage = (event) => this.handleOpenAiDataChannelMessage(event.data);

    const offer = await pc.createOffer();
    await pc.setLocalDescription(offer);

    // Wait briefly for ICE candidates (max 1.2s) for smoother mobile NAT traversal
    await new Promise<void>((resolve) => {
      if (pc.iceGatheringState === 'complete') {
        resolve();
        return;
      }
      const timer = window.setTimeout(resolve, 1200);
      pc.onicegatheringstatechange = () => {
        if (pc.iceGatheringState === 'complete') {
          window.clearTimeout(timer);
          resolve();
        }
      };
    });

    return pc.localDescription?.sdp || offer.sdp || '';
  }

  private async finalizeOpenAiWebRtc(
    admission: LiveAdmissionResponse
  ): Promise<void> {
    if (!this.pc || !admission.answerSdp) {
      throw {
        code: 'LIVE_PROTOCOL_UNSUPPORTED',
        message: 'Missing WebRTC SDP answer from OpenAI.',
      };
    }
    await this.pc.setRemoteDescription({
      type: 'answer',
      sdp: admission.answerSdp,
    });
    this.setPhase('connected');

    // For gpt-realtime models that consume image frames over data channel instead of WebRTC video track
    const modelName = extractModelNameFromId(admission.modelId);
    if (this.videoEnabled && !modelName.startsWith('gpt-live')) {
      this.startVideoFrameLoop((jpegBase64) => {
        this.sendOpenAiEvent({
          type: 'conversation.item.create',
          item: {
            type: 'message',
            role: 'user',
            content: [
              {
                type: 'input_image',
                image_url: `data:image/jpeg;base64,${jpegBase64}`,
              },
            ],
          },
        });
      }, 2500);
    }
  }

  private sendOpenAiEvent(payload: Record<string, unknown>): void {
    if (this.dataChannel && this.dataChannel.readyState === 'open') {
      try {
        this.dataChannel.send(JSON.stringify(payload));
      } catch {
        // Best-effort
      }
    }
  }

  private markTranscriptEventSeen(key?: string): boolean {
    if (!key) {
      return false;
    }
    if (this.seenTranscriptEventIds.has(key)) {
      return true;
    }
    this.seenTranscriptEventIds.add(key);
    if (this.seenTranscriptEventIds.size > 500) {
      const oldest = this.seenTranscriptEventIds.values().next().value;
      if (oldest !== undefined) {
        this.seenTranscriptEventIds.delete(oldest);
      }
    }
    return false;
  }

  private emitFinalUserCaption(
    transcript: string,
    itemId?: string,
    eventId?: string
  ): void {
    const clean = transcript.trim();
    if (!clean) {
      return;
    }
    const dedupKey = itemId ? `item_completed:${itemId}` : eventId;
    if (
      (dedupKey && this.seenTranscriptEventIds.has(dedupKey)) ||
      (eventId && this.seenTranscriptEventIds.has(eventId))
    ) {
      return;
    }
    this.markTranscriptEventSeen(dedupKey);
    if (eventId && eventId !== dedupKey) {
      this.markTranscriptEventSeen(eventId);
    }
    if (this.activeAssistantCaptionId) {
      this.activeAssistantCaptionId = null;
      this.activeAssistantCaptionText = '';
      this.callbacks.onAssistantSpeaking?.(false);
    }
    this.activeUserCaptionId = null;
    this.activeUserCaptionText = '';
    this.callbacks.onCaption?.({
      id: itemId ? `oai_u_${itemId}` : randomId('cap_u'),
      role: 'user',
      text: clean,
      timestamp: Date.now(),
    });
  }

  private appendStreamingCaption(
    role: 'user' | 'assistant',
    delta: string,
    eventId?: string
  ): void {
    if (!delta) {
      return;
    }
    if (this.markTranscriptEventSeen(eventId)) {
      return;
    }

    if (role === 'user') {
      if (this.activeAssistantCaptionId) {
        this.activeAssistantCaptionId = null;
        this.activeAssistantCaptionText = '';
        this.callbacks.onAssistantSpeaking?.(false);
      }
      if (!this.activeUserCaptionId) {
        this.activeUserCaptionId = randomId('cap_u');
        this.activeUserCaptionText = '';
      }
      this.activeUserCaptionText += delta;
      this.callbacks.onCaption?.({
        id: this.activeUserCaptionId,
        role: 'user',
        text: this.activeUserCaptionText,
        timestamp: Date.now(),
      });
    } else {
      if (this.activeUserCaptionId) {
        this.activeUserCaptionId = null;
        this.activeUserCaptionText = '';
      }
      this.callbacks.onAssistantSpeaking?.(true);
      if (!this.activeAssistantCaptionId) {
        this.activeAssistantCaptionId = randomId('cap_a');
        this.activeAssistantCaptionText = '';
      }
      this.activeAssistantCaptionText += delta;
      this.callbacks.onCaption?.({
        id: this.activeAssistantCaptionId,
        role: 'assistant',
        text: this.activeAssistantCaptionText,
        timestamp: Date.now(),
      });
    }
  }

  private handleOpenAiDataChannelMessage(raw: string): void {
    try {
      const msg = JSON.parse(raw) as Record<string, unknown>;
      const type = String(msg.type || '');
      const eventId = msg.event_id ? String(msg.event_id) : undefined;
      if (type === 'conversation.item.input_audio_transcription.completed') {
        const transcript = String(msg.transcript || '').trim();
        const itemId = msg.item_id ? String(msg.item_id) : undefined;
        if (transcript) {
          this.emitFinalUserCaption(transcript, itemId, eventId);
        }
      } else if (type === 'conversation.item.input_audio_transcription.delta') {
        // Ignore partial input deltas; wait for `.completed` to avoid duplicate lines.
      } else if (type === 'session.input_transcript.delta') {
        this.appendStreamingCaption('user', String(msg.delta || ''), eventId);
      } else if (
        type === 'session.output_transcript.delta' ||
        type === 'response.output_audio_transcript.delta' ||
        type === 'response.audio_transcript.delta'
      ) {
        this.appendStreamingCaption(
          'assistant',
          String(msg.delta || ''),
          eventId
        );
      } else if (type === 'session.input_transcript.done') {
        this.activeUserCaptionId = null;
        this.activeUserCaptionText = '';
      } else if (
        type === 'session.output_transcript.done' ||
        type === 'response.output_audio_transcript.done' ||
        type === 'response.done' ||
        type === 'output_audio_buffer.stopped'
      ) {
        this.activeAssistantCaptionId = null;
        this.activeAssistantCaptionText = '';
        this.callbacks.onAssistantSpeaking?.(false);
      } else if (type === 'input_audio_buffer.speech_started') {
        this.activeAssistantCaptionId = null;
        this.activeAssistantCaptionText = '';
        this.callbacks.onAssistantSpeaking?.(false);
      }
    } catch {
      // Ignore malformed data channel frame
    }
  }

  private async connectGeminiWebSocket(
    admission: LiveAdmissionResponse
  ): Promise<void> {
    if (!admission.ephemeralToken || !admission.wsUrl) {
      throw {
        code: 'LIVE_PROTOCOL_UNSUPPORTED',
        message: 'Missing Gemini ephemeral token or WebSocket URL.',
      };
    }

    const wsUrl = `${admission.wsUrl}?access_token=${encodeURIComponent(admission.ephemeralToken)}`;
    const modelName = extractModelNameFromId(admission.modelId);
    const fullModelPath = modelName.startsWith('models/')
      ? modelName
      : `models/${modelName}`;

    await new Promise<void>((resolve, reject) => {
      const ws = new WebSocket(wsUrl);
      this.geminiWs = ws;
      let setupDone = false;
      const timer = window.setTimeout(() => {
        if (!setupDone) {
          ws.close();
          reject({
            code: 'LIVE_CONNECT_TIMEOUT',
            message: 'Timed out connecting to Google Gemini Live.',
          });
        }
      }, 15000);

      ws.onopen = () => {
        ws.send(
          JSON.stringify({
            setup: {
              model: fullModelPath,
            },
          })
        );
      };

      ws.onmessage = async (event) => {
        let text: string;
        if (typeof event.data === 'string') {
          text = event.data;
        } else if (event.data instanceof Blob) {
          text = await event.data.text();
        } else {
          return;
        }
        try {
          const msg = JSON.parse(text) as {
            setupComplete?: Record<string, unknown>;
            serverContent?: {
              interrupted?: boolean;
              turnComplete?: boolean;
              inputTranscription?: { text?: string };
              outputTranscription?: { text?: string };
              modelTurn?: {
                parts?: Array<{
                  inlineData?: { mimeType?: string; data?: string };
                }>;
              };
            };
          };
          if (msg.setupComplete && !setupDone) {
            setupDone = true;
            window.clearTimeout(timer);
            this.startGeminiAudioCapture();
            if (this.videoEnabled) {
              this.startVideoFrameLoop((jpegBase64) => {
                this.sendGeminiJson({
                  realtimeInput: {
                    video: {
                      mimeType: 'image/jpeg',
                      data: jpegBase64,
                    },
                  },
                });
              }, 1000);
            }
            this.setPhase('connected');
            resolve();
            return;
          }

          const sc = msg.serverContent;
          if (!sc) return;

          if (sc.interrupted) {
            this.flushGeminiAudioQueue();
            this.activeAssistantCaptionId = null;
            this.activeAssistantCaptionText = '';
            this.callbacks.onAssistantSpeaking?.(false);
          }

          if (sc.inputTranscription?.text) {
            const txt = sc.inputTranscription.text.trim();
            if (txt) {
              this.callbacks.onCaption?.({
                id: randomId('cap_u'),
                role: 'user',
                text: txt,
                timestamp: Date.now(),
              });
            }
          }

          if (sc.outputTranscription?.text) {
            if (!this.activeAssistantCaptionId) {
              this.activeAssistantCaptionId = randomId('cap_a');
              this.activeAssistantCaptionText = '';
            }
            this.activeAssistantCaptionText += sc.outputTranscription.text;
            this.callbacks.onCaption?.({
              id: this.activeAssistantCaptionId,
              role: 'assistant',
              text: this.activeAssistantCaptionText,
              timestamp: Date.now(),
            });
          }

          if (sc.modelTurn?.parts) {
            for (const part of sc.modelTurn.parts) {
              const mime = part.inlineData?.mimeType || '';
              const data = part.inlineData?.data;
              if (data && mime.startsWith('audio/pcm')) {
                this.enqueueGeminiPcm24k(data);
              }
            }
          }

          if (sc.turnComplete) {
            this.activeAssistantCaptionId = null;
            this.activeAssistantCaptionText = '';
            this.callbacks.onAssistantSpeaking?.(false);
          }
        } catch {
          // Ignore unparseable frame
        }
      };

      ws.onerror = () => {
        if (setupDone && !this.disposed) {
          this.emitError('LIVE_DISCONNECTED', 'Gemini Live WebSocket error.');
        }
        // During setup, let ws.onclose report the exact WebSocket close code/reason.
      };

      ws.onclose = (ev) => {
        window.clearTimeout(timer);
        if (!setupDone) {
          reject({
            code: 'LIVE_WS_CLOSED',
            message: `Gemini Live closed during setup (${ev.code}${ev.reason ? `: ${ev.reason}` : ''}).`,
          });
        } else if (!this.disposed && this.phase !== 'ended') {
          this.setPhase('ended');
          this.callbacks.onEnded?.(ev.reason || 'PROVIDER_CLOSED');
        }
      };
    });
  }

  private sendGeminiJson(payload: Record<string, unknown>): void {
    if (this.geminiWs && this.geminiWs.readyState === WebSocket.OPEN) {
      try {
        this.geminiWs.send(JSON.stringify(payload));
      } catch {
        // Best-effort
      }
    }
  }

  private startGeminiAudioCapture(): void {
    if (!this.localStream) return;
    const ctx = this.createOrResumeAudioContext();
    const source = ctx.createMediaStreamSource(this.localStream);
    const processor = ctx.createScriptProcessor(4096, 1, 1);
    const silentGain = ctx.createGain();
    silentGain.gain.value = 0;

    processor.onaudioprocess = (event) => {
      if (
        this.disposed ||
        this.muted ||
        !this.geminiWs ||
        this.geminiWs.readyState !== WebSocket.OPEN
      ) {
        return;
      }
      const input = event.inputBuffer.getChannelData(0);
      const pcm16 = downsampleTo16kPcm16(input, ctx.sampleRate);
      const base64 = arrayBufferToBase64(pcm16.buffer as ArrayBuffer);
      this.sendGeminiJson({
        realtimeInput: {
          audio: {
            mimeType: 'audio/pcm;rate=16000',
            data: base64,
          },
        },
      });
    };

    source.connect(processor);
    processor.connect(silentGain);
    silentGain.connect(ctx.destination);

    this.micSource = source;
    this.micProcessor = processor;
    this.silentGain = silentGain;
  }

  private enqueueGeminiPcm24k(base64: string): void {
    const ctx = this.createOrResumeAudioContext();
    const pcm16 = base64ToInt16Array(base64);
    if (pcm16.length === 0) return;

    const float32 = new Float32Array(pcm16.length);
    for (let i = 0; i < pcm16.length; i++) {
      float32[i] = pcm16[i] / 0x8000;
    }

    const audioBuffer = ctx.createBuffer(1, float32.length, 24000);
    audioBuffer.copyToChannel(float32, 0);

    const src = ctx.createBufferSource();
    src.buffer = audioBuffer;
    src.connect(ctx.destination);

    const now = ctx.currentTime;
    const startAt = Math.max(now + 0.01, this.nextPlayTime);
    this.nextPlayTime = startAt + audioBuffer.duration;
    this.activeSources.add(src);
    this.callbacks.onAssistantSpeaking?.(true);

    src.onended = () => {
      this.activeSources.delete(src);
      if (this.activeSources.size === 0) {
        this.callbacks.onAssistantSpeaking?.(false);
      }
    };
    src.start(startAt);
  }

  private flushGeminiAudioQueue(): void {
    for (const src of this.activeSources) {
      try {
        src.stop();
      } catch {
        // Ignore already stopped source
      }
    }
    this.activeSources.clear();
    if (this.audioCtx) {
      this.nextPlayTime = this.audioCtx.currentTime;
    }
  }

  private startVideoFrameLoop(
    onFrame: (jpegBase64: string) => void,
    intervalMs: number
  ): void {
    this.stopVideoFrameLoop();
    const canvas = document.createElement('canvas');
    const video = document.createElement('video');
    video.muted = true;
    video.playsInline = true;
    video.autoplay = true;
    const stream = this.screenSharing ? this.screenStream : this.localStream;
    if (stream) {
      video.srcObject = stream;
      void video.play().catch(() => {});
    }
    this.frameVideoEl = video;

    this.frameTimer = window.setInterval(() => {
      if (this.disposed || (!this.videoEnabled && !this.screenSharing)) {
        return;
      }
      const activeStream = this.screenSharing
        ? this.screenStream
        : this.localStream;
      if (!activeStream || activeStream.getVideoTracks().length === 0) {
        return;
      }
      if (video.srcObject !== activeStream) {
        video.srcObject = activeStream;
        void video.play().catch(() => {});
      }
      if (video.videoWidth === 0 || video.videoHeight === 0) {
        return;
      }
      const maxWidth = 640;
      const scale = Math.min(1, maxWidth / video.videoWidth);
      canvas.width = Math.round(video.videoWidth * scale);
      canvas.height = Math.round(video.videoHeight * scale);
      const ctx2d = canvas.getContext('2d');
      if (!ctx2d) return;
      ctx2d.drawImage(video, 0, 0, canvas.width, canvas.height);
      const dataUrl = canvas.toDataURL('image/jpeg', 0.7);
      const commaIdx = dataUrl.indexOf(',');
      if (commaIdx > 0) {
        onFrame(dataUrl.slice(commaIdx + 1));
      }
    }, intervalMs);
  }

  private stopVideoFrameLoop(): void {
    if (this.frameTimer !== null) {
      window.clearInterval(this.frameTimer);
      this.frameTimer = null;
    }
    if (this.frameVideoEl) {
      this.frameVideoEl.srcObject = null;
      this.frameVideoEl = null;
    }
  }

  private subscribeServerEvents(admission: LiveAdmissionResponse): void {
    try {
      const url = `${this.serverUrl}/api/v3/chat/live/${this.chatId}/${admission.liveId}/events`;
      const es = new EventSource(url, { withCredentials: true });
      this.eventSource = es;

      const handleEvent = (ev: MessageEvent) => {
        try {
          const env = JSON.parse(ev.data) as {
            event?: string;
            type?: string;
            payload?: {
              remainingSeconds?: number;
              reason?: string;
              eventId?: string;
              role?: 'user' | 'assistant';
              delta?: string;
            };
          };
          const eventType = env.event || env.type || ev.type;
          if (eventType === 'live.transcript') {
            const role =
              env.payload?.role === 'user' ? 'user' : 'assistant';
            const delta = String(env.payload?.delta ?? '');
            const evId = env.payload?.eventId;
            if (delta) {
              if (role === 'user' && evId?.startsWith('item_completed:')) {
                const itemId = evId.slice('item_completed:'.length);
                this.emitFinalUserCaption(delta, itemId, evId);
              } else {
                this.appendStreamingCaption(role, delta, evId);
              }
            }
          } else if (eventType === 'live.quota_warning') {
            this.callbacks.onQuotaWarning?.(
              Number(env.payload?.remainingSeconds ?? 30)
            );
          } else if (eventType === 'live.quota_exhausted') {
            this.emitError(
              'LIVE_QUOTA_EXHAUSTED',
              'Live trial quota exhausted. Add your own Live API Key to continue.',
              true
            );
            void this.hangup('QUOTA_EXHAUSTED');
          }
        } catch {
          // Ignore malformed SSE event
        }
      };

      es.addEventListener('live.transcript', handleEvent);
      es.addEventListener('live.quota_warning', handleEvent);
      es.addEventListener('live.quota_exhausted', handleEvent);
      es.onmessage = handleEvent;
    } catch {
      // Optional metadata channel; do not fail media call
    }
  }

  private async sendControl(
    action: string,
    extra: Record<string, unknown> = {}
  ): Promise<void> {
    if (!this.admission) return;
    const resp = await fetch(
      `${this.serverUrl}/api/v3/chat/live/${this.chatId}/${this.admission.liveId}/control`,
      {
        method: 'POST',
        credentials: 'include',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          commandId: randomId('cmd'),
          connectionGeneration: this.admission.connectionGeneration,
          action,
          ...extra,
        }),
      }
    );
    if (!resp.ok) {
      let errorCode = `HTTP_${resp.status}`;
      let message = `Live control failed (HTTP ${resp.status})`;
      try {
        const errBody = (await resp.json()) as {
          errorCode?: string;
          message?: string;
        };
        if (errBody.errorCode) errorCode = errBody.errorCode;
        if (errBody.message) message = errBody.message;
      } catch {
        // ignore
      }
      throw {
        code: errorCode,
        message,
        requiresByok: errorCode === 'LIVE_VIDEO_REQUIRES_BYOK',
      };
    }
  }

  async setMuted(muted: boolean): Promise<void> {
    this.muted = muted;
    this.localStream?.getAudioTracks().forEach((track) => {
      track.enabled = !muted;
    });
    await this.sendControl('mute', { enabled: muted }).catch(() => {});
  }

  async stopPlayback(): Promise<void> {
    this.flushGeminiAudioQueue();
    if (this.admission?.provider === 'open_ai') {
      const modelName = extractModelNameFromId(this.admission.modelId);
      this.sendOpenAiEvent({
        type: modelName.startsWith('gpt-live')
          ? 'playback.stop'
          : 'response.cancel',
      });
    } else if (this.admission?.provider === 'dash_scope') {
      if (!this.dashScopeServerConfigured) {
        this.sendDashScopeEvent({ type: 'response.cancel' });
      }
    }
    this.callbacks.onAssistantSpeaking?.(false);
    await this.sendControl('stopPlayback').catch(() => {});
  }

  async setVideoEnabled(enabled: boolean): Promise<boolean> {
    if (enabled === this.videoEnabled) {
      return this.videoEnabled;
    }
    await this.sendControl('video', { enabled });

    if (enabled) {
      const camStream = await navigator.mediaDevices.getUserMedia({
        video: {
          facingMode: this.facingMode,
          width: { ideal: 640 },
          height: { ideal: 480 },
        },
      });
      const newVideoTrack = camStream.getVideoTracks()[0];
      if (!newVideoTrack) {
        return false;
      }
      if (!this.localStream) {
        this.localStream = new MediaStream();
      }
      this.localStream.getVideoTracks().forEach((t) => {
        t.stop();
        this.localStream?.removeTrack(t);
      });
      this.localStream.addTrack(newVideoTrack);
      this.videoEnabled = true;

      if (this.pc) {
        const videoSender =
          this.dashScopeVideoSender ??
          this.pc.getSenders().find((s) => s.track?.kind === 'video');
        if (videoSender) {
          await videoSender.replaceTrack(newVideoTrack);
        }
      }
      if (this.admission?.provider === 'google_ai' && !this.frameTimer) {
        this.startVideoFrameLoop((jpegBase64) => {
          this.sendGeminiJson({
            realtimeInput: {
              video: { mimeType: 'image/jpeg', data: jpegBase64 },
            },
          });
        }, 1000);
      }
      this.callbacks.onLocalStream?.(new MediaStream(this.localStream.getTracks()));
      return true;
    } else {
      this.videoEnabled = false;
      if (this.dashScopeVideoAttachTimer !== null) {
        window.clearTimeout(this.dashScopeVideoAttachTimer);
        this.dashScopeVideoAttachTimer = null;
      }
      if (this.dashScopeVideoSender && !this.screenSharing) {
        await this.dashScopeVideoSender.replaceTrack(null).catch(() => {});
      }
      this.localStream?.getVideoTracks().forEach((track) => {
        track.stop();
        this.localStream?.removeTrack(track);
      });
      if (!this.screenSharing) {
        this.stopVideoFrameLoop();
      }
      this.callbacks.onLocalStream?.(
        this.localStream ? new MediaStream(this.localStream.getTracks()) : null
      );
      return false;
    }
  }

  async flipCamera(): Promise<void> {
    if (!this.videoEnabled) return;
    this.facingMode = this.facingMode === 'user' ? 'environment' : 'user';
    const camStream = await navigator.mediaDevices.getUserMedia({
      video: {
        facingMode: this.facingMode,
        width: { ideal: 640 },
        height: { ideal: 480 },
      },
    });
    const newVideoTrack = camStream.getVideoTracks()[0];
    if (!newVideoTrack || !this.localStream) return;

    this.localStream.getVideoTracks().forEach((t) => {
      t.stop();
      this.localStream?.removeTrack(t);
    });
    this.localStream.addTrack(newVideoTrack);

    if (this.pc) {
      const videoSender =
        this.dashScopeVideoSender ??
        this.pc.getSenders().find((s) => s.track?.kind === 'video');
      if (videoSender) {
        await videoSender.replaceTrack(newVideoTrack);
      }
    }
    this.callbacks.onLocalStream?.(new MediaStream(this.localStream.getTracks()));
  }

  async setScreenShareEnabled(enabled: boolean): Promise<boolean> {
    if (!supportsBrowserScreenShare()) {
      return false;
    }
    if (enabled === this.screenSharing) {
      return this.screenSharing;
    }
    await this.sendControl('screen', { enabled });

    if (enabled) {
      const display = await navigator.mediaDevices.getDisplayMedia({
        video: true,
        audio: false,
      });
      this.screenStream = display;
      this.screenSharing = true;
      const screenTrack = display.getVideoTracks()[0];
      if (screenTrack) {
        screenTrack.onended = () => {
          void this.setScreenShareEnabled(false).catch(() => {});
        };
        if (this.pc) {
          const videoSender =
            this.dashScopeVideoSender ??
            this.pc.getSenders().find((s) => s.track?.kind === 'video');
          if (videoSender) {
            await videoSender.replaceTrack(screenTrack);
          }
        }
      }
      if (this.admission?.provider === 'google_ai' && !this.frameTimer) {
        this.startVideoFrameLoop((jpegBase64) => {
          this.sendGeminiJson({
            realtimeInput: {
              video: { mimeType: 'image/jpeg', data: jpegBase64 },
            },
          });
        }, 1000);
      }
      this.callbacks.onLocalStream?.(display);
      return true;
    } else {
      this.screenSharing = false;
      this.screenStream?.getTracks().forEach((t) => t.stop());
      this.screenStream = null;
      if (!this.videoEnabled) {
        this.stopVideoFrameLoop();
      }
      const cameraTrack = this.localStream?.getVideoTracks()[0] ?? null;
      if (this.pc) {
        const videoSender =
          this.dashScopeVideoSender ??
          this.pc.getSenders().find((s) => s.track?.kind === 'video');
        if (videoSender) {
          await videoSender.replaceTrack(cameraTrack);
        }
      }
      this.callbacks.onLocalStream?.(
        this.localStream ? new MediaStream(this.localStream.getTracks()) : null
      );
      return false;
    }
  }

  async hangup(reason = 'USER_CLOSED'): Promise<void> {
    if (this.disposed) return;
    this.disposed = true;
    const hadAdmission = Boolean(this.admission);
    this.cleanupMediaAndTransport();
    if (hadAdmission) {
      await this.sendControl('close').catch(() => {});
    }
    this.setPhase('ended');
    this.callbacks.onEnded?.(reason);
  }

  private teardownPeerConnection(): void {
    if (this.disconnectGraceTimer !== null) {
      window.clearTimeout(this.disconnectGraceTimer);
      this.disconnectGraceTimer = null;
    }
    if (this.dashScopeConnectTimer !== null) {
      window.clearTimeout(this.dashScopeConnectTimer);
      this.dashScopeConnectTimer = null;
    }
    if (this.dashScopeInitFallbackTimer !== null) {
      window.clearTimeout(this.dashScopeInitFallbackTimer);
      this.dashScopeInitFallbackTimer = null;
    }
    if (this.dashScopeVideoAttachTimer !== null) {
      window.clearTimeout(this.dashScopeVideoAttachTimer);
      this.dashScopeVideoAttachTimer = null;
    }
    this.dashScopeChannels.forEach((ch) => {
      try {
        ch.close();
      } catch {
        // ignore
      }
    });
    this.dashScopeChannels.clear();
    this.dashScopeEventChannel = null;
    this.dashScopeAudioSender = null;
    this.dashScopeVideoSender = null;
    this.dashScopeSessionCreated = false;
    this.dashScopeUpdateSent = false;
    this.dashScopeMediaStarted = false;
    this.dashScopeServerConfigured = false;
    this.dashScopeSessionConfig = null;
    this.dashScopeAssistantTextById.clear();
    try {
      this.dataChannel?.close();
    } catch {
      // ignore
    }
    this.dataChannel = null;
    try {
      this.pc?.close();
    } catch {
      // ignore
    }
    this.pc = null;
    if (this.remoteAudioEl) {
      this.remoteAudioEl.srcObject = null;
      this.remoteAudioEl.remove();
      this.remoteAudioEl = null;
    }
  }

  private cleanupMediaAndTransport(): void {
    this.stopVideoFrameLoop();
    this.flushGeminiAudioQueue();

    if (this.eventSource) {
      this.eventSource.close();
      this.eventSource = null;
    }

    if (this.geminiWs) {
      try {
        this.geminiWs.close(1000, 'closed');
      } catch {
        // ignore
      }
      this.geminiWs = null;
    }

    this.teardownPeerConnection();

    if (this.micProcessor) {
      try {
        this.micProcessor.disconnect();
      } catch {
        // ignore
      }
      this.micProcessor = null;
    }
    if (this.micSource) {
      try {
        this.micSource.disconnect();
      } catch {
        // ignore
      }
      this.micSource = null;
    }
    if (this.silentGain) {
      try {
        this.silentGain.disconnect();
      } catch {
        // ignore
      }
      this.silentGain = null;
    }
    if (this.audioCtx) {
      void this.audioCtx.close().catch(() => {});
      this.audioCtx = null;
    }

    this.localStream?.getTracks().forEach((t) => t.stop());
    this.localStream = null;
    this.screenStream?.getTracks().forEach((t) => t.stop());
    this.screenStream = null;
    this.callbacks.onLocalStream?.(null);
  }
}
