package fun.freechat.service.chat.harness;

import fun.freechat.mapper.ChatRunCoordinationMapper;
import fun.freechat.model.ChatRunAttempt;
import fun.freechat.model.ChatRunEventRecord;
import fun.freechat.model.ChatRunRecord;
import fun.freechat.model.ChatRunScope;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Durable run state machine repository backed by {@code chat_run}, {@code chat_run_scope},
 * {@code chat_run_event}, {@code chat_run_attempt}, and {@code chat_run_quota}.
 *
 * <p>All public methods run inside short {@code REQUIRES_NEW} ({@code READ_COMMITTED}) transactions,
 * while {@code *InsideTransaction} methods allow {@code MemoryTurnRepository} / foreground adapters
 * to fuse TX2 (claim + input + O(1) reserve + attempt + started) and TX3 (complete + settle + terminal)
 * into single short transactions following strict T02 lock order.
 */
@Repository
public class RunRepository {
    public static final String EVENT_ADMISSION = "admission";
    public static final String EVENT_STARTED = "started";
    public static final String EVENT_CANCEL_REQUESTED = "cancel_requested";
    public static final String EVENT_TERMINAL = "terminal";

    public record AdmitRequest(
            String chatId,
            String userId,
            String characterUid,
            String backendId,
            DriverKind driver,
            String causalRunId,
            String clientRequestId,
            String requestHash,
            String requestRef,
            String sourceLiveId,
            Long connectionGeneration,
            String delegationId,
            Duration deadlineDuration,
            String promptBindingJson,
            String budgetLimitsJson) {
        public AdmitRequest {
            Objects.requireNonNull(chatId, "chatId is required");
            Objects.requireNonNull(userId, "userId is required");
            Objects.requireNonNull(characterUid, "characterUid is required");
            Objects.requireNonNull(backendId, "backendId is required");
            Objects.requireNonNull(driver, "driver is required");
            Objects.requireNonNull(clientRequestId, "clientRequestId is required");
            Objects.requireNonNull(requestHash, "requestHash is required");
            Objects.requireNonNull(deadlineDuration, "deadlineDuration is required");
            if (driver == DriverKind.LIVE_SESSION && sourceLiveId != null) {
                throw new IllegalArgumentException("LIVE_SESSION must not set sourceLiveId");
            }
            if (driver == DriverKind.LIVE_DELEGATION
                    && (sourceLiveId == null || connectionGeneration == null || delegationId == null)) {
                throw new IllegalArgumentException(
                        "LIVE_DELEGATION requires sourceLiveId, connectionGeneration, and delegationId");
            }
        }
    }

    public record AdmitResult(ChatRunRecord run, boolean created) {}

    public record AttemptSpec(
            String attemptId,
            int stepNo,
            int attemptNo,
            String modelId,
            String capabilityHash,
            String requestHash,
            String requestRef,
            String quotaSubject,
            String reservationJson,
            RunUsageStatus usageStatus) {
        public AttemptSpec {
            Objects.requireNonNull(attemptId, "attemptId is required");
            Objects.requireNonNull(modelId, "modelId is required");
            Objects.requireNonNull(capabilityHash, "capabilityHash is required");
            Objects.requireNonNull(requestHash, "requestHash is required");
            Objects.requireNonNull(usageStatus, "usageStatus is required");
        }
    }

    public record ClaimResult(ChatRunRecord run, RunLease lease, ChatRunAttempt attempt, ChatRunEventRecord event) {}

    public record CompleteRequest(
            RunLease lease,
            RunState terminalState,
            String phase,
            Long resultMessageId,
            String resultRef,
            String errorCode,
            String budgetReservedJson,
            String budgetReportedJson,
            Duration gcRetention,
            RunQuotaRepository.AttemptSettlement attemptSettlement,
            String terminalEventPayloadJson) {
        public CompleteRequest {
            Objects.requireNonNull(lease, "lease is required");
            Objects.requireNonNull(terminalState, "terminalState is required");
            if (!terminalState.isTerminal()) {
                throw new IllegalArgumentException("Expected terminal state, got " + terminalState);
            }
            Objects.requireNonNull(gcRetention, "gcRetention is required");
        }
    }

    public record CompleteResult(boolean committed, ChatRunRecord run, ChatRunEventRecord event) {}

    private final ChatRunCoordinationMapper mapper;
    private final RunScopeRepository scopes;
    private final RunJournal journal;
    private final RunQuotaRepository quotas;
    private final TransactionTemplate transactions;

    @Autowired
    public RunRepository(
            ChatRunCoordinationMapper mapper,
            RunScopeRepository scopes,
            RunJournal journal,
            RunQuotaRepository quotas,
            PlatformTransactionManager transactionManager) {
        this.mapper = Objects.requireNonNull(mapper);
        this.scopes = Objects.requireNonNull(scopes);
        this.journal = Objects.requireNonNull(journal);
        this.quotas = Objects.requireNonNull(quotas);
        this.transactions = new TransactionTemplate(Objects.requireNonNull(transactionManager));
        this.transactions.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.transactions.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    }

    public Optional<ChatRunRecord> find(String runId) {
        return mapper.findRun(runId);
    }

    public Optional<ChatRunAttempt> findAttempt(String attemptId) {
        return mapper.findAttempt(attemptId);
    }

    /**
     * Verifies lease identity and expiration against live DB state and the DB UTC clock:
     * active scope at the leased generation (and active foreground slot when applicable),
     * {@code RUNNING} state without pending cancellation, matching {@code claimToken}/{@code claimEpoch},
     * and non-expired {@code leaseUntil} and {@code deadline}.
     */
    public boolean isLeaseActive(RunLease lease) {
        if (lease == null) {
            return false;
        }
        ChatRunScope scope = scopes.find(lease.chatId()).orElse(null);
        if (scope == null
                || !RunScopeRepository.STATUS_ACTIVE.equals(scope.getStatus())
                || !Objects.equals(scope.getGeneration(), lease.generation())) {
            return false;
        }
        ChatRunRecord run = mapper.findRun(lease.runId()).orElse(null);
        if (run == null
                || !Objects.equals(run.getChatId(), lease.chatId())
                || !Objects.equals(run.getGeneration(), lease.generation())
                || !RunState.RUNNING.name().equals(run.getState())
                || run.getCancelRequestedAt() != null
                || !Objects.equals(run.getClaimToken(), lease.claimToken())
                || !Objects.equals(run.getClaimEpoch(), lease.claimEpoch())) {
            return false;
        }
        if (DriverKind.FOREGROUND.name().equals(run.getDriver())
                && !Objects.equals(scope.getActiveRunId(), lease.runId())) {
            return false;
        }
        LocalDateTime now = mapper.databaseNow();
        if (run.getLeaseUntil() == null || !run.getLeaseUntil().isAfter(now)) {
            return false;
        }
        return run.getDeadline() == null || run.getDeadline().isAfter(now);
    }

    /**
     * TX1 (Admit): initializes/locks {@code chat_run_scope}, enforces {@code UNIQUE(chat_id, generation, client_request_id)}
     * idempotency (returning existing run on identical {@code requestHash} or throwing {@link RunConflictException} on
     * hash mismatch), inserts {@code chat_run(QUEUED)}, and appends {@code run.queued} inside the same short transaction.
     */
    public AdmitResult admit(AdmitRequest request) {
        Objects.requireNonNull(request, "request is required");
        try {
            return transactions.execute(status -> admitInsideTransaction(request));
        } catch (DuplicateKeyException race) {
            return transactions.execute(status -> resolveDuplicateAdmission(request));
        }
    }

    public AdmitResult admitInsideTransaction(AdmitRequest request) {
        ChatRunScope scope =
                scopes.ensureActiveInsideTransaction(request.chatId(), request.userId(), request.characterUid());
        long generation = scope.getGeneration();

        Optional<ChatRunRecord> existing =
                mapper.findRunByClientRequest(request.chatId(), generation, request.clientRequestId());
        if (existing.isPresent()) {
            return verifyIdempotentMatch(existing.get(), request.requestHash());
        }
        if (request.driver() == DriverKind.LIVE_DELEGATION) {
            Optional<ChatRunRecord> existingDelegation = mapper.findRunByLiveDelegation(
                    request.sourceLiveId(), request.connectionGeneration(), request.delegationId());
            if (existingDelegation.isPresent()) {
                return verifyIdempotentMatch(existingDelegation.get(), request.requestHash());
            }
        }

        String runId = UUID.randomUUID().toString();
        String rootRunId = resolveRootRunId(request.causalRunId(), request.chatId(), generation, runId);
        LocalDateTime now = mapper.databaseNow();
        LocalDateTime deadline = now.plus(request.deadlineDuration());

        ChatRunRecord run = new ChatRunRecord()
                .withRunId(runId)
                .withChatId(request.chatId())
                .withUserId(request.userId())
                .withCharacterUid(request.characterUid())
                .withBackendId(request.backendId())
                .withGeneration(generation)
                .withDriver(request.driver().name())
                .withCausalRunId(request.causalRunId())
                .withRootRunId(rootRunId)
                .withClientRequestId(request.clientRequestId())
                .withRequestHash(request.requestHash())
                .withRequestRef(request.requestRef())
                .withSourceLiveId(request.driver() == DriverKind.LIVE_DELEGATION ? request.sourceLiveId() : null)
                .withConnectionGeneration(request.connectionGeneration())
                .withDelegationId(request.delegationId())
                .withTargetVersion(1L)
                .withState(RunState.QUEUED.name())
                .withPhase("queued")
                .withRevision(0L)
                .withLastSeq(0L)
                .withClaimEpoch(0L)
                .withDeadline(deadline)
                .withNextWakeAt(now)
                .withRetryCount(0)
                .withPromptBinding(defaultJson(request.promptBindingJson()))
                .withBudgetLimits(defaultJson(request.budgetLimitsJson()))
                .withBudgetReserved("{}")
                .withBudgetReported("{}")
                .withGmtCreate(now)
                .withGmtModified(now);

        mapper.insertRun(run);
        journal.appendInsideTransaction(
                runId,
                EVENT_ADMISSION,
                "run.queued",
                RunEventVisibility.PUBLIC,
                "{\"driver\":\"" + request.driver().name() + "\"}");
        ChatRunRecord committed = mapper.findRun(runId)
                .orElseThrow(() -> new IllegalStateException("Run missing after insert: " + runId));
        return new AdmitResult(committed, true);
    }

    /**
     * TX2 (Claim + optional O(1) quota reserve + optional initial attempt + {@code run.started} event) in a single
     * short transaction following T02 lock ordering ({@code chat_run_quota} -> {@code chat_run_scope} -> {@code chat_run}).
     */
    public Optional<ClaimResult> claim(
            String runId,
            Duration leaseDuration,
            String phase,
            String memoryTurnId,
            Long sourceMessageId,
            RunQuotaRepository.TextReservation quotaReservationOrNull,
            AttemptSpec initialAttemptOrNull) {
        return transactions.execute(status -> claimInsideTransaction(
                runId,
                leaseDuration,
                phase,
                memoryTurnId,
                sourceMessageId,
                quotaReservationOrNull,
                initialAttemptOrNull));
    }

    public Optional<ClaimResult> claimInsideTransaction(
            String runId,
            Duration leaseDuration,
            String phase,
            String memoryTurnId,
            Long sourceMessageId,
            RunQuotaRepository.TextReservation quotaReservationOrNull,
            AttemptSpec initialAttemptOrNull) {
        Objects.requireNonNull(runId, "runId is required");
        Objects.requireNonNull(leaseDuration, "leaseDuration is required");

        // T02 lock order: 1) chat_run_quota (when applicable)
        if (quotaReservationOrNull != null) {
            quotas.reserveTextInsideTransaction(quotaReservationOrNull);
        }

        // Read run metadata to locate chatId, then lock scope before run (T02: chat_run_scope -> chat_run).
        Optional<ChatRunRecord> snapshot = mapper.findRun(runId);
        if (snapshot.isEmpty()) {
            return Optional.empty();
        }
        String chatId = snapshot.get().getChatId();
        Optional<ChatRunScope> lockedScope = mapper.lockScope(chatId);
        if (lockedScope.isEmpty()
                || !RunScopeRepository.STATUS_ACTIVE.equals(lockedScope.get().getStatus())) {
            return Optional.empty();
        }
        ChatRunScope scope = lockedScope.get();

        Optional<ChatRunRecord> lockedRun = mapper.lockRun(runId);
        if (lockedRun.isEmpty()) {
            return Optional.empty();
        }
        ChatRunRecord run = lockedRun.get();
        if (!Objects.equals(scope.getGeneration(), run.getGeneration())) {
            return Optional.empty();
        }
        RunState currentState = RunState.fromText(run.getState());
        if (currentState.isTerminal()) {
            return Optional.empty();
        }

        LocalDateTime now = mapper.databaseNow();
        if (run.getDeadline() != null && !run.getDeadline().isAfter(now)) {
            return Optional.empty();
        }
        if (run.getClaimToken() != null
                && run.getLeaseUntil() != null
                && run.getLeaseUntil().isAfter(now)) {
            return Optional.empty();
        }

        LocalDateTime proposedLease = now.plus(leaseDuration);
        LocalDateTime boundedLease = (run.getDeadline() != null && proposedLease.isAfter(run.getDeadline()))
                ? run.getDeadline()
                : proposedLease;

        if (DriverKind.FOREGROUND.name().equals(run.getDriver())) {
            boolean acquiredSlot =
                    scopes.setActiveRunInsideTransaction(chatId, scope.getGeneration(), runId, boundedLease);
            if (!acquiredSlot) {
                return Optional.empty();
            }
        }

        String claimToken = UUID.randomUUID().toString();
        int updated = mapper.claimRun(
                runId,
                scope.getGeneration(),
                run.getRevision(),
                claimToken,
                boundedLease,
                phase == null ? "running" : phase,
                memoryTurnId,
                sourceMessageId);
        if (updated != 1) {
            return Optional.empty();
        }

        ChatRunRecord claimed =
                mapper.findRun(runId).orElseThrow(() -> new IllegalStateException("Run missing after claim: " + runId));
        ChatRunAttempt attempt = null;
        if (initialAttemptOrNull != null) {
            attempt = insertAttemptInsideTransaction(claimed, initialAttemptOrNull, now);
        }

        String eventKey = claimed.getClaimEpoch() == 1L ? EVENT_STARTED : "reclaimed:" + claimed.getClaimEpoch();
        ChatRunEventRecord event = journal.appendInsideTransaction(
                runId,
                eventKey,
                "run.started",
                RunEventVisibility.PUBLIC,
                "{\"claimEpoch\":" + claimed.getClaimEpoch() + "}");

        RunLease lease = new RunLease(
                claimed.getRunId(),
                claimed.getChatId(),
                claimed.getGeneration(),
                claimed.getTargetVersion(),
                claimed.getClaimToken(),
                claimed.getClaimEpoch(),
                claimed.getLeaseUntil(),
                claimed.getDeadline());
        return Optional.of(new ClaimResult(claimed, lease, attempt, event));
    }

    /** Renews worker lease using DB UTC clock without ever extending the run's absolute deadline. */
    public Optional<RunLease> renewLease(RunLease lease, Duration leaseDuration) {
        Objects.requireNonNull(lease, "lease is required");
        Objects.requireNonNull(leaseDuration, "leaseDuration is required");
        return transactions.execute(status -> {
            LocalDateTime now = mapper.databaseNow();
            LocalDateTime candidate = now.plus(leaseDuration);
            int updated = mapper.renewRunLease(lease.runId(), lease.claimToken(), lease.claimEpoch(), candidate);
            if (updated != 1) {
                return Optional.empty();
            }
            ChatRunRecord refreshed = mapper.findRun(lease.runId()).orElseThrow();
            return Optional.of(new RunLease(
                    refreshed.getRunId(),
                    refreshed.getChatId(),
                    refreshed.getGeneration(),
                    refreshed.getTargetVersion(),
                    refreshed.getClaimToken(),
                    refreshed.getClaimEpoch(),
                    refreshed.getLeaseUntil(),
                    refreshed.getDeadline()));
        });
    }

    /**
     * Cooperatively cancels a run. If still {@code QUEUED} and unclaimed, immediately transitions to
     * {@code CANCELLED} with {@code next_wake_at = NULL} and appends {@code run.terminal}.
     */
    public Optional<ChatRunRecord> requestCancel(String runId, long expectedTargetVersion, Duration gcRetention) {
        Objects.requireNonNull(runId, "runId is required");
        Objects.requireNonNull(gcRetention, "gcRetention is required");
        return transactions.execute(status -> {
            Optional<ChatRunRecord> locked = mapper.lockRun(runId);
            if (locked.isEmpty()) {
                return Optional.empty();
            }
            ChatRunRecord run = locked.get();
            if (RunState.fromText(run.getState()).isTerminal()) {
                return Optional.of(run);
            }
            if (!Objects.equals(run.getTargetVersion(), expectedTargetVersion)) {
                throw new RunConflictException("TARGET_VERSION_MISMATCH", "Run targetVersion changed");
            }
            LocalDateTime now = mapper.databaseNow();
            if (RunState.QUEUED.name().equals(run.getState()) && run.getClaimToken() == null) {
                int cancelled = mapper.cancelQueuedRun(runId, expectedTargetVersion, now.plus(gcRetention));
                if (cancelled == 1) {
                    journal.appendInsideTransaction(
                            runId,
                            EVENT_TERMINAL,
                            "run.terminal",
                            RunEventVisibility.PUBLIC,
                            "{\"state\":\"CANCELLED\"}");
                }
            } else {
                mapper.requestRunCancel(runId, expectedTargetVersion);
                journal.appendInsideTransaction(
                        runId,
                        EVENT_CANCEL_REQUESTED + ":" + expectedTargetVersion,
                        "run.cancel_requested",
                        RunEventVisibility.PUBLIC,
                        "{\"targetVersion\":" + expectedTargetVersion + "}");
            }
            return mapper.findRun(runId);
        });
    }

    /**
     * TX3 (Complete + optional O(1) attempt/quota settlement + {@code run.terminal} event) in a single short
     * fenced transaction. Stale workers with an outdated {@code claimToken}/{@code claimEpoch} or mismatched
     * {@code targetVersion} are rejected atomically, while their attempt usage can still be settled separately.
     */
    public CompleteResult complete(CompleteRequest request) {
        return transactions.execute(status -> completeInsideTransaction(request));
    }

    public CompleteResult completeInsideTransaction(CompleteRequest request) {
        Objects.requireNonNull(request, "request is required");
        RunLease lease = request.lease();

        // T02 lock order: 1) chat_run_quota (inside settleAttempt) -> 2) chat_run_scope -> 3) chat_run.
        if (request.attemptSettlement() != null) {
            quotas.settleAttemptInsideTransaction(request.attemptSettlement());
        }

        Optional<ChatRunScope> scope = mapper.lockScope(lease.chatId());
        if (scope.isEmpty() || !Objects.equals(scope.get().getGeneration(), lease.generation())) {
            ChatRunRecord current = mapper.findRun(lease.runId()).orElse(null);
            return new CompleteResult(false, current, null);
        }

        LocalDateTime now = mapper.databaseNow();
        int updated = mapper.completeRun(
                lease.runId(),
                lease.claimToken(),
                lease.claimEpoch(),
                lease.targetVersion(),
                request.terminalState().name(),
                request.phase() == null ? request.terminalState().name().toLowerCase() : request.phase(),
                request.resultMessageId(),
                request.resultRef(),
                request.errorCode(),
                request.budgetReservedJson(),
                request.budgetReportedJson(),
                now.plus(request.gcRetention()));

        if (updated != 1) {
            ChatRunRecord current = mapper.findRun(lease.runId()).orElse(null);
            return new CompleteResult(false, current, null);
        }

        String eventPayload = (request.terminalEventPayloadJson() == null
                        || request.terminalEventPayloadJson().isBlank())
                ? "{\"state\":\"" + request.terminalState().name() + "\"}"
                : request.terminalEventPayloadJson();
        ChatRunEventRecord event = journal.appendInsideTransaction(
                lease.runId(), EVENT_TERMINAL, "run.terminal", RunEventVisibility.PUBLIC, eventPayload);

        ChatRunRecord committed = mapper.findRun(lease.runId())
                .orElseThrow(() -> new IllegalStateException("Run missing after complete: " + lease.runId()));
        return new CompleteResult(true, committed, event);
    }

    public boolean failQueuedAfterSubmitFailure(String runId, String errorCode, Duration gcRetention) {
        return Boolean.TRUE.equals(transactions.execute(status -> {
            LocalDateTime now = mapper.databaseNow();
            int updated = mapper.failQueuedRun(runId, errorCode, now.plus(gcRetention));
            if (updated == 1) {
                journal.appendInsideTransaction(
                        runId,
                        EVENT_TERMINAL,
                        "run.terminal",
                        RunEventVisibility.PUBLIC,
                        "{\"state\":\"FAILED\",\"errorCode\":\"" + (errorCode == null ? "SUBMIT_FAILED" : errorCode)
                                + "\"}");
                return true;
            }
            return false;
        }));
    }

    public List<String> selectWakeableTaskRunIds(int batchSize) {
        int bounded = Math.max(1, Math.min(batchSize, 100));
        return transactions.execute(status -> mapper.selectWakeableTaskRunIds(bounded));
    }

    public List<String> selectWakeableForegroundRunIds(int batchSize) {
        int bounded = Math.max(1, Math.min(batchSize, 100));
        return transactions.execute(status -> mapper.selectWakeableForegroundRunIds(bounded));
    }

    public List<String> selectGcEligibleRunIds(int batchSize) {
        int bounded = Math.max(1, Math.min(batchSize, 500));
        return mapper.selectGcEligibleRunIds(bounded);
    }

    public ChatRunAttempt recordAttempt(ChatRunRecord run, AttemptSpec spec) {
        return transactions.execute(status -> insertAttemptInsideTransaction(run, spec, mapper.databaseNow()));
    }

    private ChatRunAttempt insertAttemptInsideTransaction(ChatRunRecord run, AttemptSpec spec, LocalDateTime now) {
        ChatRunAttempt attempt = new ChatRunAttempt()
                .withAttemptId(spec.attemptId())
                .withRunId(run.getRunId())
                .withTargetVersion(run.getTargetVersion())
                .withStepNo(spec.stepNo())
                .withAttemptNo(spec.attemptNo())
                .withState(RunAttemptState.DISPATCH_INTENT.name())
                .withModelId(spec.modelId())
                .withCapabilityHash(spec.capabilityHash())
                .withRequestHash(spec.requestHash())
                .withRequestRef(spec.requestRef())
                .withQuotaSubject(spec.quotaSubject())
                .withReservation(spec.reservationJson())
                .withUsageStatus(spec.usageStatus().name())
                .withDispatchAt(now)
                .withGmtCreate(now)
                .withGmtModified(now);
        mapper.insertAttempt(attempt);
        return attempt;
    }

    private AdmitResult resolveDuplicateAdmission(AdmitRequest request) {
        ChatRunScope scope = scopes.find(request.chatId())
                .orElseThrow(() -> new IllegalStateException("Scope missing after duplicate key"));
        Optional<ChatRunRecord> existing =
                mapper.findRunByClientRequest(request.chatId(), scope.getGeneration(), request.clientRequestId());
        if (existing.isEmpty() && request.driver() == DriverKind.LIVE_DELEGATION) {
            existing = mapper.findRunByLiveDelegation(
                    request.sourceLiveId(), request.connectionGeneration(), request.delegationId());
        }
        return verifyIdempotentMatch(
                existing.orElseThrow(() -> new IllegalStateException("Duplicate run key could not be resolved")),
                request.requestHash());
    }

    private static AdmitResult verifyIdempotentMatch(ChatRunRecord existing, String requestHash) {
        if (Objects.equals(existing.getRequestHash(), requestHash)) {
            return new AdmitResult(existing, false);
        }
        throw new RunConflictException(
                "CLIENT_REQUEST_ID_CONFLICT", "clientRequestId already bound to a different request payload");
    }

    private String resolveRootRunId(String causalRunId, String chatId, long generation, String selfRunId) {
        if (causalRunId == null || causalRunId.isBlank()) {
            return selfRunId;
        }
        ChatRunRecord parent = mapper.findRun(causalRunId)
                .orElseThrow(() -> new RunConflictException("CAUSAL_RUN_NOT_FOUND", "Causal run not found"));
        if (!Objects.equals(chatId, parent.getChatId()) || !Objects.equals(generation, parent.getGeneration())) {
            throw new RunConflictException("CAUSAL_RUN_SCOPE_MISMATCH", "Causal run belongs to another scope");
        }
        return parent.getRootRunId();
    }

    private static String defaultJson(String json) {
        return (json == null || json.isBlank()) ? "{}" : json;
    }
}
