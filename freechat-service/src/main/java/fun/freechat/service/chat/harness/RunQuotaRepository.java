package fun.freechat.service.chat.harness;

import fun.freechat.mapper.ChatRunCoordinationMapper;
import fun.freechat.model.ChatRunAttempt;
import fun.freechat.model.ChatRunQuota;
import fun.freechat.service.enums.QuotaType;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * O(1) materialized quota ledger backed by {@code chat_run_quota}.
 * Never runs full-history {@code conversationUsage} scans inside hot-path lock transactions:
 * historical usage is lazily materialized at most once outside the write lock when {@code seeded = 0}.
 */
@Repository
public class RunQuotaRepository {
    private static final BigDecimal ZERO_SECONDS = BigDecimal.ZERO.setScale(3);

    public record TextUsageBaseline(long settledTokens, long settledMessages) {
        public TextUsageBaseline {
            if (settledTokens < 0 || settledMessages < 0) {
                throw new IllegalArgumentException("Usage baseline cannot be negative");
            }
        }
    }

    public record TextReservation(
            String quotaSubject, QuotaType quotaType, long quotaLimit, long reserveTokens, long reserveMessages) {
        public TextReservation {
            Objects.requireNonNull(quotaSubject, "quotaSubject is required");
            Objects.requireNonNull(quotaType, "quotaType is required");
            if (quotaLimit < 0 || reserveTokens < 0 || reserveMessages < 0) {
                throw new IllegalArgumentException("Quota bounds cannot be negative");
            }
        }
    }

    public record AttemptSettlement(
            String attemptId,
            RunAttemptState state,
            String providerRequestId,
            String reportedUsageJson,
            long actualTokens,
            long actualMessages,
            long reservedTokens,
            long reservedMessages,
            RunUsageStatus usageStatus,
            String errorCode,
            String diagnosticRef) {
        public AttemptSettlement {
            Objects.requireNonNull(attemptId, "attemptId is required");
            Objects.requireNonNull(state, "state is required");
            Objects.requireNonNull(usageStatus, "usageStatus is required");
            if (actualTokens < 0 || actualMessages < 0 || reservedTokens < 0 || reservedMessages < 0) {
                throw new IllegalArgumentException("Usage counts cannot be negative");
            }
        }
    }

    private final ChatRunCoordinationMapper mapper;
    private final TransactionTemplate transactions;

    @Autowired
    public RunQuotaRepository(ChatRunCoordinationMapper mapper, PlatformTransactionManager transactionManager) {
        this.mapper = Objects.requireNonNull(mapper);
        this.transactions = new TransactionTemplate(Objects.requireNonNull(transactionManager));
        this.transactions.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.transactions.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    }

    public Optional<ChatRunQuota> find(String quotaSubject) {
        return mapper.findQuota(quotaSubject);
    }

    /**
     * Ensures the quota row has been lazily seeded once. The {@code baselineSupplier} is ONLY invoked
     * outside any SQL transaction when the row does not exist yet or {@code seeded == 0}.
     */
    public ChatRunQuota ensureSeeded(String quotaSubject, Supplier<TextUsageBaseline> baselineSupplier) {
        Objects.requireNonNull(quotaSubject, "quotaSubject is required");
        Objects.requireNonNull(baselineSupplier, "baselineSupplier is required");
        Optional<ChatRunQuota> existing = mapper.findQuota(quotaSubject);
        if (existing.isPresent()
                && existing.get().getSeeded() != null
                && existing.get().getSeeded() == 1) {
            return existing.get();
        }
        // Compute historical baseline outside the write transaction (eliminating O(N) scans under FOR UPDATE).
        TextUsageBaseline baseline = Objects.requireNonNull(baselineSupplier.get(), "baseline is required");
        return transactions.execute(status -> {
            mapper.seedQuotaIfUnseeded(quotaSubject, baseline.settledTokens(), baseline.settledMessages());
            return mapper.findQuota(quotaSubject)
                    .orElseThrow(() -> new IllegalStateException("Quota row missing after seed: " + quotaSubject));
        });
    }

    public ChatRunQuota reserveText(TextReservation reservation) {
        return transactions.execute(status -> reserveTextInsideTransaction(reservation));
    }

    /**
     * O(1) single-row locked quota reservation inside an active transaction.
     * Caller must invoke this FIRST in the transaction to obey T02 lock ordering ({@code chat_run_quota} first).
     */
    public ChatRunQuota reserveTextInsideTransaction(TextReservation reservation) {
        Objects.requireNonNull(reservation, "reservation is required");
        if (reservation.quotaType() == QuotaType.NONE) {
            return null;
        }
        mapper.initializeQuota(reservation.quotaSubject());
        ChatRunQuota quota = mapper.lockQuota(reservation.quotaSubject())
                .orElseThrow(() -> new IllegalStateException("Quota row missing: " + reservation.quotaSubject()));
        if (quota.getSeeded() == null || quota.getSeeded() == 0) {
            throw new IllegalStateException(
                    "Quota subject must be seeded before hot-path reservation: " + reservation.quotaSubject());
        }

        long settledTokens = zeroIfNull(quota.getSettledTokens());
        long reservedTokens = zeroIfNull(quota.getReservedTokens());
        long settledMessages = zeroIfNull(quota.getSettledMessages());
        long reservedMessages = zeroIfNull(quota.getReservedMessages());

        if (reservation.quotaType() == QuotaType.TOKENS) {
            long projected = Math.addExact(Math.addExact(settledTokens, reservedTokens), reservation.reserveTokens());
            if (projected > reservation.quotaLimit()) {
                throw new QuotaExhaustedException("QUOTA_EXHAUSTED", "Token quota exceeded");
            }
        } else if (reservation.quotaType() == QuotaType.MESSAGES) {
            long projected =
                    Math.addExact(Math.addExact(settledMessages, reservedMessages), reservation.reserveMessages());
            if (projected > reservation.quotaLimit()) {
                throw new QuotaExhaustedException("QUOTA_EXHAUSTED", "Message quota exceeded");
            }
        }

        mapper.adjustQuota(
                reservation.quotaSubject(),
                0L,
                0L,
                reservation.reserveTokens(),
                reservation.reserveMessages(),
                ZERO_SECONDS,
                ZERO_SECONDS,
                0);
        return mapper.findQuota(reservation.quotaSubject())
                .orElseThrow(() -> new IllegalStateException("Quota row missing after reserve"));
    }

    public boolean settleAttempt(AttemptSettlement settlement) {
        return Boolean.TRUE.equals(transactions.execute(status -> settleAttemptInsideTransaction(settlement)));
    }

    /**
     * Idempotently settles a model attempt and updates {@code chat_run_quota} in O(1) inside an active transaction.
     * Follows T02 lock order: locks {@code chat_run_quota} first (if applicable), then CAS-updates
     * {@code chat_run_attempt}. Returns {@code true} iff this call performed the settlement transition.
     */
    public boolean settleAttemptInsideTransaction(AttemptSettlement settlement) {
        Objects.requireNonNull(settlement, "settlement is required");
        ChatRunAttempt attempt = mapper.findAttempt(settlement.attemptId())
                .orElseThrow(() -> new IllegalStateException("Attempt not found: " + settlement.attemptId()));
        String quotaSubject = attempt.getQuotaSubject();
        if (quotaSubject != null && !quotaSubject.isBlank()) {
            mapper.initializeQuota(quotaSubject);
            mapper.lockQuota(quotaSubject);
        }

        int updated = mapper.settleAttempt(
                settlement.attemptId(),
                settlement.state().name(),
                settlement.providerRequestId(),
                settlement.reportedUsageJson(),
                settlement.usageStatus().name(),
                settlement.errorCode(),
                settlement.diagnosticRef());
        if (updated != 1) {
            return false;
        }

        if (quotaSubject != null && !quotaSubject.isBlank()) {
            if (settlement.usageStatus() == RunUsageStatus.SETTLED) {
                mapper.adjustQuota(
                        quotaSubject,
                        settlement.actualTokens(),
                        settlement.actualMessages(),
                        -settlement.reservedTokens(),
                        -settlement.reservedMessages(),
                        ZERO_SECONDS,
                        ZERO_SECONDS,
                        0);
            } else if (settlement.usageStatus() == RunUsageStatus.EXEMPT) {
                mapper.adjustQuota(
                        quotaSubject,
                        0L,
                        0L,
                        -settlement.reservedTokens(),
                        -settlement.reservedMessages(),
                        ZERO_SECONDS,
                        ZERO_SECONDS,
                        0);
            }
            // When usageStatus == UNKNOWN, reservation stays held until reconciled (never silently zeroed).
        }
        return true;
    }

    public ChatRunQuota reconcileTextQuota(String quotaSubject, long settledTokens, long settledMessages) {
        if (settledTokens < 0 || settledMessages < 0) {
            throw new IllegalArgumentException("Settled usage cannot be negative");
        }
        return transactions.execute(status -> {
            mapper.initializeQuota(quotaSubject);
            mapper.lockQuota(quotaSubject);
            mapper.reconcileTextQuota(quotaSubject, settledTokens, settledMessages);
            return mapper.findQuota(quotaSubject)
                    .orElseThrow(() -> new IllegalStateException("Quota row missing after reconcile"));
        });
    }

    /**
     * Acquires a Live concurrency slot on {@code live-user:<userId>} and (when creator-billed) reserves a bounded
     * duration slice on {@code live-chat:<chatId>}, strictly in T02 lock order ({@code live-user} -> {@code live-chat}).
     * Returns the effective reserved slice seconds (or {@code requestedSliceSeconds} when BYOK/unlimited).
     */
    public BigDecimal reserveLiveInsideTransaction(
            String userQuotaSubject,
            int maxConcurrentPerUser,
            String chatQuotaSubjectOrNull,
            BigDecimal chatQuotaLimitSecondsOrNull,
            BigDecimal maxSliceSeconds) {
        Objects.requireNonNull(userQuotaSubject, "userQuotaSubject is required");
        Objects.requireNonNull(maxSliceSeconds, "maxSliceSeconds is required");
        if (maxConcurrentPerUser <= 0 || maxSliceSeconds.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Invalid live concurrency or slice bounds");
        }

        mapper.initializeQuota(userQuotaSubject);
        ChatRunQuota userQuota = mapper.lockQuota(userQuotaSubject)
                .orElseThrow(() -> new IllegalStateException("Live user quota row missing"));
        int active = userQuota.getActiveLiveConnections() == null ? 0 : userQuota.getActiveLiveConnections();
        if (active >= maxConcurrentPerUser) {
            throw new QuotaExhaustedException("LIVE_CONCURRENCY_EXCEEDED", "Too many concurrent live sessions");
        }

        BigDecimal effectiveSlice = maxSliceSeconds;
        if (chatQuotaSubjectOrNull != null && chatQuotaLimitSecondsOrNull != null) {
            mapper.initializeQuota(chatQuotaSubjectOrNull);
            ChatRunQuota chatQuota = mapper.lockQuota(chatQuotaSubjectOrNull)
                    .orElseThrow(() -> new IllegalStateException("Live chat quota row missing"));
            BigDecimal settled = zeroIfNull(chatQuota.getSettledLiveSeconds());
            BigDecimal reserved = zeroIfNull(chatQuota.getReservedLiveSeconds());
            BigDecimal remaining = chatQuotaLimitSecondsOrNull.subtract(settled).subtract(reserved);
            if (remaining.compareTo(BigDecimal.ZERO) <= 0) {
                throw new QuotaExhaustedException("LIVE_QUOTA_EXHAUSTED", "Creator live duration quota exhausted");
            }
            if (remaining.compareTo(effectiveSlice) < 0) {
                effectiveSlice = remaining;
            }
            mapper.adjustQuota(chatQuotaSubjectOrNull, 0L, 0L, 0L, 0L, ZERO_SECONDS, effectiveSlice, 0);
        }

        mapper.adjustQuota(userQuotaSubject, 0L, 0L, 0L, 0L, ZERO_SECONDS, ZERO_SECONDS, 1);
        return effectiveSlice;
    }

    public void settleLiveInsideTransaction(
            String userQuotaSubject,
            String chatQuotaSubjectOrNull,
            BigDecimal reservedSliceSeconds,
            BigDecimal actualSettledSeconds) {
        Objects.requireNonNull(userQuotaSubject, "userQuotaSubject is required");
        BigDecimal reserved = reservedSliceSeconds == null ? ZERO_SECONDS : reservedSliceSeconds;
        BigDecimal settled = actualSettledSeconds == null ? ZERO_SECONDS : actualSettledSeconds;
        if (reserved.compareTo(BigDecimal.ZERO) < 0 || settled.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Live quota settlement values cannot be negative");
        }

        mapper.initializeQuota(userQuotaSubject);
        mapper.lockQuota(userQuotaSubject);
        if (chatQuotaSubjectOrNull != null) {
            mapper.initializeQuota(chatQuotaSubjectOrNull);
            mapper.lockQuota(chatQuotaSubjectOrNull);
            mapper.adjustQuota(chatQuotaSubjectOrNull, 0L, 0L, 0L, 0L, settled, reserved.negate(), 0);
        }
        mapper.adjustQuota(userQuotaSubject, 0L, 0L, 0L, 0L, ZERO_SECONDS, ZERO_SECONDS, -1);
    }

    private static long zeroIfNull(Long value) {
        return value == null ? 0L : value;
    }

    private static BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? ZERO_SECONDS : value;
    }
}
