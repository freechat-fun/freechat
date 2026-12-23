package fun.freechat.service.chat.harness;

import java.time.Duration;
import java.util.Objects;

/**
 * Platform-owned tool execution policy metadata (§10). Never trusts model or remote MCP self-claims
 * for readOnly/safety classification.
 */
public record ToolExecutionPolicy(
        Effect effect,
        Confirmation confirmation,
        RetryPolicy retry,
        CancelPolicy cancel,
        Duration maxDuration,
        boolean idempotencyKeySupported,
        boolean receiptQueryable) {

    public enum Effect {
        READ_ONLY,
        LOCAL_WRITE,
        EXTERNAL_WRITE,
        UNKNOWN
    }

    public enum Confirmation {
        NONE,
        EXPLICIT
    }

    public enum RetryPolicy {
        NEVER,
        SAFE_IDEMPOTENT,
        QUERY_RECEIPT
    }

    public enum CancelPolicy {
        COOPERATIVE,
        TRANSPORT,
        UNSUPPORTED
    }

    public ToolExecutionPolicy {
        Objects.requireNonNull(effect, "effect is required");
        Objects.requireNonNull(confirmation, "confirmation is required");
        Objects.requireNonNull(retry, "retry is required");
        Objects.requireNonNull(cancel, "cancel is required");
        maxDuration = maxDuration == null ? Duration.ofSeconds(30) : maxDuration;
    }

    public boolean requiresExplicitApproval() {
        return confirmation == Confirmation.EXPLICIT || effect == Effect.EXTERNAL_WRITE || effect == Effect.UNKNOWN;
    }

    public static ToolExecutionPolicy readOnly() {
        return new ToolExecutionPolicy(
                Effect.READ_ONLY,
                Confirmation.NONE,
                RetryPolicy.SAFE_IDEMPOTENT,
                CancelPolicy.COOPERATIVE,
                Duration.ofSeconds(30),
                false,
                false);
    }

    public static ToolExecutionPolicy externalWrite(boolean idempotencyKeySupported, boolean receiptQueryable) {
        RetryPolicy retryPolicy = idempotencyKeySupported
                ? RetryPolicy.SAFE_IDEMPOTENT
                : (receiptQueryable ? RetryPolicy.QUERY_RECEIPT : RetryPolicy.NEVER);
        return new ToolExecutionPolicy(
                Effect.EXTERNAL_WRITE,
                Confirmation.EXPLICIT,
                retryPolicy,
                CancelPolicy.UNSUPPORTED,
                Duration.ofSeconds(60),
                idempotencyKeySupported,
                receiptQueryable);
    }

    public static ToolExecutionPolicy unknownDefault() {
        return new ToolExecutionPolicy(
                Effect.UNKNOWN,
                Confirmation.EXPLICIT,
                RetryPolicy.NEVER,
                CancelPolicy.UNSUPPORTED,
                Duration.ofSeconds(30),
                false,
                false);
    }
}
