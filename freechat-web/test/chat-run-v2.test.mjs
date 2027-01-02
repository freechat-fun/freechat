import assert from 'node:assert/strict';
import test from 'node:test';
import {
  buildV3RunEventsUrl,
  ChatRunV2Error,
  createRunV2State,
  fetchPersistedMessageTextV2,
  markTerminalMessageUnavailableV2,
  parseRunEventV2,
  reconcileTerminalMessageV2,
  reduceRunEventV2,
  subscribeChatRunV2,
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

test('Terminal reconciliation parses real ChatMessageRecordDTO and separates run success from final-message availability on 404', async () => {
  const dto = {
    message: {
      messageId: 42,
      role: 'assistant',
      contents: [{ type: 'text', content: 'audited final text' }],
    },
    gmtCreate: '2027-01-02T19:48:33',
  };

  const sseBody = [
    `data: ${JSON.stringify({
      v: 2,
      event: 'reasoning.delta',
      run_id: RUN_ID,
      chat_id: CHAT_ID,
      seq: 'd:1',
      durable: false,
      timestamp_ms: 1700000000100,
      driver: 'FOREGROUND',
      target_version: 1,
      state: 'RUNNING',
      visibility: 'public',
      payload: { delta: 'internal reasoning draft' },
    })}`,
    '',
    `data: ${JSON.stringify({
      v: 2,
      event: 'message.delta',
      run_id: RUN_ID,
      chat_id: CHAT_ID,
      seq: 'd:2',
      durable: false,
      timestamp_ms: 1700000000110,
      driver: 'FOREGROUND',
      target_version: 1,
      state: 'RUNNING',
      visibility: 'public',
      payload: { delta: 'stale draft reply' },
    })}`,
    '',
    `data: ${JSON.stringify({
      v: 2,
      event: 'run.terminal',
      run_id: RUN_ID,
      chat_id: CHAT_ID,
      seq: '1',
      durable: true,
      timestamp_ms: 1700000000200,
      driver: 'FOREGROUND',
      target_version: 1,
      state: 'SUCCEEDED',
      visibility: 'public',
      payload: { state: 'SUCCEEDED', result_message_id: 42 },
    })}`,
    '',
    '',
  ].join('\n');

  const origFetch = globalThis.fetch;
  const origWindow = globalThis.window;
  const origDocument = globalThis.document;
  globalThis.window = globalThis;
  globalThis.document = {
    hidden: false,
    addEventListener() {},
    removeEventListener() {},
  };

  try {
    let lookupStatus = 200;
    const requestedUrls = [];
    globalThis.fetch = async (url) => {
      const u = String(url);
      requestedUrls.push(u);
      if (u.includes('/api/v3/chat/message/')) {
        if (lookupStatus === 404) {
          return new Response('Not Found', { status: 404 });
        }
        return new Response(JSON.stringify(dto), {
          status: 200,
          headers: { 'content-type': 'application/json' },
        });
      }
      return new Response(sseBody, {
        status: 200,
        headers: { 'content-type': 'text/event-stream' },
      });
    };

    // 1. Direct point-lookup matches message.messageId === 42 and rejects mismatch 99.
    assert.equal(await fetchPersistedMessageTextV2(CHAT_ID, 42), 'audited final text');
    assert.equal(requestedUrls[0], `/api/v3/chat/message/${CHAT_ID}/42`);
    assert.equal(await fetchPersistedMessageTextV2(CHAT_ID, 99), undefined);

    // 2. When point-lookup succeeds (200), terminal callback fires ONCE with loaded audited text.
    const okEvents = [];
    const okFinal = await subscribeChatRunV2({
      chatId: CHAT_ID,
      runId: RUN_ID,
      onState(st, env) {
        okEvents.push({
          event: env.event,
          state: st.state,
          text: st.text,
          thinking: st.thinking,
          resultMessageStatus: st.resultMessageStatus,
          needsCatchUp: st.needsCatchUp,
        });
      },
    });
    const okTerminals = okEvents.filter((e) => e.event === 'run.terminal');
    assert.equal(okTerminals.length, 1);
    assert.equal(okTerminals[0].state, 'SUCCEEDED');
    assert.equal(okTerminals[0].resultMessageStatus, 'loaded');
    assert.equal(okTerminals[0].text, 'audited final text');
    assert.equal(okTerminals[0].thinking, '');
    assert.equal(okTerminals[0].needsCatchUp, false);
    assert.equal(okFinal.resultMessageStatus, 'loaded');
    assert.equal(okFinal.text, 'audited final text');

    // 3. When point-lookup returns 404, run state stays SUCCEEDED but resultMessageStatus is 'unavailable'
    //    and stale draft/thinking MUST NOT be published as final output!
    lookupStatus = 404;
    const missingEvents = [];
    const missingFinal = await subscribeChatRunV2({
      chatId: CHAT_ID,
      runId: RUN_ID,
      onState(st, env) {
        missingEvents.push({
          event: env.event,
          state: st.state,
          text: st.text,
          thinking: st.thinking,
          resultMessageId: st.resultMessageId,
          resultMessageStatus: st.resultMessageStatus,
          needsCatchUp: st.needsCatchUp,
        });
      },
    });
    const missingTerminals = missingEvents.filter((e) => e.event === 'run.terminal');
    assert.equal(missingTerminals.length, 1);
    assert.equal(missingTerminals[0].state, 'SUCCEEDED');
    assert.equal(missingTerminals[0].resultMessageId, 42);
    assert.equal(missingTerminals[0].resultMessageStatus, 'unavailable');
    assert.equal(missingTerminals[0].text, '');
    assert.equal(missingTerminals[0].thinking, '');
    assert.equal(missingTerminals[0].needsCatchUp, true);
    assert.equal(missingFinal.state, 'SUCCEEDED');
    assert.equal(missingFinal.resultMessageStatus, 'unavailable');
    assert.equal(missingFinal.text, '');
    assert.equal(missingFinal.thinking, '');
    assert.equal(missingFinal.needsCatchUp, true);

    // Pure helpers remain consistent.
    const base = createRunV2State({ chatId: CHAT_ID, runId: RUN_ID });
    assert.equal(reconcileTerminalMessageV2(base, 'ok').resultMessageStatus, 'loaded');
    assert.equal(markTerminalMessageUnavailableV2(base).resultMessageStatus, 'unavailable');
  } finally {
    globalThis.fetch = origFetch;
    globalThis.window = origWindow;
    globalThis.document = origDocument;
  }
});
