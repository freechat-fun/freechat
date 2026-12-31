package fun.freechat.service.chat.live;

import static org.junit.jupiter.api.Assertions.*;

import fun.freechat.mapper.ChatLiveCoordinationMapper;
import fun.freechat.model.CharacterBackend;
import fun.freechat.model.ChatContext;
import fun.freechat.model.ChatLiveSegment;
import fun.freechat.model.PromptTask;
import fun.freechat.service.ai.AiApiKeyService;
import fun.freechat.service.ai.CloseableAiApiKey;
import fun.freechat.service.enums.ModelType;
import java.lang.reflect.Proxy;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * Unit tests for Slice C6 Live subsystem covering L03, L06, L09, L10, L11.
 */
@Timeout(15)
class HarnessC6LiveUnitTest {

    private static final class MutableClock extends Clock {
        private Instant current;

        MutableClock(Instant start) {
            this.current = start;
        }

        void advance(Duration d) {
            current = current.plus(d);
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return current;
        }
    }

    @Test
    void l03TranscriptFragmentDedupOverlapsGapSealLateCorrectionAndNoAutoPromotion() {
        List<ChatLiveSegment> persisted = new ArrayList<>();
        AtomicInteger batchCalls = new AtomicInteger();
        ChatLiveCoordinationMapper fakeMapper = fakeSegmentMapper(persisted, batchCalls);

        MutableClock clock = new MutableClock(Instant.parse("2026-12-24T00:00:00Z"));
        LiveProperties props = new LiveProperties();
        props.setTranscriptFlushInterval(Duration.ofSeconds(5));
        TranscriptAssembler assembler = new TranscriptAssembler(fakeMapper, null, props, clock);
        assembler.registerSession("live-l03", "chat-1", "run-1");

        // Overlapping / out-of-order fragments and duplicate eventId
        var s1 = assembler.appendDelta("live-l03", "ev-1", "in", 100L, 400L, "Hello ");
        var s1Dup = assembler.appendDelta("live-l03", "ev-1", "in", 100L, 400L, "Hello ");
        assertEquals(s1.segmentSeq(), s1Dup.segmentSeq());
        assertEquals("Hello ", s1Dup.text());

        var s1Overlap = assembler.appendDelta("live-l03", "ev-2", "in", 350L, 900L, "world");
        assertEquals(s1.segmentSeq(), s1Overlap.segmentSeq());
        assertEquals(100L, s1Overlap.startMs());
        assertEquals(900L, s1Overlap.endMs());
        assertEquals("Hello world", s1Overlap.text());
        assertEquals("DRAFT", s1Overlap.segmentState());

        // Simultaneous bidirectional output does not close input draft
        var out1 = assembler.appendDelta("live-l03", "ev-3", "out", 500L, 1200L, "Hi there!");
        assertEquals("out", out1.direction());
        assertEquals(2L, out1.segmentSeq());

        // Long silence gap (>= 1500ms) seals previous input draft without promoting to CONFIRMED
        var s2 = assembler.appendDelta("live-l03", "ev-4", "in", 3000L, 3500L, "Second thought");
        assertEquals(3L, s2.segmentSeq());
        assertTrue(assembler.confirmedSegments("live-l03").isEmpty(), "VAD/seal must NEVER auto-promote to confirmed");

        // Explicit late correction increments transcriptRevision and promotes to CORRECTED
        var corrected = assembler.confirmOrCorrect("live-l03", 1L, "Hello wonderful world", "CORRECTION", 9001L);
        assertNotNull(corrected);
        assertEquals("CORRECTED", corrected.segmentState());
        assertEquals(2L, corrected.transcriptRevision());
        assertEquals(9001L, corrected.confirmedMessageId());
        assertEquals(1, assembler.confirmedSegments("live-l03").size());
        assertEquals(
                "Hello wonderful world",
                assembler.confirmedSegments("live-l03").getFirst().text());
    }

    @Test
    void l09ThirtySeconds150DeltasFlushBatchedAtMost8SqlWritesWithZeroLoss() {
        Map<Long, ChatLiveSegment> storedBySeq = new HashMap<>();
        AtomicInteger sqlBatchWrites = new AtomicInteger();
        ChatLiveCoordinationMapper fakeMapper = fakeSegmentMapperWithMap(storedBySeq, sqlBatchWrites);

        MutableClock clock = new MutableClock(Instant.parse("2026-12-24T00:00:00Z"));
        LiveProperties props = new LiveProperties();
        props.setTranscriptFlushInterval(Duration.ofSeconds(5));
        TranscriptAssembler assembler = new TranscriptAssembler(fakeMapper, null, props, clock);
        assembler.registerSession("live-l09", "chat-l09", "run-l09");

        // 150 continuous deltas across 30 seconds (200ms per delta)
        // Plus 1 silence gap seal around delta 75 and 1 delegation around delta 110
        long t = 0L;
        for (int i = 0; i < 150; i++) {
            if (i == 75) {
                t += 2_000L; // silence gap -> triggers segment seal
            }
            assembler.appendDelta("live-l09", "d-" + i, "in", t, t + 180L, "w" + i + " ");
            if (i == 110) {
                assembler.flushForDelegation("live-l09", t - 1000L, t + 180L);
            }
            t += 200L;
            clock.advance(Duration.ofMillis(200));
        }
        assembler.closeAndFlush("live-l09");

        // L09: MUST batch SQL writes (<= 8, NOT 150!) and lose zero text
        assertTrue(
                sqlBatchWrites.get() <= 8,
                "Expected <= 8 SQL batchUpsertSegments calls for 150 deltas, got " + sqlBatchWrites.get());
        assertTrue(sqlBatchWrites.get() >= 2, "Expected boundary flushes to persist segments");
        assertEquals(2, storedBySeq.size(), "Expected 2 sealed segments split by the silence gap");
        assertTrue(storedBySeq.get(1L).getTextRef() != null
                && !storedBySeq.get(1L).getTextRef().isBlank());
        assertTrue(storedBySeq.get(2L).getTextRef() != null
                && !storedBySeq.get(2L).getTextRef().isBlank());
    }

    @Test
    void transcriptAssemblerSeparatesUserAndAssistantDirections() {
        AtomicInteger sqlBatchWrites = new AtomicInteger(0);
        Map<Long, ChatLiveSegment> storedBySeq = new LinkedHashMap<>();
        ChatLiveCoordinationMapper fakeMapper = fakeSegmentMapperWithMap(storedBySeq, sqlBatchWrites);

        MutableClock clock = new MutableClock(Instant.parse("2026-12-25T00:00:00Z"));
        LiveProperties props = new LiveProperties();
        TranscriptAssembler assembler = new TranscriptAssembler(fakeMapper, null, props, clock);
        assembler.registerSession("live-dir", "chat-dir", "run-dir");

        assembler.appendDelta("live-dir", "evt-1", "user", 100L, 200L, "Hello");
        assembler.appendDelta("live-dir", "evt-2", "assistant", 220L, 400L, "Hey, good morning.");
        assembler.closeAndFlush("live-dir");

        assertEquals(2, storedBySeq.size());
        assertEquals("in", storedBySeq.get(1L).getDirection());
        assertEquals("Hello", storedBySeq.get(1L).getTextRef());
        assertEquals("out", storedBySeq.get(2L).getDirection());
        assertEquals("Hey, good morning.", storedBySeq.get(2L).getTextRef());
    }

    @Test
    void l10CapabilitiesCatalogAndSsrfEndpointValidator() {
        LiveProperties props = new LiveProperties();
        LiveCapabilityCatalog catalog = new LiveCapabilityCatalog(props);
        var caps = catalog.listCapabilities(null);
        assertFalse(caps.isEmpty());
        assertTrue(caps.stream().allMatch(c -> ModelType.LIVE.text().equals(c.type())));
        assertTrue(caps.stream().anyMatch(c -> "[open_ai]gpt-live-1.2|live".equals(c.modelId())));
        assertTrue(caps.stream().anyMatch(c -> "[google_ai]gemini-4-live|live".equals(c.modelId())));

        LiveEndpointValidator validator = new LiveEndpointValidator(props);
        assertDoesNotThrow(() -> validator.validateBaseUrlOrNull(null));
        assertDoesNotThrow(() -> validator.validateBaseUrlOrNull("https://api.openai.com/v1"));
        assertDoesNotThrow(() -> validator.validateBaseUrlOrNull("https://generativelanguage.googleapis.com/v1beta"));

        // SSRF & private IP & HTTP & unlisted host checks
        for (String forbidden : List.of(
                "http://api.openai.com/v1",
                "https://localhost/v1",
                "https://127.0.0.1/v1",
                "https://169.254.169.254/latest/meta-data",
                "https://10.0.0.1/v1",
                "https://192.168.1.10/v1",
                "https://[::1]/v1",
                "https://evil.example.com/v1")) {
            LiveException ex = assertThrows(
                    LiveException.class,
                    () -> validator.validateBaseUrlOrNull(forbidden),
                    "Expected forbidden baseUrl: " + forbidden);
            assertEquals("LIVE_ENDPOINT_FORBIDDEN", ex.errorCode());
            assertEquals(403, ex.httpStatus());
        }
    }

    @Test
    void l11FourTierCredentialResolutionStrictSameProviderIsolation() {
        AiApiKeyService fakeKeys = fakeApiKeyService(Map.of(
                "creator:openai-live", "sk-creator-live",
                "creator:dash-main", "sk-creator-dash",
                "chatter:openai-live", "sk-chatter-live",
                "chatter:openai-main", "sk-chatter-main"));
        LiveCredentialResolver resolver = new LiveCredentialResolver(fakeKeys);

        // Scenario A: Cross-provider mix (DashScope text + OpenAI Live)
        CharacterBackend crossBackend = new CharacterBackend()
                .withBackendId("b-cross")
                .withEnableLive((byte) 1)
                .withLiveModelId("[open_ai]gpt-live-1.2|live");
        PromptTask dashChatTask =
                new PromptTask().withModelId("[dash_scope]qwen-max|text2chat").withApiKeyName("dash-main");
        ChatContext chatterWithDashMainKey =
                new ChatContext().withChatId("c-cross").withUserId("chatter").withApiKeyValue("sk-chatter-dash-only");

        // 1. Neither chatter nor creator has OpenAI Live key -> MUST NOT inherit DashScope keys!
        LiveException missing = assertThrows(
                LiveException.class,
                () -> resolver.resolve(chatterWithDashMainKey, crossBackend, dashChatTask, "creator"));
        assertEquals("LIVE_NOT_CONFIGURED", missing.errorCode());
        assertEquals(503, missing.httpStatus());

        // 2. Creator adds dedicated Live key -> resolves to CREATOR_QUOTA (Tier 3)
        crossBackend.setLiveApiKeyName("openai-live");
        try (var cred = resolver.resolve(chatterWithDashMainKey, crossBackend, dashChatTask, "creator")) {
            assertEquals(LiveBillingMode.CREATOR_QUOTA, cred.billingMode());
            assertEquals(LiveCredentialResolver.CredentialTier.CREATOR_DEDICATED_LIVE, cred.tier());
            assertEquals("sk-creator-live", cred.secretToken());
            assertFalse(cred.toString().contains("sk-creator-live"), "toString MUST redact secret");
        }

        // 3. Chatter sets independent Live BYOK key in ChatInfoPane -> overrides creator key (Tier 1, CHATTER_BYOK)
        chatterWithDashMainKey.setLiveApiKeyValue("sk-chatter-byok-live");
        try (var cred = resolver.resolve(chatterWithDashMainKey, crossBackend, dashChatTask, "creator")) {
            assertEquals(LiveBillingMode.CHATTER_BYOK, cred.billingMode());
            assertEquals(LiveCredentialResolver.CredentialTier.CHATTER_DEDICATED_LIVE, cred.tier());
            assertEquals("sk-chatter-byok-live", cred.secretToken());
        }

        // Scenario B: Same-provider (OpenAI text + OpenAI Live)
        PromptTask openaiChatTask =
                new PromptTask().withModelId("[open_ai]gpt-4o|text2chat").withApiKeyValue("sk-creator-openai-main");
        CharacterBackend sameBackend = new CharacterBackend()
                .withBackendId("b-same")
                .withEnableLive((byte) 1)
                .withLiveModelId("[open_ai]gpt-live-1.2|live");

        // 4. Chatter has main OpenAI text-chat BYOK key -> MUST NOT hijack Live! Falls back to creator key.
        ChatContext chatterSameProvider =
                new ChatContext().withChatId("c-same").withUserId("chatter").withApiKeyName("openai-main");
        try (var cred = resolver.resolve(chatterSameProvider, sameBackend, openaiChatTask, "creator")) {
            assertEquals(LiveBillingMode.CREATOR_QUOTA, cred.billingMode());
            assertEquals(LiveCredentialResolver.CredentialTier.CREATOR_INHERITED_CHAT, cred.tier());
            assertEquals("sk-creator-openai-main", cred.secretToken());
        }

        // 5. Creator adds dedicated Live key on same-provider backend -> overrides creator main chat key
        //    and is NOT overridden by chatter's text-chat key
        sameBackend.setLiveApiKeyName("openai-live");
        try (var cred = resolver.resolve(chatterSameProvider, sameBackend, openaiChatTask, "creator")) {
            assertEquals(LiveBillingMode.CREATOR_QUOTA, cred.billingMode());
            assertEquals(LiveCredentialResolver.CredentialTier.CREATOR_DEDICATED_LIVE, cred.tier());
            assertEquals("sk-creator-live", cred.secretToken());
        }

        // 6. Chatter sets dedicated Live BYOK key -> overrides creator Live key (CHATTER_BYOK)
        chatterSameProvider.setLiveApiKeyValue("sk-chatter-live-explicit");
        try (var cred = resolver.resolve(chatterSameProvider, sameBackend, openaiChatTask, "creator")) {
            assertEquals(LiveBillingMode.CHATTER_BYOK, cred.billingMode());
            assertEquals(LiveCredentialResolver.CredentialTier.CHATTER_DEDICATED_LIVE, cred.tier());
            assertEquals("sk-chatter-live-explicit", cred.secretToken());
        }
    }

    @Test
    void l06TokenEstimatorEnforces500TokenCapForLatinAndCjk() {
        assertTrue(LiveCoordinator.estimateTokens("Short reminder text") < 20);
        String over500Cjk = "中".repeat(501);
        assertTrue(LiveCoordinator.estimateTokens(over500Cjk) > LiveProviderAdapter.MAX_APPEND_TOKENS);
        String over500Latin = "word ".repeat(500);
        assertTrue(LiveCoordinator.estimateTokens(over500Latin) > LiveProviderAdapter.MAX_APPEND_TOKENS);
    }

    @Test
    void dashScopeLiveCapabilitiesEndpointValidationAndSessionConfig() {
        LiveProperties props = new LiveProperties();
        LiveCapabilityCatalog catalog = new LiveCapabilityCatalog(props);
        LiveEndpointValidator validator = new LiveEndpointValidator(props);

        var dashCaps = catalog.listCapabilities("dash_scope");
        assertEquals(2, dashCaps.size());
        assertEquals("[dash_scope]qwen3.8-omni-flash-realtime|live", dashCaps.get(0).modelId());
        assertEquals("[dash_scope]qwen-audio-4-live|live", dashCaps.get(1).modelId());
        assertTrue(catalog.findByModelId("[dash_scope]qwen-audio-3.1-realtime-flash|live").isEmpty());
        assertTrue(catalog.findByModelId("[dash_scope]qwen-audio-3.1-realtime-plus|live").isEmpty());

        var omni = catalog.findByModelId("[dash_scope]qwen3.8-omni-flash-realtime|live")
                .orElseThrow();
        assertTrue(omni.supportsAudioInput());
        assertTrue(omni.supportsVideoInput());
        assertTrue(omni.supportsScreenShare());
        assertEquals("Tina", omni.defaultVoice());

        var audio4Live = catalog.findByModelId("[dash_scope]qwen-audio-4-live|live")
                .orElseThrow();
        assertTrue(audio4Live.supportsAudioInput());
        assertFalse(audio4Live.supportsVideoInput());
        assertFalse(audio4Live.supportsScreenShare());
        assertFalse(audio4Live.supportsClientDelegation());
        assertEquals("zhixia", audio4Live.defaultVoice());
        assertEquals(12, audio4Live.voices().size());
        assertTrue(audio4Live.voices().stream().anyMatch(v -> "wulong".equals(v.id())));
        assertTrue(audio4Live.voices().stream().anyMatch(v -> "nanchuan".equals(v.id())));
        assertTrue(audio4Live.voices().stream().anyMatch(v -> "xiaoman".equals(v.id())));
        assertTrue(audio4Live.voices().stream().anyMatch(v -> "yunshu".equals(v.id())));

        // Regional Bailian workspace endpoints & full WebRTC URLs pass SSRF allowlist
        assertDoesNotThrow(() -> validator.validateProvider("dash_scope"));
        assertDoesNotThrow(() -> validator.validateBaseUrlOrNull("https://llm-abc123.cn-beijing.maas.aliyuncs.com"));
        assertDoesNotThrow(() -> validator.validateBaseUrlOrNull(
                "https://llm-abc123.ap-southeast-1.maas.aliyuncs.com/api/v1/webrtc/realtime"));
        assertDoesNotThrow(() -> validator.validateBaseUrlOrNull("https://dashscope.aliyuncs.com"));
        assertDoesNotThrow(() -> validator.validateBaseUrlOrNull("https://dashscope-intl.aliyuncs.com"));
        assertThrows(
                LiveException.class,
                () -> validator.validateBaseUrlOrNull("http://llm-abc123.cn-beijing.maas.aliyuncs.com"));
        assertThrows(LiveException.class, () -> validator.validateBaseUrlOrNull("https://evil.example.com/api"));

        // Model protocol detection
        assertTrue(MultiProviderLiveAdapter.isDashScopeAudioLiveModel("qwen-audio-4-live"));
        assertFalse(MultiProviderLiveAdapter.isDashScopeAudioLiveModel("qwen3.8-omni-flash-realtime"));

        // Endpoint URL resolution for Omni Realtime HTTP WebRTC
        assertEquals(
                "https://llm-xyz.cn-beijing.maas.aliyuncs.com/api/v1/webrtc/realtime?model=qwen3.8-omni-flash-realtime",
                MultiProviderLiveAdapter.resolveDashScopeWebRtcUrl(
                        "https://llm-xyz.cn-beijing.maas.aliyuncs.com", "qwen3.8-omni-flash-realtime"));
        assertEquals(
                "https://llm-xyz.us-east-1.maas.aliyuncs.com/api/v1/webrtc/realtime?model=custom",
                MultiProviderLiveAdapter.resolveDashScopeWebRtcUrl(
                        "https://llm-xyz.us-east-1.maas.aliyuncs.com/api/v1/webrtc/realtime?model=custom",
                        "qwen3.8-omni-flash-realtime"));

        // Endpoint URL resolution for Qwen-Audio-4-Live Control WebSocket
        assertEquals(
                "wss://llm-xyz.cn-beijing.maas.aliyuncs.com/api-ws/v1/live?model=qwen-audio-4-live",
                MultiProviderLiveAdapter.resolveDashScopeLiveWebSocketUrl(
                        "https://llm-xyz.cn-beijing.maas.aliyuncs.com", "qwen-audio-4-live"));
        assertEquals(
                "wss://llm-xyz.ap-southeast-1.maas.aliyuncs.com/api-ws/v1/live?model=qwen-audio-4-live",
                MultiProviderLiveAdapter.resolveDashScopeLiveWebSocketUrl(
                        "https://llm-xyz.ap-southeast-1.maas.aliyuncs.com/api/v1", "qwen-audio-4-live"));
        assertEquals(
                "wss://llm-xyz.ap-southeast-1.maas.aliyuncs.com/api-ws/v1/live?model=qwen-audio-4-live",
                MultiProviderLiveAdapter.resolveDashScopeLiveWebSocketUrl(
                        "https://llm-xyz.ap-southeast-1.maas.aliyuncs.com/api/v1/webrtc/realtime?model=old",
                        "qwen-audio-4-live"));
        assertEquals(
                "wss://llm-xyz.cn-beijing.maas.aliyuncs.com/api-ws/v1/live?model=qwen-audio-4-live",
                MultiProviderLiveAdapter.resolveDashScopeLiveWebSocketUrl(
                        "https://llm-xyz.cn-beijing.maas.aliyuncs.com/api-ws/v1/live", "qwen-audio-4-live"));

        // Session config for Omni vs Qwen-Audio-4-Live
        var omniCmd = new LiveProviderAdapter.SessionCreateCommand(
                "live-1",
                "dash_scope",
                "qwen3.8-omni-flash-realtime",
                "https://llm-xyz.cn-beijing.maas.aliyuncs.com",
                "sk-test",
                "Serena",
                "high",
                "You are Lily.",
                "v=0\r\n",
                true,
                true,
                false,
                false,
                false);
        var omniSession = MultiProviderLiveAdapter.buildDashScopeSessionConfig(omniCmd);
        assertEquals(List.of("text", "audio"), omniSession.get("modalities"));
        assertEquals("Serena", omniSession.get("voice"));
        assertEquals("You are Lily.", omniSession.get("instructions"));
        assertEquals(Map.of("type", "server_vad", "silence_duration_ms", 450), omniSession.get("turn_detection"));
        assertFalse(omniSession.containsKey("enable_speech_emotion"));

        var audio4Cmd = new LiveProviderAdapter.SessionCreateCommand(
                "live-2",
                "dash_scope",
                "qwen-audio-4-live",
                "https://llm-xyz.cn-beijing.maas.aliyuncs.com",
                "sk-test",
                null,
                "medium",
                "You are Lily.",
                "v=0\n",
                true,
                false,
                false,
                false,
                false);
        var audio4Session = MultiProviderLiveAdapter.buildDashScopeAudioLiveSessionConfig(audio4Cmd);
        assertEquals("beta", audio4Session.get("model"));
        assertEquals(List.of("text", "audio"), audio4Session.get("modalities"));
        assertEquals("zhixia", audio4Session.get("voice"));
        assertEquals("You are Lily.", audio4Session.get("instructions"));
        assertEquals(Map.of("type", "none"), audio4Session.get("delegation"));
        assertEquals(Map.of("type", "rtc", "sdp", "v=0\r\n"), audio4Session.get("transport"));
        assertFalse(audio4Session.containsKey("turn_detection"));
    }

    private static AiApiKeyService fakeApiKeyService(Map<String, String> namedKeys) {
        return (AiApiKeyService) Proxy.newProxyInstance(
                AiApiKeyService.class.getClassLoader(),
                new Class<?>[] {AiApiKeyService.class},
                (proxy, method, args) -> {
                    if ("use".equals(method.getName())) {
                        if (args.length == 2) {
                            String val = namedKeys.get(args[0] + ":" + args[1]);
                            return val == null ? null : new CloseableAiApiKey(val);
                        }
                        if (args.length == 1 && args[0] instanceof String s) {
                            return new CloseableAiApiKey(s);
                        }
                    }
                    return null;
                });
    }

    @SuppressWarnings("unchecked")
    private static ChatLiveCoordinationMapper fakeSegmentMapper(List<ChatLiveSegment> sink, AtomicInteger batchCalls) {
        return (ChatLiveCoordinationMapper) Proxy.newProxyInstance(
                ChatLiveCoordinationMapper.class.getClassLoader(),
                new Class<?>[] {ChatLiveCoordinationMapper.class},
                (proxy, method, args) -> {
                    if ("batchUpsertSegments".equals(method.getName())) {
                        batchCalls.incrementAndGet();
                        List<ChatLiveSegment> batch = (List<ChatLiveSegment>) args[0];
                        sink.addAll(batch);
                        return batch.size();
                    }
                    return 0;
                });
    }

    @SuppressWarnings("unchecked")
    private static ChatLiveCoordinationMapper fakeSegmentMapperWithMap(
            Map<Long, ChatLiveSegment> bySeq, AtomicInteger batchCalls) {
        return (ChatLiveCoordinationMapper) Proxy.newProxyInstance(
                ChatLiveCoordinationMapper.class.getClassLoader(),
                new Class<?>[] {ChatLiveCoordinationMapper.class},
                (proxy, method, args) -> {
                    if ("batchUpsertSegments".equals(method.getName())) {
                        batchCalls.incrementAndGet();
                        List<ChatLiveSegment> batch = (List<ChatLiveSegment>) args[0];
                        for (ChatLiveSegment seg : batch) {
                            bySeq.put(seg.getSegmentSeq(), seg);
                        }
                        return batch.size();
                    }
                    return 0;
                });
    }
}
