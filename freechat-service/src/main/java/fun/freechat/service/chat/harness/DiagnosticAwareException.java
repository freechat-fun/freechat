package fun.freechat.service.chat.harness;

import java.util.Objects;

/**
 * Controlled public-safe exception carrying only a sanitized message, {@code errorCode}, and
 * {@code diagnosticId} pointing to an internal {@link DiagnosticRecord}. Never exposes raw cause
 * text, credentials, or stack traces in its message.
 */
public class DiagnosticAwareException extends IllegalStateException {
    private final String errorCode;
    private final String diagnosticId;

    public DiagnosticAwareException(String errorCode, String diagnosticId, String safeMessage) {
        super(Objects.requireNonNull(safeMessage, "safeMessage is required"));
        this.errorCode = Objects.requireNonNull(errorCode, "errorCode is required");
        this.diagnosticId = Objects.requireNonNull(diagnosticId, "diagnosticId is required");
    }

    public String errorCode() {
        return errorCode;
    }

    public String diagnosticId() {
        return diagnosticId;
    }
}
