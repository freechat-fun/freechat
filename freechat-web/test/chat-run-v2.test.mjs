import assert from 'node:assert/strict';
import test from 'node:test';
import {
  buildV3RunEventsUrl,
  ChatRunV2Error,
  createRunV2State,
  parseRunEventV2,
  reduceRunEventV2,
} from '../src/libs/chat_run_v2.ts';

const RUN_ID = '11111111-2222-3333-4444-555555555555';
const CHAT_ID = 'chat-v3-1';

function durableFrame(seq, event, state, payload = {}, overrides = {}) {
  return parseRunEventV2(
    JSON.stringify({
      v: 2,
      event,
      run_id: RUN_ID,
      chat_id: CHAT_ID,
      seq,
      durable: true,
      timestamp_ms: 1700000000000,
      driver: 'FOREGROUND',
      target_version: 1,
      state,
      visibility: 'public',
      payload,
      ...overrides,
    })
  );
}

function deltaFrame(deltaSeq, event, delta) {
  return parseRunEventV2(
    JSON.stringify({
      v: 2,
      event,
      run_id: RUN_ID,
      chat_id: CHAT_ID,
      seq: `d:${deltaSeq}`,
      durable: false,
      timestamp_ms: 1700000000100,
      driver: 'FOREGROUND',
      target_version: 1,
      state: 'RUNNING',
      visibility: 'public',
      payload: { delta },
    })
  );
}

test('E01/E02: handles BigInt seq > 2^53 accurately and builds decimal reconnect URL', () => {
  const highStart = '9007199254740995'; // > Number.MAX_SAFE_INTEGER (9007199254740991)
  const highNext = '9007199254740996';

  let state = createRunV2State({ chatId: CHAT_ID, runId: RUN_ID });
  const r1 = reduceRunEventV2(
    state,
    durableFrame(highStart, 'run.started', 'RUNNING', { claimEpoch: 1 })
  );
  assert.equal(r1.action, 'applied');
  assert.equal(r1.state.durableCursor.toString(), highStart);

  const r2 = reduceRunEventV2(
    r1.state,
    durableFrame(highNext, 'run.terminal', 'SUCCEEDED', {
      state: 'SUCCEEDED',
      result_message_id: 42,
    })
  );
  assert.equal(r2.action, 'applied');
  assert.equal(r2.state.durableCursor.toString(), highNext);
  assert.equal(r2.state.terminal, true);
  assert.equal(r2.state.resultMessageId, 42);
  assert.equal(
    buildV3RunEventsUrl(CHAT_ID, RUN_ID, r2.state.durableCursor),
    `/api/v3/chat/runs/${CHAT_ID}/${RUN_ID}/events?afterSeq=${highNext}`
  );
});

test('E01: ignores identical duplicate seq, rejects conflicting payload on same seq, and flags gaps', () => {
  let state = createRunV2State({ chatId: CHAT_ID, runId: RUN_ID });

  const queued = durableFrame('1', 'run.queued', 'QUEUED', { driver: 'FOREGROUND' });
  state = reduceRunEventV2(state, queued).state;
  assert.equal(state.durableCursor, 1n);

  // Identical duplicate is ignored cleanly.
  const dup = reduceRunEventV2(state, queued);
  assert.equal(dup.action, 'ignored_duplicate');
  assert.equal(dup.state.durableCursor, 1n);

  // Conflicting payload on same seq throws SEQ_PAYLOAD_CONFLICT.
  assert.throws(
    () =>
      reduceRunEventV2(
        state,
        durableFrame('1', 'run.queued', 'QUEUED', { driver: 'TASK' })
      ),
    (err) => err instanceof ChatRunV2Error && err.code === 'SEQ_PAYLOAD_CONFLICT'
  );

  // Gap (seq 3 when cursor is 1) flags needsCatchUp without advancing cursor.
  const gap = reduceRunEventV2(
    state,
    durableFrame('3', 'run.terminal', 'SUCCEEDED', { state: 'SUCCEEDED' })
  );
  assert.equal(gap.action, 'gap_detected');
  assert.equal(gap.expectedSeq, '2');
  assert.equal(gap.actualSeq, '3');
  assert.equal(gap.state.needsCatchUp, true);
  assert.equal(gap.state.durableCursor, 1n);
});

test('E01/E02: deduplicates ephemeral deltas without advancing durableCursor and rejects wrong run', () => {
  let state = createRunV2State({ chatId: CHAT_ID, runId: RUN_ID });
  state = reduceRunEventV2(state, durableFrame('1', 'run.queued', 'QUEUED')).state;
  state = reduceRunEventV2(state, durableFrame('2', 'run.started', 'RUNNING')).state;

  state = reduceRunEventV2(state, deltaFrame(1, 'reasoning.delta', 'think ')).state;
  state = reduceRunEventV2(state, deltaFrame(2, 'message.delta', 'hello ')).state;
  // Duplicate delta d:2 ignored.
  const dupDelta = reduceRunEventV2(state, deltaFrame(2, 'message.delta', 'hello '));
  assert.equal(dupDelta.action, 'ignored_duplicate');
  state = reduceRunEventV2(dupDelta.state, deltaFrame(3, 'message.delta', 'world')).state;

  assert.equal(state.thinking, 'think ');
  assert.equal(state.text, 'hello world');
  assert.equal(state.durableCursor, 2n);

  // Wrong chat_id or run_id rejected.
  assert.throws(
    () =>
      reduceRunEventV2(
        state,
        durableFrame('3', 'run.terminal', 'SUCCEEDED', {}, { chat_id: 'other-chat' })
      ),
    (err) => err instanceof ChatRunV2Error && err.code === 'RUN_SCOPE_MISMATCH'
  );
});
