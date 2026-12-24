package fun.freechat.service.chat.live;

import java.util.Objects;

/** Typed Live runtime/configuration exception carrying HTTP status and canonical Harness error code (§12). */
public class LiveException extends RuntimeException {
    private final int httpStatus;
    private final String errorCode;

    public LiveException(int httpStatus, String errorCode, String message) {
        super(message);
        this.httpStatus = httpStatus;
        this.errorCode = Objects.requireNonNull(errorCode, "errorCode is required");
    }

    public LiveException(int httpStatus, String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.httpStatus = httpStatus;
        this.errorCode = Objects.requireNonNull(errorCode, "errorCode is required");
    }

    public int httpStatus() {
        return httpStatus;
    }

    public String errorCode() {
        return errorCode;
    }

    public static LiveException notConfigured(String message) {
        return new LiveException(503, "LIVE_NOT_CONFIGURED", message);
    }

    public static LiveException endpointForbidden(String message) {
        return new LiveException(403, "LIVE_ENDPOINT_FORBIDDEN", message);
    }

    public static LiveException quotaExhausted(String message) {
        return new LiveException(429, "LIVE_QUOTA_EXHAUSTED", message);
    }

    public static LiveException concurrencyExceeded(String message) {
        return new LiveException(429, "LIVE_CONCURRENCY_EXCEEDED", message);
    }

    public static LiveException videoRequiresByok(String message) {
        return new LiveException(403, "LIVE_VIDEO_REQUIRES_BYOK", message);
    }

    public static LiveException protocolUnsupported(String message) {
        return new LiveException(503, "LIVE_PROTOCOL_UNSUPPORTED", message);
    }

    public static LiveException conflict(String errorCode, String message) {
        return new LiveException(409, errorCode, message);
    }

    public static LiveException badRequest(String errorCode, String message) {
        return new LiveException(400, errorCode, message);
    }
}
