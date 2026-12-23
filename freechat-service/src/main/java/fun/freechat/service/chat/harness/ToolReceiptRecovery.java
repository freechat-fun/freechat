package fun.freechat.service.chat.harness;

import java.util.Objects;

/**
 * External side-effect crash recovery matrix (HD4 / T05): decides how to handle a {@code DISPATCHED}
 * tool call whose process crashed before persisting a business receipt. Never blindly replays
 * non-idempotent write actions.
 */
public final class ToolReceiptRecovery {

    public enum Action {
        RETRY_READ_ONLY,
        RETRY_WITH_SAME_IDEMPOTENCY_KEY,
        QUERY_RECEIPT_READ_ONLY,
        MARK_UNKNOWN
    }

    private ToolReceiptRecovery() {}

    public static Action decide(ToolExecutionPolicy policy, String idempotencyKey) {
        Objects.requireNonNull(policy, "policy is required");
        if (policy.effect() == ToolExecutionPolicy.Effect.READ_ONLY) {
            return Action.RETRY_READ_ONLY;
        }
        if (policy.retry() == ToolExecutionPolicy.RetryPolicy.SAFE_IDEMPOTENT
                && policy.idempotencyKeySupported()
                && idempotencyKey != null
                && !idempotencyKey.isBlank()) {
            return Action.RETRY_WITH_SAME_IDEMPOTENCY_KEY;
        }
        if (policy.retry() == ToolExecutionPolicy.RetryPolicy.QUERY_RECEIPT && policy.receiptQueryable()) {
            return Action.QUERY_RECEIPT_READ_ONLY;
        }
        return Action.MARK_UNKNOWN;
    }
}
