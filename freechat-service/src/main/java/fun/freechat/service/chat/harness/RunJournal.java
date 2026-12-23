package fun.freechat.service.chat.harness;

import fun.freechat.mapper.ChatRunCoordinationMapper;
import fun.freechat.model.ChatRunEventRecord;
import fun.freechat.model.ChatRunRecord;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Durable coarse-grained lifecycle journal backed by {@code chat_run_event}.
 * High-frequency streaming deltas are intentionally excluded from this table.
 */
@Repository
public class RunJournal {
    public static final int MAX_PAYLOAD_BYTES = 64 * 1024;
    public static final int CURRENT_SCHEMA_VERSION = 1;

    private final ChatRunCoordinationMapper mapper;
    private final TransactionTemplate transactions;

    @Autowired
    public RunJournal(ChatRunCoordinationMapper mapper, PlatformTransactionManager transactionManager) {
        this.mapper = Objects.requireNonNull(mapper);
        this.transactions = new TransactionTemplate(Objects.requireNonNull(transactionManager));
        this.transactions.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.transactions.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    }

    public ChatRunEventRecord append(
            String runId, String eventKey, String eventType, RunEventVisibility visibility, String payloadJson) {
        return transactions.execute(
                status -> appendInsideTransaction(runId, eventKey, eventType, visibility, payloadJson));
    }

    /**
     * Appends an idempotent lifecycle checkpoint inside the caller's existing SQL transaction.
     * Caller should hold the {@code chat_run} row lock (or this method will acquire it) so sequence
     * numbers remain strictly monotonic without gaps on the same run.
     */
    public ChatRunEventRecord appendInsideTransaction(
            String runId, String eventKey, String eventType, RunEventVisibility visibility, String payloadJson) {
        Objects.requireNonNull(runId, "runId is required");
        Objects.requireNonNull(eventKey, "eventKey is required");
        Objects.requireNonNull(eventType, "eventType is required");
        RunEventVisibility effectiveVisibility = visibility == null ? RunEventVisibility.PUBLIC : visibility;
        String body = (payloadJson == null || payloadJson.isBlank()) ? "{}" : payloadJson;
        if (body.getBytes(StandardCharsets.UTF_8).length > MAX_PAYLOAD_BYTES) {
            throw new IllegalArgumentException("Run event payload exceeds 64 KiB limit");
        }

        ChatRunRecord run = mapper.lockRun(runId)
                .orElseThrow(() -> new IllegalStateException("Cannot append event for missing run: " + runId));
        var existing = mapper.findEventByKey(runId, eventKey);
        if (existing.isPresent()) {
            return existing.get();
        }

        long nextSeq = (run.getLastSeq() == null ? 0L : run.getLastSeq()) + 1L;
        LocalDateTime now = mapper.databaseNow();
        ChatRunEventRecord record = new ChatRunEventRecord()
                .withRunId(runId)
                .withSeq(nextSeq)
                .withEventKey(eventKey)
                .withEventType(eventType)
                .withSchemaVersion(CURRENT_SCHEMA_VERSION)
                .withVisibility(effectiveVisibility.text())
                .withPayload(body)
                .withTimestamp(now)
                .withGmtCreate(now)
                .withGmtModified(now);

        int inserted = mapper.insertEventIgnore(record);
        if (inserted == 1) {
            mapper.advanceRunLastSeq(runId, nextSeq);
            return record;
        }
        return mapper.findEventByKey(runId, eventKey)
                .orElseThrow(() -> new IllegalStateException("Failed to persist or reload event " + eventKey));
    }

    public List<ChatRunEventRecord> listAfterSeq(
            String runId, long afterSeq, RunEventVisibility visibilityOrNull, int limit) {
        int boundedLimit = Math.max(1, Math.min(limit, 500));
        if (visibilityOrNull == null) {
            return mapper.listEventsAfterSeq(runId, afterSeq, boundedLimit);
        }
        return mapper.listVisibleEventsAfterSeq(runId, visibilityOrNull.text(), afterSeq, boundedLimit);
    }

    public long countByRun(String runId) {
        return mapper.countEventsByRun(runId);
    }
}
