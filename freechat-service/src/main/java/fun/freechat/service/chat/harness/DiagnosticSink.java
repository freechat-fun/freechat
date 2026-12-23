package fun.freechat.service.chat.harness;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Innermost diagnostic sink capturing sanitized exception class, bounded stack summary, and optional
 * artifact spill BEFORE outer layers ({@code ChatSession.forInvocation}, {@code ChatServiceImpl}) wrap
 * exceptions into public-safe messages.
 */
@Service
@Slf4j
public class DiagnosticSink {
    private static final int DEFAULT_CACHE_CAPACITY = 2048;
    private static final int MAX_MESSAGE_CHARS = 512;
    private static final int MAX_STACK_FRAMES = 12;

    // Redact common bearer tokens, API keys, and key=value secrets before recording diagnostics.
    private static final Pattern SECRET_PATTERN = Pattern.compile(
            "(?i)(bearer\\s+[A-Za-z0-9._\\-+/=]+|sk-[A-Za-z0-9_\\-]{8,}|api[_\\-]?key\\s*[:=]\\s*[^\\s,;\"']+|authorization\\s*[:=]\\s*[^\\s,;\"']+)");

    private final Map<String, DiagnosticRecord> records;
    private final RunArtifactStore artifactStore;

    @Autowired
    public DiagnosticSink(@Autowired(required = false) RunArtifactStore artifactStore) {
        this(artifactStore, DEFAULT_CACHE_CAPACITY);
    }

    public DiagnosticSink(RunArtifactStore artifactStore, int capacity) {
        this.artifactStore = artifactStore;
        int max = Math.max(16, capacity);
        this.records = Collections.synchronizedMap(new LinkedHashMap<>(Math.min(max, 256), 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, DiagnosticRecord> eldest) {
                return size() > max;
            }
        });
    }

    public DiagnosticRecord record(
            String errorCode,
            String chatId,
            String runId,
            String toolName,
            String providerRequestId,
            Throwable failure) {
        String diagnosticId = UUID.randomUUID().toString();
        Throwable root = failure == null ? new IllegalStateException("Unknown error") : failure;
        String safeCode = (errorCode == null || errorCode.isBlank()) ? "INTERNAL_ERROR" : errorCode;
        String sanitizedMsg = sanitize(root.getMessage());
        String stackSummary = summarizeStack(root);

        String artifactRef = null;
        if (artifactStore != null && chatId != null && !chatId.isBlank() && isUuid(runId)) {
            try {
                String payload = "diagnosticId="
                        + diagnosticId
                        + "\nerrorCode="
                        + safeCode
                        + "\nexceptionClass="
                        + root.getClass().getName()
                        + "\ntoolName="
                        + (toolName == null ? "" : toolName)
                        + "\nproviderRequestId="
                        + (providerRequestId == null ? "" : providerRequestId)
                        + "\nmessage="
                        + sanitizedMsg
                        + "\nstack=\n"
                        + stackSummary;
                artifactRef = artifactStore.writeUtf8(chatId, runId, payload);
            } catch (Exception ex) {
                log.debug("Skipping diagnostic artifact spill for diagnosticId={}", diagnosticId, ex);
            }
        }

        DiagnosticRecord entry = new DiagnosticRecord(
                diagnosticId,
                Instant.now(),
                safeCode,
                chatId,
                runId,
                toolName,
                providerRequestId,
                root.getClass().getName(),
                sanitizedMsg,
                stackSummary,
                artifactRef);
        records.put(diagnosticId, entry);
        log.warn(
                "Harness diagnostic recorded: diagnosticId={}, errorCode={}, tool={}, exception={}",
                diagnosticId,
                safeCode,
                toolName,
                entry.exceptionClass());
        return entry;
    }

    public Optional<DiagnosticRecord> find(String diagnosticId) {
        if (diagnosticId == null || diagnosticId.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(records.get(diagnosticId));
    }

    public static String sanitize(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        String redacted = SECRET_PATTERN.matcher(raw).replaceAll("[REDACTED]");
        if (redacted.length() > MAX_MESSAGE_CHARS) {
            return redacted.substring(0, MAX_MESSAGE_CHARS) + "...";
        }
        return redacted;
    }

    private static String summarizeStack(Throwable failure) {
        StringBuilder sb = new StringBuilder();
        StackTraceElement[] frames = failure.getStackTrace();
        int limit = Math.min(frames.length, MAX_STACK_FRAMES);
        for (int i = 0; i < limit; i++) {
            if (i > 0) {
                sb.append('\n');
            }
            sb.append("  at ").append(frames[i]);
        }
        return sb.toString();
    }

    private static boolean isUuid(String value) {
        return value != null && value.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
    }
}
