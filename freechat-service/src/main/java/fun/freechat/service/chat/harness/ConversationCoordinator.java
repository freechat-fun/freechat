package fun.freechat.service.chat.harness;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ChatMessageSerializer;
import fun.freechat.model.ChatRunEventRecord;
import fun.freechat.model.ChatRunRecord;
import fun.freechat.model.ChatRunScope;
import fun.freechat.service.chat.ChatRunHandle;
import fun.freechat.service.chat.ChatService;
import fun.freechat.service.chat.prompt.PromptCompiler;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

/**
 * Coordinates durable foreground runs across admission (TX1), asynchronous execution, tiered event
 * publication (MySQL lifecycle checkpoints + Redis Stream/PubSub ephemeral deltas), cooperative cancel,
 * and cross-node zero-DB-polling replay+tail subscriptions (§12).
 */
@Service
@Slf4j
public class ConversationCoordinator {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    public record TrustedChatScope(String chatId, String userId, String characterUid, String backendId) {
        public TrustedChatScope {
            Objects.requireNonNull(chatId, "chatId is required");
            Objects.requireNonNull(userId, "userId is required");
            Objects.requireNonNull(characterUid, "characterUid is required");
            Objects.requireNonNull(backendId, "backendId is required");
        }
    }

    public record RunSnapshot(
            String runId,
            String chatId,
            long generation,
            String driver,
            String state,
            String phase,
            long targetVersion,
            long lastSeq,
            Long resultMessageId,
            String errorCode,
            boolean streamBufferUnavailable,
            LocalDateTime completedAt) {
        public static RunSnapshot from(ChatRunRecord run, boolean streamBufferUnavailable) {
            return new RunSnapshot(
                    run.getRunId(),
                    run.getChatId(),
                    run.getGeneration(),
                    run.getDriver(),
                    run.getState(),
                    run.getPhase(),
                    run.getTargetVersion() == null ? 1L : run.getTargetVersion(),
                    run.getLastSeq() == null ? 0L : run.getLastSeq(),
                    run.getResultMessageId(),
                    run.getErrorCode(),
                    streamBufferUnavailable,
                    run.getCompletedAt());
        }
    }

    private final RunRepository runs;
    private final RunScopeRepository scopes;
    private final RunJournal journal;
    private final RunEventBus eventBus;
    private final ChatService chatService;
    private final HarnessProperties properties;
    private final Map<String, Runnable> activeCancellers = new ConcurrentHashMap<>();

    @Autowired
    public ConversationCoordinator(
            RunRepository runs,
            RunScopeRepository scopes,
            RunJournal journal,
            RunEventBus eventBus,
            @Autowired(required = false) ChatService chatService,
            @Autowired(required = false) HarnessProperties properties) {
        this.runs = Objects.requireNonNull(runs);
        this.scopes = Objects.requireNonNull(scopes);
        this.journal = Objects.requireNonNull(journal);
        this.eventBus = Objects.requireNonNull(eventBus);
        this.chatService = chatService;
        this.properties = properties == null ? new HarnessProperties() : properties;
    }

    /**
     * Admits a durable foreground run (TX1) and schedules asynchronous execution on the chat FIFO queue
     * when newly created. Duplicate {@code clientRequestId} with identical payload returns the existing run.
     */
    public RunRepository.AdmitResult admitForeground(
            TrustedChatScope scope, String clientRequestId, ChatMessage message, String context) {
        Objects.requireNonNull(scope, "scope is required");
        Objects.requireNonNull(clientRequestId, "clientRequestId is required");
        Objects.requireNonNull(message, "message is required");

        String canonicalPayload =
                ChatMessageSerializer.messageToJson(message) + "\n" + (context == null ? "" : context);
        String requestHash = PromptCompiler.sha256(canonicalPayload);
        String budgetLimitsJson = "{\"maxToolRounds\":"
                + properties.getForeground().getMaxToolRounds()
                + ",\"maxDispatches\":"
                + properties.getForeground().getMaxDispatches()
                + "}";

        RunRepository.AdmitResult result = runs.admit(new RunRepository.AdmitRequest(
                scope.chatId(),
                scope.userId(),
                scope.characterUid(),
                scope.backendId(),
                DriverKind.FOREGROUND,
                null,
                clientRequestId,
                requestHash,
                null,
                null,
                null,
                null,
                properties.getForeground().getDeadline(),
                "{}",
                budgetLimitsJson));

        if (result.created()) {
            ChatRunRecord run = result.run();
            publishLatestDurableEvent(run, RunRepository.EVENT_ADMISSION);
            if (chatService != null) {
                dispatchForegroundAsync(run, message, context);
            }
        }
        return result;
    }

    public RunSnapshot getSnapshot(String chatId, String userId, String runId) {
        ChatRunRecord run = authorizeRunAccess(chatId, userId, runId);
        return RunSnapshot.from(run, !eventBus.isStreamBufferAvailable());
    }

    public RunSnapshot cancelRun(String chatId, String userId, String runId, long expectedTargetVersion) {
        authorizeRunAccess(chatId, userId, runId);
        ChatRunRecord updated = runs.requestCancel(
                        runId, expectedTargetVersion, properties.getEvents().getRetention())
                .orElseThrow(() -> new RunNotFoundException("RUN_NOT_FOUND", "Run not found"));

        if (RunState.CANCELLED.name().equals(updated.getState())) {
            publishLatestDurableEvent(updated, RunRepository.EVENT_TERMINAL);
        } else {
            publishLatestDurableEvent(updated, RunRepository.EVENT_CANCEL_REQUESTED + ":" + expectedTargetVersion);
        }

        Runnable canceller = activeCancellers.get(runId);
        if (canceller != null) {
            try {
                canceller.run();
            } catch (RuntimeException ignored) {
                // Cooperative cancel best-effort.
            }
        }
        return RunSnapshot.from(updated, !eventBus.isStreamBufferAvailable());
    }

    /**
     * Subscribes to a run's v2 event stream with cross-node replay + zero-DB-polling tail (§12).
     * Closing the returned handle disconnects ONLY this subscriber and NEVER cancels the underlying run (E03).
     */
    public AutoCloseable replayAndTail(
            String chatId,
            String userId,
            String runId,
            long afterSeq,
            Consumer<RunEventEnvelope> sink,
            Runnable onComplete) {
        Objects.requireNonNull(sink, "sink is required");
        Objects.requireNonNull(onComplete, "onComplete is required");
        ChatRunRecord initialRun = authorizeRunAccess(chatId, userId, runId);

        final Object lock = new Object();
        final AtomicBoolean closed = new AtomicBoolean(false);
        final AtomicBoolean catchUpDone = new AtomicBoolean(false);
        final List<RunEventEnvelope> preCatchUpBuffer = new ArrayList<>();
        final Set<String> deliveredKeys = new HashSet<>();
        final AtomicReference<AutoCloseable> subscriptionRef = new AtomicReference<>();

        Runnable closeAll = () -> {
            if (!closed.compareAndSet(false, true)) {
                return;
            }
            AutoCloseable sub = subscriptionRef.getAndSet(null);
            if (sub != null) {
                try {
                    sub.close();
                } catch (Exception ignored) {
                    // Best-effort cleanup.
                }
            }
            onComplete.run();
        };

        Consumer<RunEventEnvelope> deliverOne = envelope -> {
            if (closed.get()) {
                return;
            }
            String dedupKey = (envelope.durable() ? "L:" : "D:") + envelope.seq();
            if (!deliveredKeys.add(dedupKey)) {
                return;
            }
            try {
                sink.accept(envelope);
            } catch (RuntimeException ex) {
                // Slow/disconnected subscriber closes ONLY its own SSE subscription (E03).
                closeAll.run();
                return;
            }
            if (envelope.isTerminal()) {
                closeAll.run();
            }
        };

        // 1) Subscribe to Redis/local notify BEFORE reading MySQL catch-up (zero race gap).
        AutoCloseable sub = eventBus.subscribe(runId, envelope -> {
            synchronized (lock) {
                if (closed.get()) {
                    return;
                }
                if (!catchUpDone.get()) {
                    if (preCatchUpBuffer.size() < 1024) {
                        preCatchUpBuffer.add(envelope);
                    }
                    return;
                }
                deliverOne.accept(envelope);
            }
        });
        subscriptionRef.set(sub);

        // 2) Single MySQL catch-up read: durable lifecycle events with seq > afterSeq.
        ChatRunRecord currentRun = runs.find(runId).orElse(initialRun);
        List<ChatRunEventRecord> durableEvents =
                journal.listAfterSeq(runId, Math.max(0L, afterSeq), RunEventVisibility.PUBLIC, 500);

        synchronized (lock) {
            if (closed.get()) {
                return closeAll::run;
            }
            for (ChatRunEventRecord record : durableEvents) {
                deliverOne.accept(RunEventEnvelope.fromDurableRecord(currentRun, record));
                if (closed.get()) {
                    return closeAll::run;
                }
            }

            if (RunState.fromText(currentRun.getState()).isTerminal()) {
                closeAll.run();
                return closeAll::run;
            }

            // 3) Mid-flight catch-up from Redis Stream for ephemeral deltas (zero MySQL writes/reads).
            RunEventBus.StreamReadResult streamRead = eventBus.readStreamDeltas(runId);
            for (RunEventEnvelope delta : streamRead.deltas()) {
                deliverOne.accept(delta);
                if (closed.get()) {
                    return closeAll::run;
                }
            }

            // 4) Drain notifications buffered while catch-up ran, then switch to live push tail.
            for (RunEventEnvelope buffered : preCatchUpBuffer) {
                deliverOne.accept(buffered);
                if (closed.get()) {
                    return closeAll::run;
                }
            }
            preCatchUpBuffer.clear();
            catchUpDone.set(true);
        }

        return closeAll::run;
    }

    private void dispatchForegroundAsync(ChatRunRecord admitted, ChatMessage message, String context) {
        String runId = admitted.getRunId();
        String chatId = admitted.getChatId();
        long targetVersion = admitted.getTargetVersion() == null ? 1L : admitted.getTargetVersion();
        DeltaCoalescer coalescer = eventBus.newDeltaCoalescer(runId, chatId, admitted.getDriver(), targetVersion);
        AtomicReference<RunLease> leaseRef = new AtomicReference<>();
        AtomicBoolean settled = new AtomicBoolean(false);

        // Claim execution ownership BEFORE invoking chatService.startRun so cancelled, superseded,
        // or post-clear runs never execute or write history/emotion state.
        var claimed = runs.claim(runId, properties.getLease(), "running", null, null, null, null);
        if (claimed.isEmpty()) {
            log.info("Skipping foreground dispatch for run {} (chat {}): execution claim not acquired", runId, chatId);
            return;
        }
        var acquired = claimed.get();
        RunLease acquiredLease = acquired.lease();
        leaseRef.set(acquiredLease);
        eventBus.publishLifecycle(RunEventEnvelope.fromDurableRecord(acquired.run(), acquired.event()));

        // Unified queue-entry fence: re-verified inside the serialized chat queue worker BEFORE
        // opening memory, preparing emotion, or writing user input so any lease expiry, reclaim,
        // cancellation, or clear/rollback/delete between claim and worker start immediately aborts
        // execution with zero side effects.
        Runnable executionFence = () -> {
            RunLease activeLease = leaseRef.get();
            if (activeLease == null || !runs.isLeaseActive(activeLease)) {
                throw new java.util.concurrent.CancellationException(
                        "Execution lease is no longer active or has expired");
            }
        };

        try {
            ChatRunHandle handle = chatService.startRun(
                    chatId,
                    message,
                    context,
                    legacyEvent -> {
                        String eventType = legacyEvent.event();
                        Map<String, Object> data = legacyEvent.data();
                        switch (eventType) {
                            case "run.started" -> {
                                // Execution lease was already claimed and published prior to dispatch.
                            }
                            case "message.delta" -> coalescer.append("message.delta", stringVal(data.get("delta")));
                            case "reasoning.delta" -> coalescer.append("reasoning.delta", stringVal(data.get("delta")));
                            case "message.replaced" -> {
                                String replacement = stringVal(data.get("content"));
                                if (replacement != null) {
                                    coalescer.emitReplacement(replacement);
                                }
                            }
                            case "tool.started" -> {
                                coalescer.flush();
                                String tool = stringVal(data.get("tool"));
                                String toolCallId = firstNonBlank(
                                        stringVal(data.get("toolCallId")),
                                        stringVal(data.get("tool_call_id")),
                                        UUID.randomUUID().toString());
                                appendAndPublishToolEvent(
                                        runId,
                                        "tool:" + toolCallId + ":started",
                                        "tool.started",
                                        tool,
                                        toolCallId,
                                        null);
                            }
                            case "tool.completed" -> {
                                String tool = stringVal(data.get("tool"));
                                String toolCallId = firstNonBlank(
                                        stringVal(data.get("toolCallId")),
                                        stringVal(data.get("tool_call_id")),
                                        UUID.randomUUID().toString());
                                appendAndPublishToolEvent(
                                        runId,
                                        "tool:" + toolCallId + ":completed",
                                        "tool.completed",
                                        tool,
                                        toolCallId,
                                        data.get("error"));
                            }
                            case "run.completed" -> {
                                coalescer.flush();
                                Long messageId = data.get("messageId") instanceof Number n ? n.longValue() : null;
                                finishRun(runId, chatId, leaseRef.get(), RunState.SUCCEEDED, messageId, null, settled);
                            }
                            case "run.failed" -> {
                                coalescer.flush();
                                String code = firstNonBlank(stringVal(data.get("errorCode")), "RUN_FAILED");
                                finishRun(runId, chatId, leaseRef.get(), RunState.FAILED, null, code, settled);
                            }
                            case "run.cancelled" -> {
                                coalescer.flush();
                                finishRun(
                                        runId, chatId, leaseRef.get(), RunState.CANCELLED, null, "CANCELLED", settled);
                            }
                            default -> {
                                // Other legacy intermediate status events are optional for v2 durable stream.
                            }
                        }
                    },
                    executionFence);
            activeCancellers.put(runId, handle::cancel);
        } catch (RuntimeException ex) {
            log.error("Failed to dispatch foreground run {}", runId, ex);
            if (leaseRef.get() != null) {
                finishRun(runId, chatId, leaseRef.get(), RunState.FAILED, null, "SUBMIT_FAILED", settled);
            } else if (runs.failQueuedAfterSubmitFailure(
                    runId, "SUBMIT_FAILED", properties.getEvents().getRetention())) {
                runs.find(runId).ifPresent(r -> publishLatestDurableEvent(r, RunRepository.EVENT_TERMINAL));
            }
        }
    }

    private void appendAndPublishToolEvent(
            String runId, String eventKey, String eventType, String tool, String toolCallId, Object error) {
        try {
            var payload = MAPPER.createObjectNode();
            payload.put("tool", tool == null ? "" : tool);
            payload.put("tool_call_id", toolCallId == null ? "" : toolCallId);
            if (error != null) {
                payload.put("error", true);
            }
            ChatRunEventRecord record =
                    journal.append(runId, eventKey, eventType, RunEventVisibility.PUBLIC, payload.toString());
            runs.find(runId).ifPresent(r -> eventBus.publishLifecycle(RunEventEnvelope.fromDurableRecord(r, record)));
        } catch (RuntimeException ex) {
            log.warn("Failed to journal tool event {} for run {}", eventKey, runId, ex);
        }
    }

    private void finishRun(
            String runId,
            String chatId,
            RunLease lease,
            RunState terminalState,
            Long resultMessageId,
            String errorCode,
            AtomicBoolean settled) {
        if (!settled.compareAndSet(false, true)) {
            return;
        }
        try {
            RunLease activeLease = lease;
            if (activeLease == null) {
                var claimed = runs.claim(runId, properties.getLease(), "finalizing", null, null, null, null);
                if (claimed.isPresent()) {
                    activeLease = claimed.get().lease();
                }
            }
            if (activeLease != null) {
                var payload = MAPPER.createObjectNode();
                payload.put("state", terminalState.name());
                if (resultMessageId != null) {
                    payload.put("result_message_id", resultMessageId);
                }
                if (errorCode != null) {
                    payload.put("error_code", errorCode);
                }
                var completed = runs.complete(new RunRepository.CompleteRequest(
                        activeLease,
                        terminalState,
                        terminalState.name().toLowerCase(),
                        resultMessageId,
                        null,
                        errorCode,
                        "{}",
                        "{}",
                        properties.getEvents().getRetention(),
                        null,
                        payload.toString()));
                if (completed.committed() && completed.event() != null) {
                    eventBus.publishLifecycle(RunEventEnvelope.fromDurableRecord(completed.run(), completed.event()));
                }
            }
        } finally {
            activeCancellers.remove(runId);
            scopes.releaseActiveRun(chatId, runId);
        }
    }

    private ChatRunRecord authorizeRunAccess(String chatId, String userId, String runId) {
        ChatRunRecord run =
                runs.find(runId).orElseThrow(() -> new RunNotFoundException("RUN_NOT_FOUND", "Run not found"));
        if (!Objects.equals(chatId, run.getChatId()) || !Objects.equals(userId, run.getUserId())) {
            throw new RunForbiddenException("RUN_ACCESS_DENIED", "Access denied to chat run");
        }
        ChatRunScope scope = scopes.find(chatId)
                .orElseThrow(() -> new RunGoneException("RUN_SCOPE_STALE", "Chat run scope unavailable"));
        if (!RunScopeRepository.STATUS_ACTIVE.equals(scope.getStatus())
                || !Objects.equals(scope.getGeneration(), run.getGeneration())) {
            throw new RunGoneException("RUN_SCOPE_STALE", "Chat run belongs to a cleared or deleted generation");
        }
        return run;
    }

    private static String stringVal(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v;
            }
        }
        return "";
    }

    private void publishLatestDurableEvent(ChatRunRecord run, String eventKey) {
        List<ChatRunEventRecord> events = journal.listAfterSeq(run.getRunId(), 0L, null, 20);
        for (int i = events.size() - 1; i >= 0; i--) {
            ChatRunEventRecord record = events.get(i);
            if (eventKey.equals(record.getEventKey())) {
                eventBus.publishLifecycle(RunEventEnvelope.fromDurableRecord(run, record));
                return;
            }
        }
    }
}
