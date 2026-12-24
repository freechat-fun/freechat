import test from 'node:test';
import assert from 'node:assert/strict';
import {
  LiveSessionController,
  formatLiveUsageLabel,
  parseLiveParams,
} from '../src/libs/live_chat.ts';

test('L04: five live controls (stopPlayback/cancelTask/mute/videoOff/close) are strictly independent and videoOff stops tracks', async () => {
  const sent = [];
  const transport = {
    async sendControl(chatId, liveId, cmd) {
      sent.push({ chatId, liveId, ...cmd });
    },
  };

  let audioStopped = 0;
  let videoStopped = 0;
  const audioTrack = {
    kind: 'audio',
    enabled: true,
    stop() {
      audioStopped += 1;
    },
  };
  const videoTrack = {
    kind: 'video',
    enabled: true,
    stop() {
      videoStopped += 1;
    },
  };

  const ctrl = new LiveSessionController('chat-1', 'live-1', 1, transport, {
    audioTracks: [audioTrack],
    videoTracks: [videoTrack],
    activeTaskIds: ['task-a', 'task-b'],
  });

  // 1. stopPlayback MUST NOT cancel tasks, mute mic, or close session
  await ctrl.stopPlayback();
  assert.equal(ctrl.snapshot().playbackActive, false);
  assert.deepEqual(ctrl.snapshot().activeTaskIds, ['task-a', 'task-b']);
  assert.equal(ctrl.snapshot().closed, false);
  assert.equal(audioStopped, 0);
  assert.equal(videoStopped, 0);

  // 2. mute MUST toggle audio track enabled only (not stop tracks, not cancel tasks, not close)
  await ctrl.setMuted(true);
  assert.equal(audioTrack.enabled, false);
  assert.equal(audioStopped, 0);
  assert.deepEqual(ctrl.snapshot().activeTaskIds, ['task-a', 'task-b']);
  assert.equal(ctrl.snapshot().closed, false);

  // 3. videoOff MUST call stop() on video tracks and leave audio & background tasks intact
  await ctrl.videoOff();
  assert.equal(videoStopped, 1);
  assert.equal(audioStopped, 0);
  assert.equal(ctrl.snapshot().videoOn, false);
  assert.deepEqual(ctrl.snapshot().activeTaskIds, ['task-a', 'task-b']);
  assert.equal(ctrl.snapshot().closed, false);

  // 4. cancelTask removes only target task without closing Live session
  await ctrl.cancelTask('task-a', 2);
  assert.deepEqual(ctrl.snapshot().activeTaskIds, ['task-b']);
  assert.equal(ctrl.snapshot().closed, false);

  // 5. close(CONTINUE) stops remaining audio track and preserves task-b
  await ctrl.close('CONTINUE');
  assert.equal(audioStopped, 1);
  assert.equal(ctrl.snapshot().closed, true);
  assert.deepEqual(ctrl.snapshot().activeTaskIds, ['task-b']);

  assert.deepEqual(
    sent.map((c) => c.action),
    ['stopPlayback', 'mute', 'video', 'cancelTask', 'close']
  );
  assert.equal(sent[4].backgroundPolicy, 'CONTINUE');
});

test('L08 & L13: reconnect advances connectionGeneration and quota events map cleanly to BYOK prompts', async () => {
  const transport = { async sendControl() {} };
  let videoStopped = 0;
  const ctrl = new LiveSessionController('chat-2', 'live-1', 1, transport, {
    videoTracks: [
      {
        kind: 'video',
        enabled: true,
        stop() {
          videoStopped += 1;
        },
      },
    ],
  });

  ctrl.handleServerEvent('live.quota_warning', { remainingSeconds: 28 });
  assert.equal(ctrl.snapshot().quotaWarningRemainingSeconds, 28);
  assert.equal(ctrl.snapshot().closed, false);

  ctrl.handleErrorCode('LIVE_VIDEO_REQUIRES_BYOK');
  assert.equal(ctrl.snapshot().byokPromptReason, 'LIVE_VIDEO_REQUIRES_BYOK');

  ctrl.handleServerEvent('live.quota_exhausted');
  assert.equal(ctrl.snapshot().quotaExhausted, true);
  assert.equal(ctrl.snapshot().byokPromptReason, 'LIVE_QUOTA_EXHAUSTED');
  assert.equal(ctrl.snapshot().closed, true);
  assert.equal(videoStopped, 1);

  ctrl.reconnect('live-2', 2);
  assert.equal(ctrl.snapshot().liveId, 'live-2');
  assert.equal(ctrl.snapshot().connectionGeneration, 2);
  assert.equal(ctrl.snapshot().videoOn, false);
  assert.equal(ctrl.snapshot().closed, false);
});

test('L10 & L11: Live params defaults videoRequiresByok=true and usage label formats creator quota vs BYOK', () => {
  const defaults = parseLiveParams(undefined);
  assert.equal(defaults.videoRequiresByok, true);
  assert.equal(defaults.speechEagerness, 'medium');

  assert.equal(
    formatLiveUsageLabel(
      { liveQuota: 300, liveQuotaType: 'seconds' },
      { liveUsageSeconds: 90 }
    ),
    '1.5/5 min'
  );
  // Chatter BYOK shows '-'
  assert.equal(
    formatLiveUsageLabel(
      { liveQuota: 300, liveQuotaType: 'seconds', liveApiKeyValue: 'sk-byok' },
      { liveUsageSeconds: 90 }
    ),
    '-'
  );
  // Unlimited shows '-'
  assert.equal(
    formatLiveUsageLabel(
      { liveQuota: 300, liveQuotaType: 'none' },
      { liveUsageSeconds: 90 }
    ),
    '-'
  );
});
