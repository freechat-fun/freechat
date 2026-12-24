package fun.freechat.service.chat.harness;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Component;

/**
 * Low-cardinality observability metrics for FreeChat Harness (§15).
 *
 * <p>Strictly forbids high-cardinality labels ({@code userId}, {@code chatId}, {@code runId}, {@code liveId}) to
 * protect Prometheus/Micrometer time-series budgets. Optionally delegates to a {@link BackendRecorder} wired with
 * Micrometer {@code MeterRegistry} in {@code freechat-start}.
 */
@Component
public class HarnessMetrics {
    public static final Set<String> FORBIDDEN_LABELS =
            Set.of("userId", "chatId", "runId", "liveId", "user_id", "chat_id", "run_id", "live_id");

    public interface BackendRecorder {
        void increment(String metricName, double amount, Map<String, String> tags);

        void recordTimer(String metricName, Duration duration, Map<String, String> tags);

        void recordDistribution(String metricName, double value, Map<String, String> tags);
    }

    private volatile BackendRecorder backend;
    private final ConcurrentHashMap<String, AtomicLong> counters = new ConcurrentHashMap<>();
    private final AtomicLong totalPromptInputTokens = new AtomicLong();
    private final AtomicLong totalCachedInputTokens = new AtomicLong();

    public void setBackend(BackendRecorder backend) {
        this.backend = backend;
    }

    public void recordStageLatency(String stage, String driver, Duration duration) {
        Objects.requireNonNull(stage, "stage is required");
        Objects.requireNonNull(duration, "duration is required");
        Map<String, String> tags = validateTags(Map.of("stage", stage, "driver", driver == null ? "unknown" : driver));
        counter("stage." + stage + ".count").incrementAndGet();
        BackendRecorder b = backend;
        if (b != null) {
            b.recordTimer("freechat.harness.stage.latency", duration, tags);
        }
    }

    public void recordPromptCacheUsage(String cacheMode, long totalInputTokens, long cachedInputTokens) {
        if (totalInputTokens < 0 || cachedInputTokens < 0) {
            return;
        }
        long boundedCached = Math.min(totalInputTokens, cachedInputTokens);
        totalPromptInputTokens.addAndGet(totalInputTokens);
        totalCachedInputTokens.addAndGet(boundedCached);
        Map<String, String> tags = validateTags(Map.of("cacheMode", cacheMode == null ? "AUTO" : cacheMode));
        BackendRecorder b = backend;
        if (b != null) {
            b.increment("freechat.harness.prompt.input_tokens", totalInputTokens, tags);
            b.increment("freechat.harness.prompt.cached_tokens", boundedCached, tags);
        }
    }

    public double promptCacheHitRatio() {
        long total = totalPromptInputTokens.get();
        if (total <= 0) {
            return 0.0d;
        }
        return (double) totalCachedInputTokens.get() / (double) total;
    }

    public void recordWakeupLatency(String source, Duration latency) {
        Map<String, String> tags = validateTags(Map.of("source", source == null ? "unknown" : source));
        counter("wakeup.count").incrementAndGet();
        BackendRecorder b = backend;
        if (b != null && latency != null) {
            b.recordTimer("freechat.harness.wakeup.latency", latency, tags);
        }
    }

    public void recordUnknownAction(String driver) {
        Map<String, String> tags = validateTags(Map.of("driver", driver == null ? "unknown" : driver));
        counter("unknown.actions").incrementAndGet();
        BackendRecorder b = backend;
        if (b != null) {
            b.increment("freechat.harness.unknown_actions", 1.0d, tags);
        }
    }

    public void recordLiveClose(String state, String billingMode, double durationSeconds) {
        Map<String, String> tags = validateTags(Map.of(
                "state", state == null ? "unknown" : state,
                "billingMode", billingMode == null ? "unknown" : billingMode));
        counter("live.close." + tags.get("state")).incrementAndGet();
        BackendRecorder b = backend;
        if (b != null) {
            b.increment("freechat.harness.live.close", 1.0d, tags);
            b.recordDistribution("freechat.harness.live.duration_seconds", Math.max(0.0d, durationSeconds), tags);
        }
    }

    public void recordQuotaDrift(String domain, double reservedMinusReported) {
        Map<String, String> tags = validateTags(Map.of("domain", domain == null ? "text" : domain));
        BackendRecorder b = backend;
        if (b != null) {
            b.recordDistribution("freechat.harness.quota.drift", reservedMinusReported, tags);
        }
    }

    public long counterValue(String name) {
        AtomicLong val = counters.get(name);
        return val == null ? 0L : val.get();
    }

    public static Map<String, String> validateTags(Map<String, String> tags) {
        if (tags == null || tags.isEmpty()) {
            return Map.of();
        }
        for (String key : tags.keySet()) {
            if (FORBIDDEN_LABELS.contains(key)) {
                throw new IllegalArgumentException("High-cardinality metric label is forbidden: " + key);
            }
        }
        return tags;
    }

    private AtomicLong counter(String key) {
        return counters.computeIfAbsent(key, ignored -> new AtomicLong());
    }
}
