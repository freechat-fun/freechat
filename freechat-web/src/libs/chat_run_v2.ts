import { fetchEventSource } from '@microsoft/fetch-event-source';

export interface RunEventEnvelopeV2 {
  v: 2;
  event: string;
  run_id: string;
  chat_id: string;
  seq: string;
  durable: boolean;
  timestamp_ms: number;
  driver: string;
  target_version: number;
  state: string;
  visibility: string;
  payload: Record<string, unknown>;
}

export interface RunV2State {
  chatId: string;
  runId: string;
  targetVersion: number;
  driver: string;
  state: string;
  durableCursor: bigint;
  text: string;
  thinking: string;
  resultMessageId?: number;
  errorCode?: string;
  terminal: boolean;
  needsCatchUp: boolean;
  seenDurablePayloads: Map<string, string>;
  seenDeltaSeqs: Set<string>;
}

export type ReduceResult =
  | { action: 'applied'; state: RunV2State }
  | { action: 'ignored_duplicate'; state: RunV2State }
  | { action: 'gap_detected'; state: RunV2State; expectedSeq: string; actualSeq: string };

export class ChatRunV2Error extends Error {
  readonly code: string;

  constructor(code: string, message: string) {
    super(message);
    this.name = 'ChatRunV2Error';
    this.code = code;
  }
}

const DECIMAL_SEQ_RE = /^[1-9][0-9]*$/;
const DELTA_SEQ_RE = /^d:[1-9][0-9]*$/;

export function createRunV2State(params: {
  chatId: string;
  runId: string;
  targetVersion?: number;
  driver?: string;
  afterSeq?: string;
}): RunV2State {
  const initialCursor =
    params.afterSeq && /^[0-9]+$/.test(params.afterSeq)
      ? BigInt(params.afterSeq)
      : 0n;
  return {
    chatId: params.chatId,
    runId: params.runId,
    targetVersion: params.targetVersion ?? 1,
    driver: params.driver ?? 'FOREGROUND',
    state: 'QUEUED',
    durableCursor: initialCursor,
    text: '',
    thinking: '',
    terminal: false,
    needsCatchUp: false,
    seenDurablePayloads: new Map(),
    seenDeltaSeqs: new Set(),
  };
}

export function parseRunEventV2(raw: string): RunEventEnvelopeV2 {
  let parsed: unknown;
  try {
    parsed = JSON.parse(raw);
  } catch {
    throw new ChatRunV2Error('INVALID_ENVELOPE', 'Invalid v2 event JSON');
  }
  if (!parsed || typeof parsed !== 'object') {
    throw new ChatRunV2Error('INVALID_ENVELOPE', 'Event envelope must be an object');
  }
  const obj = parsed as Record<string, unknown>;
  if (
    obj.v !== 2 ||
    typeof obj.event !== 'string' ||
    typeof obj.run_id !== 'string' ||
    typeof obj.chat_id !== 'string' ||
    typeof obj.seq !== 'string' ||
    typeof obj.durable !== 'boolean' ||
    typeof obj.target_version !== 'number' ||
    typeof obj.state !== 'string' ||
    typeof obj.payload !== 'object' ||
    obj.payload === null
  ) {
    throw new ChatRunV2Error('INVALID_ENVELOPE', 'Malformed v2 event envelope');
  }
  if (obj.durable && !DECIMAL_SEQ_RE.test(obj.seq)) {
    throw new ChatRunV2Error(
      'INVALID_SEQ',
      `Durable seq must be positive decimal string: ${obj.seq}`
    );
  }
  if (!obj.durable && !DELTA_SEQ_RE.test(obj.seq)) {
    throw new ChatRunV2Error(
      'INVALID_DELTA_SEQ',
      `Ephemeral delta seq must match d:<n>: ${obj.seq}`
    );
  }
  return obj as unknown as RunEventEnvelopeV2;
}

function canonicalPayloadKey(envelope: RunEventEnvelopeV2): string {
  return JSON.stringify({
    event: envelope.event,
    state: envelope.state,
    target_version: envelope.target_version,
    payload: envelope.payload,
  });
}

/**
 * Pure v2 run event reducer (§12 / E01 / E02):
 * - Validates chat_id, run_id, and target_version.
 * - Uses BigInt for decimal seq strings so seq > 2^53 never loses precision.
 * - Ignores exact duplicate durable frames (seq <= cursor with identical payload).
 * - Throws SEQ_PAYLOAD_CONFLICT on same seq with differing payload.
 * - Flags needsCatchUp on seq gap without corrupting cursor.
 * - Deduplicates ephemeral deltas (d:<n>) without advancing durableCursor.
 */
export function reduceRunEventV2(
  state: RunV2State,
  envelope: RunEventEnvelopeV2
): ReduceResult {
  if (envelope.chat_id !== state.chatId || envelope.run_id !== state.runId) {
    throw new ChatRunV2Error(
      'RUN_SCOPE_MISMATCH',
      `Envelope (${envelope.chat_id}/${envelope.run_id}) does not match active run`
    );
  }
  if (envelope.target_version < state.targetVersion) {
    return { action: 'ignored_duplicate', state };
  }

  // Ephemeral streaming delta (durable = false, seq = "d:<n>").
  if (!envelope.durable) {
    if (state.seenDeltaSeqs.has(envelope.seq)) {
      return { action: 'ignored_duplicate', state };
    }
    const nextDeltas = new Set(state.seenDeltaSeqs);
    nextDeltas.add(envelope.seq);
    const delta =
      typeof envelope.payload.delta === 'string' ? envelope.payload.delta : '';
    const nextState: RunV2State = {
      ...state,
      driver: envelope.driver || state.driver,
      targetVersion: envelope.target_version,
      seenDeltaSeqs: nextDeltas,
      text: envelope.event === 'message.delta' ? state.text + delta : state.text,
      thinking:
        envelope.event === 'reasoning.delta'
          ? state.thinking + delta
          : state.thinking,
    };
    return { action: 'applied', state: nextState };
  }

  // Durable lifecycle checkpoint (durable = true, seq = decimal string).
  const seqBig = BigInt(envelope.seq);
  const payloadKey = canonicalPayloadKey(envelope);

  if (seqBig <= state.durableCursor) {
    const prior = state.seenDurablePayloads.get(envelope.seq);
    if (prior !== undefined && prior !== payloadKey) {
      throw new ChatRunV2Error(
        'SEQ_PAYLOAD_CONFLICT',
        `Conflicting payload for already-applied durable seq ${envelope.seq}`
      );
    }
    return { action: 'ignored_duplicate', state };
  }

  // Gap check when cursor is already established.
  if (state.durableCursor > 0n && seqBig > state.durableCursor + 1n) {
    return {
      action: 'gap_detected',
      state: { ...state, needsCatchUp: true },
      expectedSeq: (state.durableCursor + 1n).toString(),
      actualSeq: envelope.seq,
    };
  }

  const nextPayloads = new Map(state.seenDurablePayloads);
  nextPayloads.set(envelope.seq, payloadKey);

  const isTerminal = envelope.event === 'run.terminal';
  const payloadState =
    typeof envelope.payload.state === 'string'
      ? envelope.payload.state
      : envelope.state;
  const resultMessageId =
    typeof envelope.payload.result_message_id === 'number'
      ? envelope.payload.result_message_id
      : state.resultMessageId;
  const errorCode =
    typeof envelope.payload.error_code === 'string'
      ? envelope.payload.error_code
      : state.errorCode;

  const nextState: RunV2State = {
    ...state,
    driver: envelope.driver || state.driver,
    targetVersion: envelope.target_version,
    state: payloadState,
    durableCursor: seqBig,
    resultMessageId,
    errorCode,
    terminal: state.terminal || isTerminal,
    needsCatchUp: false,
    seenDurablePayloads: nextPayloads,
  };
  return { action: 'applied', state: nextState };
}

export function buildV3RunEventsUrl(
  chatId: string,
  runId: string,
  afterSeq: bigint | string = 0n
): string {
  const cursor = typeof afterSeq === 'bigint' ? afterSeq.toString() : afterSeq;
  return `/api/v3/chat/runs/${encodeURIComponent(chatId)}/${encodeURIComponent(
    runId
  )}/events?afterSeq=${encodeURIComponent(cursor)}`;
}

export async function subscribeChatRunV2(options: {
  chatId: string;
  runId: string;
  initialState?: RunV2State;
  signal?: AbortSignal;
  onState: (state: RunV2State, envelope: RunEventEnvelopeV2) => void;
  onGap?: (state: RunV2State) => void;
  onError?: (error: Error) => void;
}): Promise<RunV2State> {
  let current =
    options.initialState ??
    createRunV2State({ chatId: options.chatId, runId: options.runId });

  const url = buildV3RunEventsUrl(
    options.chatId,
    options.runId,
    current.durableCursor
  );
  const headers: Record<string, string> = {};
  if (current.durableCursor > 0n) {
    headers['Last-Event-ID'] = `${options.runId}:${current.durableCursor.toString()}`;
  }

  await fetchEventSource(url, {
    method: 'GET',
    headers,
    signal: options.signal,
    openWhenHidden: true,
    onmessage(msg) {
      if (!msg.data) {
        return;
      }
      const envelope = parseRunEventV2(msg.data);
      const reduced = reduceRunEventV2(current, envelope);
      current = reduced.state;
      if (reduced.action === 'gap_detected') {
        options.onGap?.(current);
      } else if (reduced.action === 'applied') {
        options.onState(current, envelope);
      }
    },
    onerror(err) {
      const error = err instanceof Error ? err : new Error(String(err));
      options.onError?.(error);
      throw error;
    },
  });

  return current;
}
