package fun.freechat.service.chat.harness;

import java.time.Instant;

/** Sanitized internal diagnostic entry captured at the innermost failure boundary before outer wrapping. */
public record DiagnosticRecord(
        String diagnosticId,
        Instant recordedAt,
        String errorCode,
        String chatId,
        String runId,
        String toolName,
        String providerRequestId,
        String exceptionClass,
        String sanitizedMessage,
        String stackSummary,
        String artifactRef) {}
