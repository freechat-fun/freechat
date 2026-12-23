package fun.freechat.service.chat.harness;

import fun.freechat.model.ChatRunQuota;
import fun.freechat.service.enums.QuotaType;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Unified O(1) budget & retry coordinator over {@link RunQuotaRepository}.
 * Keeps budget dimensions strictly separate (tool rounds, dispatches, tool calls, input tokens,
 * provider reported tokens, reservations, and absolute deadline) and enforces retry bounds.
 */
@Service
public class BudgetLedger {

    public enum BudgetMode {
        EXACT,
        DISPATCH_ONLY
    }

    public record PreflightRequest(
            long estimatedInputTokens,
            long maxInputTokens,
            int currentDispatches,
            int maxDispatches,
            Instant now,
            Instant deadline,
            boolean sdkImplicitRetriesEnabled) {}

    public record PreflightDecision(boolean allowed, BudgetMode mode, String errorCode, String reason) {
        public static PreflightDecision allow(BudgetMode mode) {
            return new PreflightDecision(true, mode, null, null);
        }

        public static PreflightDecision reject(BudgetMode mode, String errorCode, String reason) {
            return new PreflightDecision(false, mode, errorCode, reason);
        }
    }

    private final RunQuotaRepository quotas;

    @Autowired
    public BudgetLedger(RunQuotaRepository quotas) {
        this.quotas = Objects.requireNonNull(quotas);
    }

    public ChatRunQuota ensureSeeded(
            String quotaSubject, Supplier<RunQuotaRepository.TextUsageBaseline> baselineSupplier) {
        return quotas.ensureSeeded(quotaSubject, baselineSupplier);
    }

    /**
     * Checks pre-dispatch request budget limits BEFORE calling the provider (B03).
     * Never dispatches when estimated input tokens exceed limit, dispatch budget is exhausted, or deadline elapsed.
     */
    public PreflightDecision checkBeforeDispatch(PreflightRequest request) {
        Objects.requireNonNull(request, "request is required");
        BudgetMode mode = request.sdkImplicitRetriesEnabled() ? BudgetMode.DISPATCH_ONLY : BudgetMode.EXACT;
        if (request.deadline() != null
                && request.now() != null
                && !request.now().isBefore(request.deadline())) {
            return PreflightDecision.reject(mode, "DEADLINE_EXCEEDED", "Run deadline exceeded before dispatch");
        }
        if (request.maxDispatches() > 0 && request.currentDispatches() >= request.maxDispatches()) {
            return PreflightDecision.reject(mode, "DISPATCH_BUDGET_EXCEEDED", "Max model dispatch count reached");
        }
        if (request.maxInputTokens() > 0 && request.estimatedInputTokens() > request.maxInputTokens()) {
            return PreflightDecision.reject(
                    mode, "INPUT_TOKEN_LIMIT_EXCEEDED", "Estimated request input tokens exceed budget");
        }
        return PreflightDecision.allow(mode);
    }

    /**
     * Computes next retry timestamp honoring {@code Retry-After} and exponential backoff while guaranteeing
     * retries never cross {@code deadline} (B03). Returns empty when no retry is permitted.
     */
    public Optional<Instant> computeNextRetryAt(
            int attemptNo,
            int maxAttempts,
            Duration initialDelay,
            Duration maxDelay,
            Duration retryAfterHeaderOrNull,
            Instant now,
            Instant deadline) {
        Objects.requireNonNull(now, "now is required");
        Objects.requireNonNull(deadline, "deadline is required");
        if (attemptNo >= maxAttempts) {
            return Optional.empty();
        }
        Duration base = initialDelay == null ? Duration.ofSeconds(1) : initialDelay;
        Duration cap = maxDelay == null ? Duration.ofSeconds(30) : maxDelay;
        long shift = Math.min(Math.max(0, attemptNo - 1), 10);
        Duration backoff = base.multipliedBy(1L << shift);
        if (backoff.compareTo(cap) > 0) {
            backoff = cap;
        }
        Duration effectiveDelay = (retryAfterHeaderOrNull != null && retryAfterHeaderOrNull.compareTo(backoff) > 0)
                ? retryAfterHeaderOrNull
                : backoff;
        Instant candidate = now.plus(effectiveDelay);
        if (!candidate.isBefore(deadline)) {
            return Optional.empty();
        }
        return Optional.of(candidate);
    }

    public ChatRunQuota reserveText(
            String quotaSubject, QuotaType quotaType, long quotaLimit, long reserveTokens, long reserveMessages) {
        return quotas.reserveText(new RunQuotaRepository.TextReservation(
                quotaSubject, quotaType, quotaLimit, reserveTokens, reserveMessages));
    }

    public boolean settleAttempt(RunQuotaRepository.AttemptSettlement settlement) {
        return quotas.settleAttempt(settlement);
    }

    /**
     * Marks an in-flight/crashed attempt as {@code UNKNOWN} without releasing its quota reservation (B04).
     */
    public boolean markAttemptUnknown(String attemptId, String errorCode, String diagnosticRef) {
        return quotas.settleAttempt(new RunQuotaRepository.AttemptSettlement(
                attemptId,
                RunAttemptState.UNKNOWN,
                null,
                null,
                0L,
                0L,
                0L,
                0L,
                RunUsageStatus.UNKNOWN,
                errorCode == null ? "DISPATCH_OUTCOME_UNKNOWN" : errorCode,
                diagnosticRef));
    }
}
