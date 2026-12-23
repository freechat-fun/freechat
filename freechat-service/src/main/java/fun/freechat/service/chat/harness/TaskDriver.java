package fun.freechat.service.chat.harness;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.chat.response.PartialResponse;
import dev.langchain4j.model.chat.response.PartialResponseContext;
import dev.langchain4j.model.chat.response.PartialThinking;
import dev.langchain4j.model.chat.response.PartialThinkingContext;
import dev.langchain4j.model.chat.response.PartialToolCall;
import dev.langchain4j.model.chat.response.PartialToolCallContext;
import dev.langchain4j.model.chat.response.StreamingChatResponseHandler;
import dev.langchain4j.model.chat.response.StreamingHandle;
import dev.langchain4j.service.tool.ToolExecutor;
import fun.freechat.mapper.ChatRunCoordinationMapper;
import fun.freechat.mapper.ChatTaskCoordinationMapper;
import fun.freechat.model.ChatRunRecord;
import fun.freechat.model.ChatRunToolCall;
import fun.freechat.service.chat.prompt.PromptCompiler;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Detached background task execution driver (§9 / T01–T10):
 * <ul>
 *   <li>Runs in isolated {@link TaskExecutionInput} context (never calls {@code LongTermChatMemoryStore.open},
 *       never holds chat FIFO queue lock, never writes internal task steps to {@code chat_history}).</li>
 *   <li>Uses underlying {@link StreamingChatModel} to keep long-reasoning connections alive and support
 *       immediate cooperative cancellation via {@link StreamingHandle#cancel()} (T10).</li>
 *   <li>Preflights entire tool batches before persisting or dispatching ANY single tool (T02).</li>
 *   <li>Pauses into {@code WAITING_APPROVAL} releasing claim and worker thread until explicit approval
 *       arrives and wakes workers via {@link TaskWakeupBus} (T03).</li>
 *   <li>Commits terminal result + {@code chat_run_delivery} outbox atomically in one short SQL transaction (D01).</li>
 * </ul>
 */
@Service
@Slf4j
public class TaskDriver {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Duration DEFAULT_APPROVAL_TTL = Duration.ofHours(1);

    public record RegisteredTool(ToolSpecification specification, ToolExecutor executor, ToolExecutionPolicy policy) {
        public RegisteredTool {
            Objects.requireNonNull(specification, "specification is required");
            Objects.requireNonNull(executor, "executor is required");
            policy = policy == null ? ToolExecutionPolicy.unknownDefault() : policy;
        }
    }

    public record TaskExecutionInput(
            RunLease lease,
            String goal,
            String systemPrompt,
            String modelId,
            String capabilityHash,
            StreamingChatModel streamingChatModel,
            Map<String, RegisteredTool> tools,
            int maxSteps,
            BooleanSupplier cancelRequested) {
        public TaskExecutionInput {
            Objects.requireNonNull(lease, "lease is required");
            Objects.requireNonNull(goal, "goal is required");
            Objects.requireNonNull(streamingChatModel, "streamingChatModel is required");
            tools = tools == null ? Map.of() : Map.copyOf(tools);
            cancelRequested = cancelRequested == null ? () -> false : cancelRequested;
        }
    }

    public record TaskExecutionResult(
            RunState state, int stepsExecuted, String resultRef, String errorCode, List<String> pendingToolCallIds) {}

    private final ChatRunCoordinationMapper runMapper;
    private final ChatTaskCoordinationMapper taskMapper;
    private final RunRepository runs;
    private final RunJournal journal;
    private final RunDeliveryService deliveries;
    private final RunArtifactStore artifacts;
    private final ToolResultSpiller spiller;
    private final TaskWakeupBus wakeupBus;
    private final HarnessProperties properties;
    private final TransactionTemplate transactions;

    @Autowired
    public TaskDriver(
            ChatRunCoordinationMapper runMapper,
            ChatTaskCoordinationMapper taskMapper,
            RunRepository runs,
            RunJournal journal,
            RunDeliveryService deliveries,
            RunArtifactStore artifacts,
            ToolResultSpiller spiller,
            TaskWakeupBus wakeupBus,
            @Autowired(required = false) HarnessProperties properties,
            PlatformTransactionManager transactionManager) {
        this.runMapper = Objects.requireNonNull(runMapper);
        this.taskMapper = Objects.requireNonNull(taskMapper);
        this.runs = Objects.requireNonNull(runs);
        this.journal = Objects.requireNonNull(journal);
        this.deliveries = Objects.requireNonNull(deliveries);
        this.artifacts = Objects.requireNonNull(artifacts);
        this.spiller = Objects.requireNonNull(spiller);
        this.wakeupBus = Objects.requireNonNull(wakeupBus);
        this.properties = properties == null ? new HarnessProperties() : properties;
        this.transactions = new TransactionTemplate(Objects.requireNonNull(transactionManager));
        this.transactions.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.transactions.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    }

    /**
     * Executes bounded steps of a claimed task run until it completes, pauses for approval, cancels,
     * hits {@code maxSteps}, or encounters an {@code UNKNOWN} side-effect outcome.
     */
    public TaskExecutionResult execute(TaskExecutionInput input) {
        Objects.requireNonNull(input, "input is required");
        RunLease lease = input.lease();
        int maxSteps =
                input.maxSteps() > 0 ? input.maxSteps() : properties.getTask().getMaxSteps();
        String capabilityHash =
                (input.capabilityHash() == null || input.capabilityHash().isBlank())
                        ? PromptCompiler.sha256(String.join(",", input.tools().keySet()))
                        : input.capabilityHash();

        List<ChatMessage> conversation = new ArrayList<>();
        if (input.systemPrompt() != null && !input.systemPrompt().isBlank()) {
            conversation.add(SystemMessage.from(input.systemPrompt()));
        }
        conversation.add(UserMessage.from(input.goal()));

        int stepsExecuted = 0;
        String latestUsableSummary = null;

        // First resume any persisted step tool calls (e.g. after WAITING_APPROVAL resume, T03).
        List<ChatRunToolCall> resumedCalls = findResumableStepCalls(lease);
        if (!resumedCalls.isEmpty()) {
            TaskExecutionResult resumedOutcome =
                    executeApprovedOrPreparedBatch(input, lease, resumedCalls, conversation);
            if (resumedOutcome != null) {
                return resumedOutcome;
            }
            stepsExecuted = resumedCalls.getFirst().getStepNo();
        }

        while (stepsExecuted < maxSteps) {
            if (isCancelled(lease, input.cancelRequested())) {
                return finishTerminal(lease, RunState.CANCELLED, null, "CANCELLED", false, stepsExecuted);
            }

            int stepNo = stepsExecuted + 1;
            List<ToolSpecification> specs = input.tools().values().stream()
                    .map(RegisteredTool::specification)
                    .toList();
            ChatRequest request = ChatRequest.builder()
                    .messages(conversation)
                    .toolSpecifications(specs)
                    .build();

            // Record model DISPATCH_INTENT attempt before network call.
            String attemptId = UUID.randomUUID().toString();
            ChatRunRecord currentRun = runs.find(lease.runId()).orElseThrow();
            runs.recordAttempt(
                    currentRun,
                    new RunRepository.AttemptSpec(
                            attemptId,
                            stepNo,
                            1,
                            input.modelId() == null ? "task-model" : input.modelId(),
                            capabilityHash,
                            PromptCompiler.sha256(request.messages().toString()),
                            null,
                            null,
                            null,
                            RunUsageStatus.EXEMPT));

            ChatResponse response;
            try {
                response = streamCollectWithCancel(
                        input.streamingChatModel(), request, () -> isCancelled(lease, input.cancelRequested()));
            } catch (StreamCancelledException cancelled) {
                return finishTerminal(lease, RunState.CANCELLED, null, "CANCELLED", false, stepsExecuted);
            } catch (RuntimeException ex) {
                log.warn("Task {} step {} model invocation failed", lease.runId(), stepNo, ex);
                return finishTerminal(lease, RunState.FAILED, null, "MODEL_CALL_FAILED", false, stepsExecuted);
            }

            stepsExecuted = stepNo;
            AiMessage ai = response.aiMessage();
            conversation.add(ai);

            if (ai == null || !ai.hasToolExecutionRequests()) {
                String summary = (ai == null || ai.text() == null) ? "" : ai.text();
                TaskResult taskResult = new TaskResult(
                        TaskResult.SCHEMA_VERSION,
                        lease.runId(),
                        lease.targetVersion(),
                        TaskResult.Status.COMPLETE,
                        summary,
                        List.of(),
                        List.of(),
                        List.of(),
                        List.of());
                return finishTerminal(lease, RunState.SUCCEEDED, taskResult.toJson(), null, true, stepsExecuted);
            }

            if (ai.text() != null && !ai.text().isBlank()) {
                latestUsableSummary = ai.text();
            }

            // Whole-batch preflight BEFORE persisting or dispatching ANY single tool (T02).
            List<ToolExecutionRequest> batch = ai.toolExecutionRequests();
            String preflightError = preflightBatch(batch, input.tools());
            if (preflightError != null) {
                return finishTerminal(lease, RunState.FAILED, null, preflightError, false, stepsExecuted);
            }

            // Persist all batch tool calls + checkpoint in one short TX; pause if any requires approval.
            BatchPersistResult persisted =
                    persistBatchAndCheckApproval(lease, stepNo, batch, input.tools(), capabilityHash);
            if (!persisted.pendingApprovalIds().isEmpty()) {
                return new TaskExecutionResult(
                        RunState.WAITING_APPROVAL, stepsExecuted, null, null, persisted.pendingApprovalIds());
            }

            TaskExecutionResult batchOutcome =
                    executeApprovedOrPreparedBatch(input, lease, persisted.calls(), conversation);
            if (batchOutcome != null) {
                return batchOutcome;
            }
        }

        // Max steps exhausted (T01): NEVER make an extra unpaid "summary" model call!
        if (latestUsableSummary != null && !latestUsableSummary.isBlank()) {
            TaskResult partial = new TaskResult(
                    TaskResult.SCHEMA_VERSION,
                    lease.runId(),
                    lease.targetVersion(),
                    TaskResult.Status.PARTIAL,
                    latestUsableSummary,
                    List.of(),
                    List.of(),
                    List.of("max_steps_reached"),
                    List.of());
            return finishTerminal(lease, RunState.PARTIAL, partial.toJson(), "MAX_STEPS_EXCEEDED", true, stepsExecuted);
        }
        return finishTerminal(lease, RunState.FAILED, null, "MAX_STEPS_EXCEEDED", false, stepsExecuted);
    }

    /**
     * Collects a complete {@link ChatResponse} via {@link StreamingChatModel} so long-reasoning calls
     * keep connections alive and abort immediately via {@link StreamingHandle#cancel()} on cancel (T10).
     */
    static ChatResponse streamCollectWithCancel(
            StreamingChatModel model, ChatRequest request, BooleanSupplier cancelled) {
        CompletableFuture<ChatResponse> future = new CompletableFuture<>();
        AtomicReference<StreamingHandle> handleRef = new AtomicReference<>();

        Runnable checkCancel = () -> {
            if (cancelled.getAsBoolean()) {
                StreamingHandle handle = handleRef.get();
                if (handle != null) {
                    handle.cancel();
                }
                future.completeExceptionally(new StreamCancelledException());
            }
        };

        if (cancelled.getAsBoolean()) {
            throw new StreamCancelledException();
        }

        model.chat(request, new StreamingChatResponseHandler() {
            private void capture(StreamingHandle handle) {
                if (handle != null) {
                    handleRef.compareAndSet(null, handle);
                }
                checkCancel.run();
            }

            @Override
            public void onPartialResponse(String partialResponse) {
                checkCancel.run();
            }

            @Override
            public void onPartialResponse(PartialResponse partialResponse, PartialResponseContext context) {
                capture(context == null ? null : context.streamingHandle());
            }

            @Override
            public void onPartialThinking(PartialThinking partialThinking) {
                checkCancel.run();
            }

            @Override
            public void onPartialThinking(PartialThinking partialThinking, PartialThinkingContext context) {
                capture(context == null ? null : context.streamingHandle());
            }

            @Override
            public void onPartialToolCall(PartialToolCall partialToolCall) {
                checkCancel.run();
            }

            @Override
            public void onPartialToolCall(PartialToolCall partialToolCall, PartialToolCallContext context) {
                capture(context == null ? null : context.streamingHandle());
            }

            @Override
            public void onCompleteResponse(ChatResponse completeResponse) {
                if (!cancelled.getAsBoolean()) {
                    future.complete(completeResponse);
                } else {
                    checkCancel.run();
                }
            }

            @Override
            public void onError(Throwable error) {
                future.completeExceptionally(error);
            }
        });

        try {
            while (true) {
                checkCancel.run();
                try {
                    return future.get(50, TimeUnit.MILLISECONDS);
                } catch (java.util.concurrent.TimeoutException poll) {
                    // Continue polling cooperative cancel flag while stream runs.
                }
            }
        } catch (StreamCancelledException ex) {
            throw ex;
        } catch (Exception ex) {
            Throwable cause = ex.getCause() == null ? ex : ex.getCause();
            if (cause instanceof StreamCancelledException sce) {
                throw sce;
            }
            if (cause instanceof RuntimeException re) {
                throw re;
            }
            throw new IllegalStateException("Task streaming model call failed", cause);
        }
    }

    private String preflightBatch(List<ToolExecutionRequest> batch, Map<String, RegisteredTool> tools) {
        if (batch == null || batch.isEmpty()) {
            return "EMPTY_TOOL_BATCH";
        }
        Set<String> seenIds = new HashSet<>();
        for (ToolExecutionRequest req : batch) {
            if (req == null || req.name() == null || req.name().isBlank()) {
                return "INVALID_TOOL_REQUEST";
            }
            if (!tools.containsKey(req.name())) {
                return "TOOL_NOT_AUTHORIZED";
            }
            if (req.id() != null && !seenIds.add(req.id())) {
                return "DUPLICATE_TOOL_CALL_ID";
            }
            String args = req.arguments();
            if (args != null && !args.isBlank()) {
                try {
                    MAPPER.readTree(args);
                } catch (Exception badJson) {
                    return "INVALID_TOOL_ARGUMENTS";
                }
            }
        }
        return null;
    }

    private record BatchPersistResult(List<ChatRunToolCall> calls, List<String> pendingApprovalIds) {}

    private BatchPersistResult persistBatchAndCheckApproval(
            RunLease lease,
            int stepNo,
            List<ToolExecutionRequest> batch,
            Map<String, RegisteredTool> tools,
            String capabilityHash) {
        return transactions.execute(status -> {
            LocalDateTime now = runMapper.databaseNow();
            LocalDateTime approvalExp = now.plus(DEFAULT_APPROVAL_TTL);
            if (approvalExp.isAfter(lease.deadline())) {
                approvalExp = lease.deadline();
            }

            List<ChatRunToolCall> persisted = new ArrayList<>(batch.size());
            List<String> pendingApprovalIds = new ArrayList<>();

            for (int ordinal = 0; ordinal < batch.size(); ordinal++) {
                ToolExecutionRequest req = batch.get(ordinal);
                RegisteredTool registered = tools.get(req.name());
                ToolExecutionPolicy policy = registered.policy();
                String args = (req.arguments() == null || req.arguments().isBlank()) ? "{}" : req.arguments();
                String argsHash = PromptCompiler.sha256(args);
                String argsRef = args.length() <= 200 ? args : artifacts.writeUtf8(lease.chatId(), lease.runId(), args);

                ToolIdentity identity = new ToolIdentity(lease.runId(), lease.targetVersion(), stepNo, ordinal);
                String toolCallId = UUID.randomUUID().toString();
                boolean needsApproval = policy.requiresExplicitApproval();
                String approvalHash = needsApproval
                        ? ApprovalHash.compute(
                                req.name(),
                                argsHash,
                                identity,
                                capabilityHash,
                                lease.targetVersion(),
                                lease.generation(),
                                approvalExp)
                        : null;

                ChatRunToolCall call = new ChatRunToolCall()
                        .withToolCallId(toolCallId)
                        .withRunId(lease.runId())
                        .withTargetVersion(lease.targetVersion())
                        .withStepNo(stepNo)
                        .withOrdinal(ordinal)
                        .withProviderToolId(req.id())
                        .withToolName(req.name())
                        .withCapabilityHash(capabilityHash)
                        .withArgumentsHash(argsHash)
                        .withArgumentsRef(argsRef)
                        .withEffect(policy.effect().name())
                        .withState(needsApproval ? "WAITING_APPROVAL" : "PREPARED")
                        .withIdempotencyKey(identity.stableKey())
                        .withApprovalHash(approvalHash)
                        .withApprovalExpiresAt(needsApproval ? approvalExp : null)
                        .withApprovalState(needsApproval ? "pending" : "none")
                        .withGmtCreate(now)
                        .withGmtModified(now);

                taskMapper.insertToolCall(call);
                persisted.add(call);
                if (needsApproval) {
                    pendingApprovalIds.add(toolCallId);
                }
            }

            String checkpointRef = artifacts.writeUtf8(lease.chatId(), lease.runId(), "{\"stepNo\":" + stepNo + "}");
            if (!pendingApprovalIds.isEmpty()) {
                taskMapper.pauseRunForWait(
                        lease.runId(),
                        lease.claimToken(),
                        lease.claimEpoch(),
                        lease.targetVersion(),
                        RunState.WAITING_APPROVAL.name(),
                        "waiting_approval",
                        approvalExp,
                        null,
                        null,
                        checkpointRef);
                journal.appendInsideTransaction(
                        lease.runId(),
                        "step:" + stepNo + ":waiting_approval",
                        "run.waiting_approval",
                        RunEventVisibility.PUBLIC,
                        "{\"stepNo\":" + stepNo + ",\"pendingCount\":" + pendingApprovalIds.size() + "}");
            } else {
                taskMapper.updateRunCheckpoint(
                        lease.runId(), lease.claimToken(), lease.claimEpoch(), lease.targetVersion(), checkpointRef);
            }
            return new BatchPersistResult(persisted, pendingApprovalIds);
        });
    }

    private List<ChatRunToolCall> findResumableStepCalls(RunLease lease) {
        // Check step 1..maxSteps for any prepared/approved/dispatched calls on this targetVersion.
        int maxSteps = Math.max(1, properties.getTask().getMaxSteps());
        for (int s = 1; s <= maxSteps; s++) {
            List<ChatRunToolCall> calls = taskMapper.listToolCallsForStep(lease.runId(), lease.targetVersion(), s);
            if (!calls.isEmpty()
                    && calls.stream()
                            .anyMatch(c -> "PREPARED".equals(c.getState())
                                    || "WAITING_APPROVAL".equals(c.getState())
                                    || "DISPATCHED".equals(c.getState()))) {
                return calls;
            }
        }
        return List.of();
    }

    private TaskExecutionResult executeApprovedOrPreparedBatch(
            TaskExecutionInput input, RunLease lease, List<ChatRunToolCall> calls, List<ChatMessage> conversation) {
        for (ChatRunToolCall call : calls) {
            if ("SUCCEEDED".equals(call.getState()) || "FAILED".equals(call.getState())) {
                String priorResult = call.getResultRef() == null ? "" : call.getResultRef();
                conversation.add(ToolExecutionResultMessage.from(
                        call.getProviderToolId() == null ? call.getToolCallId() : call.getProviderToolId(),
                        call.getToolName(),
                        priorResult));
                continue;
            }
            if ("DENIED".equals(call.getState()) || "rejected".equals(call.getApprovalState())) {
                return finishTerminal(
                        lease, RunState.CANCELLED, null, "TOOL_APPROVAL_REJECTED", false, call.getStepNo());
            }
            if ("pending".equals(call.getApprovalState())) {
                return new TaskExecutionResult(
                        RunState.WAITING_APPROVAL, call.getStepNo(), null, null, List.of(call.getToolCallId()));
            }
            if (isCancelled(lease, input.cancelRequested())) {
                return finishTerminal(lease, RunState.CANCELLED, null, "CANCELLED", false, call.getStepNo());
            }

            RegisteredTool registered = input.tools().get(call.getToolName());
            if (registered == null) {
                return finishTerminal(lease, RunState.FAILED, null, "TOOL_ACCESS_REVOKED", false, call.getStepNo());
            }

            // Crash recovery check if already DISPATCHED without receipt (HD4 / T05).
            if ("DISPATCHED".equals(call.getState())) {
                ToolReceiptRecovery.Action recovery =
                        ToolReceiptRecovery.decide(registered.policy(), call.getIdempotencyKey());
                if (recovery == ToolReceiptRecovery.Action.MARK_UNKNOWN) {
                    transactions.executeWithoutResult(st -> taskMapper.recordToolCallReceipt(
                            call.getToolCallId(), "UNKNOWN", null, null, "ACTION_OUTCOME_UNKNOWN"));
                    return finishTerminal(
                            lease, RunState.UNKNOWN, null, "ACTION_OUTCOME_UNKNOWN", false, call.getStepNo());
                }
            } else {
                // Persist DISPATCHED + stable idempotencyKey BEFORE executing external action!
                int marked = transactions.execute(
                        st -> taskMapper.markToolCallDispatched(call.getToolCallId(), call.getIdempotencyKey()));
                if (marked != 1) {
                    return finishTerminal(
                            lease, RunState.FAILED, null, "TOOL_DISPATCH_CONFLICT", false, call.getStepNo());
                }
            }

            String argsJson = resolveArguments(lease, call.getArgumentsRef());
            ToolExecutionRequest execReq = ToolExecutionRequest.builder()
                    .id(call.getProviderToolId() == null ? call.getToolCallId() : call.getProviderToolId())
                    .name(call.getToolName())
                    .arguments(argsJson)
                    .build();

            try {
                String rawOutput = registered.executor().execute(execReq, lease.chatId());
                ToolResultSpiller.SpillOutcome bounded =
                        spiller.boundForTask(lease.chatId(), lease.runId(), call.getToolName(), rawOutput);
                String storedRef = bounded.spilled() ? bounded.artifactRef() : bounded.inlinePayload();
                String receiptRef = bounded.sha256();
                transactions.executeWithoutResult(st -> taskMapper.recordToolCallReceipt(
                        call.getToolCallId(), "SUCCEEDED", receiptRef, storedRef, null));
                conversation.add(ToolExecutionResultMessage.from(execReq, bounded.inlinePayload()));
            } catch (RuntimeException ex) {
                transactions.executeWithoutResult(st -> taskMapper.recordToolCallReceipt(
                        call.getToolCallId(), "FAILED", null, null, "TOOL_EXECUTION_FAILED"));
                return finishTerminal(lease, RunState.FAILED, null, "TOOL_EXECUTION_FAILED", false, call.getStepNo());
            }
        }
        return null;
    }

    private TaskExecutionResult finishTerminal(
            RunLease lease,
            RunState terminalState,
            String resultJsonOrNull,
            String errorCode,
            boolean offerDelivery,
            int stepsExecuted) {
        String resultRef = null;
        String resultHash = null;
        if (resultJsonOrNull != null) {
            resultHash = PromptCompiler.sha256(resultJsonOrNull);
            resultRef = resultJsonOrNull.length() <= 200
                    ? resultJsonOrNull
                    : artifacts.writeUtf8(lease.chatId(), lease.runId(), resultJsonOrNull);
        }

        final String finalResultRef = resultRef;
        final String finalResultHash = resultHash;

        boolean committed = Boolean.TRUE.equals(transactions.execute(status -> {
            var res = runs.completeInsideTransaction(new RunRepository.CompleteRequest(
                    lease,
                    terminalState,
                    terminalState.name().toLowerCase(),
                    null,
                    finalResultRef,
                    errorCode,
                    "{}",
                    "{}",
                    properties.getEvents().getRetention(),
                    null,
                    null));
            if (!res.committed()) {
                return false;
            }
            if (offerDelivery && finalResultRef != null && finalResultHash != null) {
                deliveries.offerInsideTransaction(
                        res.run(), RunDeliveryService.DEST_TEXT, null, null, finalResultHash, finalResultRef);
            }
            return true;
        }));

        if (committed && offerDelivery) {
            deliveries.notifyAfterCommit();
        }
        return new TaskExecutionResult(terminalState, stepsExecuted, finalResultRef, errorCode, List.of());
    }

    private boolean isCancelled(RunLease lease, BooleanSupplier localCancel) {
        if (localCancel.getAsBoolean()) {
            return true;
        }
        return runs.find(lease.runId())
                .map(r -> r.getCancelRequestedAt() != null
                        || !Objects.equals(r.getTargetVersion(), lease.targetVersion())
                        || RunState.fromText(r.getState()).isTerminal())
                .orElse(true);
    }

    private String resolveArguments(RunLease lease, String argumentsRef) {
        if (argumentsRef == null || argumentsRef.isBlank()) {
            return "{}";
        }
        String trimmed = argumentsRef.trim();
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            return trimmed;
        }
        return artifacts.readUtf8(lease.chatId(), lease.runId(), trimmed);
    }

    private static final class StreamCancelledException extends RuntimeException {}
}
