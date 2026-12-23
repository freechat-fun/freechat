package fun.freechat.service.chat.harness;

import fun.freechat.mapper.ChatRunCoordinationMapper;
import fun.freechat.mapper.ChatTaskCoordinationMapper;
import fun.freechat.model.ChatRunRecord;
import fun.freechat.model.ChatRunScope;
import fun.freechat.model.ChatRunToolCall;
import fun.freechat.service.chat.prompt.PromptCompiler;
import java.time.LocalDateTime;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Coordinates S2 detached background task lifecycle APIs (§9 / §12 / T03 / T04 / T06 / T10):
 * task creation, version-fenced goal retargeting, and hash-bound tool approval decisions,
 * firing {@link TaskWakeupBus#signal(String)} post-commit for sub-200ms wakeups.
 */
@Service
public class TaskCoordinator {

    public record ApprovalOutcome(
            String toolCallId,
            String runId,
            long targetVersion,
            String approvalState,
            String toolCallState,
            boolean runResumed) {}

    private final ChatRunCoordinationMapper runMapper;
    private final ChatTaskCoordinationMapper taskMapper;
    private final RunRepository runs;
    private final RunScopeRepository scopes;
    private final RunJournal journal;
    private final RunArtifactStore artifacts;
    private final TaskWakeupBus wakeupBus;
    private final HarnessProperties properties;
    private final TransactionTemplate transactions;

    @Autowired
    public TaskCoordinator(
            ChatRunCoordinationMapper runMapper,
            ChatTaskCoordinationMapper taskMapper,
            RunRepository runs,
            RunScopeRepository scopes,
            RunJournal journal,
            RunArtifactStore artifacts,
            TaskWakeupBus wakeupBus,
            @Autowired(required = false) HarnessProperties properties,
            PlatformTransactionManager transactionManager) {
        this.runMapper = Objects.requireNonNull(runMapper);
        this.taskMapper = Objects.requireNonNull(taskMapper);
        this.runs = Objects.requireNonNull(runs);
        this.scopes = Objects.requireNonNull(scopes);
        this.journal = Objects.requireNonNull(journal);
        this.artifacts = Objects.requireNonNull(artifacts);
        this.wakeupBus = Objects.requireNonNull(wakeupBus);
        this.properties = properties == null ? new HarnessProperties() : properties;
        this.transactions = new TransactionTemplate(Objects.requireNonNull(transactionManager));
        this.transactions.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.transactions.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    }

    public RunRepository.AdmitResult createTask(
            ConversationCoordinator.TrustedChatScope scope, String clientRequestId, String goal, String causalRunId) {
        Objects.requireNonNull(scope, "scope is required");
        Objects.requireNonNull(clientRequestId, "clientRequestId is required");
        if (goal == null || goal.isBlank()) {
            throw new IllegalArgumentException("Task goal is required");
        }
        String requestHash = PromptCompiler.sha256("TASK:" + goal);
        String budgetLimitsJson = "{\"maxSteps\":"
                + properties.getTask().getMaxSteps()
                + ",\"maxDispatches\":"
                + properties.getTask().getMaxDispatches()
                + ",\"maxToolCalls\":"
                + properties.getTask().getMaxToolCalls()
                + "}";

        var result = runs.admit(new RunRepository.AdmitRequest(
                scope.chatId(),
                scope.userId(),
                scope.characterUid(),
                scope.backendId(),
                DriverKind.TASK,
                causalRunId,
                clientRequestId,
                requestHash,
                goal.length() <= 200 ? goal : null,
                null,
                null,
                null,
                properties.getTask().getDeadline(),
                "{}",
                budgetLimitsJson));

        if (result.created()) {
            wakeupBus.signal("task.created:" + result.run().getRunId());
        }
        return result;
    }

    /**
     * Retargets an active task (T06): checks owner/scope/expectedTargetVersion, increments {@code target_version},
     * supersedes older pending/claimed deliveries and tool calls, sets {@code next_wake_at = NOW()},
     * and wakes workers immediately.
     */
    public ChatRunRecord retargetTask(
            String chatId, String userId, String runId, long expectedTargetVersion, String newGoal) {
        if (newGoal == null || newGoal.isBlank()) {
            throw new IllegalArgumentException("New task goal is required");
        }
        ChatRunRecord updated = transactions.execute(status -> {
            ChatRunRecord run = authorizeTaskOwnerInsideTx(chatId, userId, runId);
            if (RunState.fromText(run.getState()).isTerminal()) {
                throw new RunConflictException("RUN_ALREADY_TERMINAL", "Cannot retarget a terminal task");
            }
            if (!Objects.equals(run.getTargetVersion(), expectedTargetVersion)) {
                throw new RunConflictException("RUN_TARGET_SUPERSEDED", "Task targetVersion mismatch");
            }

            String newHash = PromptCompiler.sha256("TASK:" + newGoal);
            String newRef = newGoal.length() <= 200 ? newGoal : artifacts.writeUtf8(chatId, runId, newGoal);
            int changed = taskMapper.retargetRun(runId, expectedTargetVersion, newHash, newRef);
            if (changed != 1) {
                throw new RunConflictException("RUN_TARGET_SUPERSEDED", "Task targetVersion changed concurrently");
            }

            long nextVersion = expectedTargetVersion + 1L;
            taskMapper.supersedeDeliveriesForRun(runId, nextVersion);
            taskMapper.supersedeOlderToolCalls(runId, nextVersion);
            journal.appendInsideTransaction(
                    runId,
                    "retarget:" + nextVersion,
                    "run.retargeted",
                    RunEventVisibility.PUBLIC,
                    "{\"targetVersion\":" + nextVersion + "}");
            return runMapper.findRun(runId).orElseThrow();
        });

        wakeupBus.signal("task.retargeted:" + runId);
        return updated;
    }

    /**
     * Applies an explicit approval/rejection decision for a pending task tool call (T03 / T04 / T10).
     * Re-verifies chat owner, scope generation, targetVersion, {@code approvalHash}, and expiry;
     * idempotent on repeated identical decision; wakes workers immediately when all pending approvals clear.
     */
    public ApprovalOutcome decideApproval(
            String chatId, String userId, String runId, String toolCallId, String approvalHash, boolean approved) {
        Objects.requireNonNull(approvalHash, "approvalHash is required");
        String targetDecision = approved ? "approved" : "rejected";
        String nextCallState = approved ? "PREPARED" : "DENIED";

        ApprovalOutcome outcome = transactions.execute(status -> {
            ChatRunRecord run = authorizeTaskOwnerInsideTx(chatId, userId, runId);
            ChatRunToolCall call = taskMapper
                    .lockToolCall(toolCallId)
                    .orElseThrow(() -> new RunNotFoundException("TOOL_CALL_NOT_FOUND", "Tool call not found"));
            if (!Objects.equals(runId, call.getRunId())) {
                throw new RunForbiddenException("RUN_ACCESS_DENIED", "Tool call does not belong to run");
            }
            if (!Objects.equals(run.getTargetVersion(), call.getTargetVersion())) {
                throw new RunConflictException("RUN_TARGET_SUPERSEDED", "Approval belongs to a superseded version");
            }
            if (!Objects.equals(approvalHash, call.getApprovalHash())) {
                throw new RunConflictException("APPROVAL_HASH_MISMATCH", "Approval hash does not match bound call");
            }

            // Idempotent replay of an identical prior decision (T03).
            if (targetDecision.equals(call.getApprovalState()) && Objects.equals(userId, call.getDecisionUserId())) {
                return new ApprovalOutcome(
                        toolCallId, runId, run.getTargetVersion(), call.getApprovalState(), call.getState(), false);
            }
            if (!"pending".equals(call.getApprovalState())) {
                throw new RunConflictException("APPROVAL_ALREADY_DECIDED", "Approval already finalized");
            }

            LocalDateTime now = runMapper.databaseNow();
            if (call.getApprovalExpiresAt() != null
                    && !call.getApprovalExpiresAt().isAfter(now)) {
                throw new RunConflictException("APPROVAL_EXPIRED", "Approval window expired");
            }

            int updated = taskMapper.decideToolCallApproval(
                    toolCallId, runId, run.getTargetVersion(), approvalHash, targetDecision, nextCallState, userId);
            if (updated != 1) {
                throw new RunConflictException("APPROVAL_CONFLICT", "Approval decision could not be applied");
            }

            journal.appendInsideTransaction(
                    runId,
                    "approval:" + toolCallId + ":" + targetDecision,
                    "tool.approval_" + targetDecision,
                    RunEventVisibility.PUBLIC,
                    "{\"toolCallId\":\"" + toolCallId + "\",\"decision\":\"" + targetDecision + "\"}");

            boolean resumed = false;
            if (taskMapper.countPendingApprovals(runId, run.getTargetVersion()) == 0L) {
                resumed = taskMapper.resumeWaitingRun(runId, run.getTargetVersion()) == 1;
            }
            return new ApprovalOutcome(
                    toolCallId, runId, run.getTargetVersion(), targetDecision, nextCallState, resumed);
        });

        if (outcome.runResumed()) {
            wakeupBus.signal("approval.resumed:" + runId);
        }
        return outcome;
    }

    private ChatRunRecord authorizeTaskOwnerInsideTx(String chatId, String userId, String runId) {
        ChatRunRecord run = runMapper
                .lockRun(runId)
                .orElseThrow(() -> new RunNotFoundException("RUN_NOT_FOUND", "Task run not found"));
        if (!Objects.equals(chatId, run.getChatId()) || !Objects.equals(userId, run.getUserId())) {
            throw new RunForbiddenException("RUN_ACCESS_DENIED", "Access denied to task run");
        }
        ChatRunScope scope = scopes.find(chatId)
                .orElseThrow(() -> new RunGoneException("RUN_SCOPE_STALE", "Chat scope unavailable"));
        if (!RunScopeRepository.STATUS_ACTIVE.equals(scope.getStatus())
                || !Objects.equals(scope.getGeneration(), run.getGeneration())) {
            throw new RunGoneException("RUN_SCOPE_STALE", "Task belongs to a cleared or deleted generation");
        }
        return run;
    }
}
