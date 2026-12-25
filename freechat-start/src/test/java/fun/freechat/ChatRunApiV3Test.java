package fun.freechat;

import static org.junit.jupiter.api.Assertions.*;

import fun.freechat.api.v3.ChatRunApi;
import fun.freechat.config.JacksonConfig;
import fun.freechat.service.chat.harness.QuotaExhaustedException;
import fun.freechat.service.chat.harness.RunConflictException;
import fun.freechat.service.chat.harness.RunEventEnvelope;
import fun.freechat.service.chat.harness.RunForbiddenException;
import fun.freechat.service.chat.harness.RunGoneException;
import fun.freechat.service.chat.harness.RunNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Slice C4 unit tests for v3 ChatRunApi cursor parsing and HTTP error status mapping. */
class ChatRunApiV3Test {

    @Test
    void parseAfterSeqSupportsDecimalStringsLastEventIdAndIgnoresEphemeralDeltaIds() throws Exception {
        var method = ChatRunApi.class.getDeclaredMethod("parseAfterSeq", String.class, String.class, String.class);
        method.setAccessible(true);
        String runId = "11111111-2222-3333-4444-555555555555";

        assertEquals(0L, method.invoke(null, null, null, runId));
        assertEquals(42L, method.invoke(null, "42", null, runId));
        assertEquals(9007199254740996L, method.invoke(null, "9007199254740996", null, runId));
        assertEquals(15L, method.invoke(null, null, runId + ":15", runId));
        // Ephemeral delta IDs ("d:99") must NOT advance durable sequence cursor.
        assertEquals(0L, method.invoke(null, null, runId + ":d:99", runId));
        // Explicit afterSeq query param takes precedence over Last-Event-ID.
        assertEquals(7L, method.invoke(null, "7", runId + ":15", runId));
    }

    @Test
    void exceptionHandlersMapHarnessExceptionsToExactHttpStatusCodes() {
        ChatRunApi api = new ChatRunApi();
        assertEquals(
                HttpStatus.CONFLICT,
                api.handleConflict(new RunConflictException("CLIENT_REQUEST_ID_CONFLICT", "dup"))
                        .getStatusCode());
        assertEquals(
                HttpStatus.TOO_MANY_REQUESTS,
                api.handleQuota(new QuotaExhaustedException("QUOTA_EXHAUSTED", "limit"))
                        .getStatusCode());
        assertEquals(
                HttpStatus.FORBIDDEN,
                api.handleForbidden(new RunForbiddenException("RUN_ACCESS_DENIED", "denied"))
                        .getStatusCode());
        assertEquals(
                HttpStatus.NOT_FOUND,
                api.handleNotFound(new RunNotFoundException("RUN_NOT_FOUND", "missing"))
                        .getStatusCode());
        assertEquals(
                HttpStatus.GONE,
                api.handleGone(new RunGoneException("RUN_SCOPE_STALE", "cleared"))
                        .getStatusCode());
        assertEquals(
                HttpStatus.BAD_REQUEST,
                api.handleBadRequest(new IllegalArgumentException("bad")).getStatusCode());
    }

    @Test
    void runEventEnvelopeSerializesPayloadNativelyWithJackson3() {
        var envelope = RunEventEnvelope.ephemeralDelta("live-1", "chat-1", "LIVE", 1L, "live.transcript", 1L, "hello");
        JsonMapper mapper = JacksonConfig.customize(JsonMapper.builder()).build();
        String json = mapper.writeValueAsString(envelope);
        JsonNode root = mapper.readTree(json);
        assertEquals("live.transcript", root.path("event").asText());
        assertEquals("hello", root.path("payload").path("delta").asText());
        assertFalse(root.path("payload").has("nodeType"));
        assertFalse(root.path("payload").has("empty"));
    }
}
