package fun.freechat.service.chat.harness;

import fun.freechat.mapper.ChatHarnessGcMapper;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Bounded, index-backed garbage collector for FreeChat Harness tables (§15 / §16 / X01).
 *
 * <p>Operates strictly in small bounded batches inside short {@code READ_COMMITTED} transactions using
 * {@code idx_timestamp_run}, {@code idx_gc_delivery}, and {@code idx_gc_run}. Preserves {@code chat_run_quota}
 * usage ledgers and never deletes non-terminal runs ({@code gc_after IS NULL}).
 */
@Service
public class HarnessGarbageCollector {
    public static final int DEFAULT_BATCH_SIZE = 200;

    public record GcReport(int eventsDeleted, int deliveriesDeleted, int runsDeleted, int liveSessionsDeleted) {}

    private final ChatHarnessGcMapper gcMapper;
    private final HarnessProperties properties;
    private final TransactionTemplate transactions;
    private final Clock clock;

    @Autowired
    public HarnessGarbageCollector(
            ChatHarnessGcMapper gcMapper, HarnessProperties properties, PlatformTransactionManager transactionManager) {
        this(gcMapper, properties, transactionManager, Clock.systemUTC());
    }

    public HarnessGarbageCollector(
            ChatHarnessGcMapper gcMapper,
            HarnessProperties properties,
            PlatformTransactionManager transactionManager,
            Clock clock) {
        this.gcMapper = Objects.requireNonNull(gcMapper, "gcMapper is required");
        this.properties = Objects.requireNonNull(properties, "properties is required");
        this.transactions = new TransactionTemplate(Objects.requireNonNull(transactionManager));
        this.transactions.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.transactions.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    /** Executes one bounded index-backed GC pass across events, deliveries, and expired terminal runs. */
    public GcReport sweepOnce(int batchSize) {
        int limit = Math.max(1, batchSize);
        LocalDateTime nowUtc = LocalDateTime.ofInstant(clock.instant(), ZoneOffset.UTC);
        Duration eventRetention = properties.getEvents().getRetention() == null
                ? Duration.ofDays(7)
                : properties.getEvents().getRetention();
        LocalDateTime eventCutoff = nowUtc.minus(eventRetention);

        int eventsDeleted = sweepExpiredEvents(eventCutoff, limit);
        int deliveriesDeleted = sweepExpiredDeliveries(nowUtc, limit);
        int[] runCounts = sweepExpiredRuns(nowUtc, limit);
        return new GcReport(eventsDeleted, deliveriesDeleted, runCounts[0], runCounts[1]);
    }

    private int sweepExpiredEvents(LocalDateTime cutoff, int limit) {
        Integer deleted = transactions.execute(status -> gcMapper.deleteExpiredEventsBatch(cutoff, limit));
        return deleted == null ? 0 : deleted;
    }

    private int sweepExpiredDeliveries(LocalDateTime nowUtc, int limit) {
        Integer deleted = transactions.execute(status -> {
            List<String> ids = gcMapper.selectExpiredDeliveryIds(nowUtc, limit);
            if (ids == null || ids.isEmpty()) {
                return 0;
            }
            return gcMapper.deleteDeliveriesByIds(ids);
        });
        return deleted == null ? 0 : deleted;
    }

    private int[] sweepExpiredRuns(LocalDateTime nowUtc, int limit) {
        int[] result = transactions.execute(status -> {
            List<String> runIds = gcMapper.selectExpiredRunIds(nowUtc, limit);
            if (runIds == null || runIds.isEmpty()) {
                return new int[] {0, 0};
            }
            List<String> liveIds = gcMapper.selectLiveIdsByRunIds(runIds);
            if (liveIds != null && !liveIds.isEmpty()) {
                gcMapper.deleteLiveSegmentsByLiveIds(liveIds);
            }
            int liveDeleted = gcMapper.deleteLiveSessionsByRunIds(runIds);
            gcMapper.deleteToolCallsByRunIds(runIds);
            gcMapper.deleteAttemptsByRunIds(runIds);
            gcMapper.deleteEventsByRunIds(runIds);
            int runsDeleted = gcMapper.deleteExpiredRunsByIds(runIds, nowUtc);
            return new int[] {runsDeleted, liveDeleted};
        });
        return result == null ? new int[] {0, 0} : result;
    }
}
