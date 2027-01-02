package fun.freechat.service.chat.harness;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import fun.freechat.model.ChatRunEventRecord;
import fun.freechat.model.ChatRunRecord;
import java.time.ZoneOffset;
import java.util.Objects;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * Canonical v2 run event envelope (§12):
 * {@code {v:2, event, run_id, chat_id, seq:"123", durable, timestamp_ms, driver, target_version, state, visibility, payload}}.
 * {@code seq} is serialized as a decimal string (or {@code "d:<n>"} for ephemeral deltas) to avoid JS 53-bit integer precision loss.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public record RunEventEnvelope(
        @JsonProperty("v") int v,
        @JsonProperty("event") String event,
        @JsonProperty("run_id") String runId,
        @JsonProperty("chat_id") String chatId,
        @JsonProperty("seq") String seq,
        @JsonProperty("durable") boolean durable,
        @JsonProperty("timestamp_ms") long timestampMs,
        @JsonProperty("driver") String driver,
        @JsonProperty("target_version") long targetVersion,
        @JsonProperty("state") String state,
        @JsonProperty("visibility") String visibility,
        @JsonProperty("payload") JsonNode payload) {

    public static final int VERSION = 2;
    private static final ObjectMapper MAPPER = JsonMapper.builder().build();

    @JsonIgnore
    public String sseId() {
        return runId + ":" + seq;
    }

    @JsonIgnore
    public boolean isTerminal() {
        return "run.terminal".equals(event);
    }

    public String toJson() {
        try {
            return MAPPER.writeValueAsString(this);
        } catch (JacksonException ex) {
            throw new IllegalStateException("Failed to serialize run event envelope", ex);
        }
    }

    public static RunEventEnvelope fromJson(String json) {
        try {
            return MAPPER.readValue(json, RunEventEnvelope.class);
        } catch (JacksonException ex) {
            throw new IllegalArgumentException("Invalid run event envelope JSON", ex);
        }
    }

    public static RunEventEnvelope fromDurableRecord(ChatRunRecord run, ChatRunEventRecord record) {
        Objects.requireNonNull(run, "run is required");
        Objects.requireNonNull(record, "record is required");
        long tsMs = record.getTimestamp() == null
                ? System.currentTimeMillis()
                : record.getTimestamp().toInstant(ZoneOffset.UTC).toEpochMilli();
        return new RunEventEnvelope(
                VERSION,
                record.getEventType(),
                record.getRunId(),
                run.getChatId(),
                String.valueOf(record.getSeq()),
                true,
                tsMs,
                run.getDriver(),
                run.getTargetVersion() == null ? 1L : run.getTargetVersion(),
                run.getState(),
                record.getVisibility(),
                parsePayload(record.getPayload()));
    }

    public static RunEventEnvelope ephemeralDelta(
            String runId,
            String chatId,
            String driver,
            long targetVersion,
            String eventType,
            long deltaSeq,
            String deltaText) {
        Objects.requireNonNull(runId, "runId is required");
        Objects.requireNonNull(chatId, "chatId is required");
        Objects.requireNonNull(eventType, "eventType is required");
        var node = MAPPER.createObjectNode();
        node.put("delta", deltaText == null ? "" : deltaText);
        return new RunEventEnvelope(
                VERSION,
                eventType,
                runId,
                chatId,
                "d:" + deltaSeq,
                false,
                System.currentTimeMillis(),
                driver,
                targetVersion,
                RunState.RUNNING.name(),
                RunEventVisibility.PUBLIC.text(),
                node);
    }

    public static RunEventEnvelope ephemeralReplacement(
            String runId, String chatId, String driver, long targetVersion, long deltaSeq, String content) {
        Objects.requireNonNull(runId, "runId is required");
        Objects.requireNonNull(chatId, "chatId is required");
        var node = MAPPER.createObjectNode();
        node.put("content", content == null ? "" : content);
        return new RunEventEnvelope(
                VERSION,
                "message.replaced",
                runId,
                chatId,
                "d:" + deltaSeq,
                false,
                System.currentTimeMillis(),
                driver,
                targetVersion,
                RunState.RUNNING.name(),
                RunEventVisibility.PUBLIC.text(),
                node);
    }

    private static JsonNode parsePayload(String payloadJson) {
        if (payloadJson == null || payloadJson.isBlank()) {
            return MAPPER.createObjectNode();
        }
        try {
            return MAPPER.readTree(payloadJson);
        } catch (JacksonException ex) {
            var fallback = MAPPER.createObjectNode();
            fallback.put("raw", payloadJson);
            return fallback;
        }
    }
}
