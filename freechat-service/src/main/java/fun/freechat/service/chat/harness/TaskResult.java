package fun.freechat.service.chat.harness;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

/**
 * Validated TaskResult (schema=1) contract (§9):
 * {@code summary <= 8 KiB}, {@code evidence <= 32}, {@code artifacts <= 32}.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TaskResult(
        int schema,
        String runId,
        long targetVersion,
        Status status,
        String summary,
        List<Evidence> evidence,
        List<ActionReceipt> actions,
        List<String> missing,
        List<ArtifactRef> artifacts) {

    public static final int SCHEMA_VERSION = 1;
    public static final int MAX_SUMMARY_BYTES = 8 * 1024;
    public static final int MAX_LIST_ITEMS = 32;
    private static final ObjectMapper MAPPER = new ObjectMapper();

    public enum Status {
        COMPLETE,
        PARTIAL,
        NEEDS_INPUT
    }

    public record Evidence(String sourceRef, String claim) {}

    public record ActionReceipt(String toolCallId, String receiptRef) {}

    public record ArtifactRef(String ref, String sha256, long bytes) {}

    public TaskResult {
        if (schema != SCHEMA_VERSION) {
            throw new IllegalArgumentException("Unsupported TaskResult schema: " + schema);
        }
        Objects.requireNonNull(runId, "runId is required");
        Objects.requireNonNull(status, "status is required");
        Objects.requireNonNull(summary, "summary is required");
        if (summary.getBytes(StandardCharsets.UTF_8).length > MAX_SUMMARY_BYTES) {
            throw new IllegalArgumentException("TaskResult summary exceeds 8 KiB limit");
        }
        evidence = evidence == null ? List.of() : List.copyOf(evidence);
        actions = actions == null ? List.of() : List.copyOf(actions);
        missing = missing == null ? List.of() : List.copyOf(missing);
        artifacts = artifacts == null ? List.of() : List.copyOf(artifacts);
        if (evidence.size() > MAX_LIST_ITEMS || artifacts.size() > MAX_LIST_ITEMS) {
            throw new IllegalArgumentException("TaskResult evidence/artifacts exceed max 32 items");
        }
    }

    public String toJson() {
        try {
            return MAPPER.writeValueAsString(this);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize TaskResult", ex);
        }
    }
}
