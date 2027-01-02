package fun.freechat.service.chat.harness;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

/**
 * In-memory streaming delta coalescer (§12): batches high-frequency {@code message.delta} and
 * {@code reasoning.delta} tokens by elapsed interval (default 80ms) or byte threshold (default 2 KiB)
 * before publishing to Redis Stream/PubSub, with zero MySQL writes.
 */
public final class DeltaCoalescer {
    private final String runId;
    private final String chatId;
    private final String driver;
    private final long targetVersion;
    private final long coalesceNanos;
    private final int maxBytes;
    private final Consumer<RunEventEnvelope> emitter;
    private final AtomicLong deltaSeq = new AtomicLong();

    private String pendingEventType;
    private final StringBuilder buffer = new StringBuilder();
    private int bufferedBytes;
    private long windowStartNanos;

    public DeltaCoalescer(
            String runId,
            String chatId,
            String driver,
            long targetVersion,
            Duration coalesceInterval,
            int maxBytes,
            Consumer<RunEventEnvelope> emitter) {
        this.runId = Objects.requireNonNull(runId, "runId is required");
        this.chatId = Objects.requireNonNull(chatId, "chatId is required");
        this.driver = Objects.requireNonNull(driver, "driver is required");
        this.targetVersion = targetVersion;
        Duration interval = coalesceInterval == null ? Duration.ofMillis(80) : coalesceInterval;
        this.coalesceNanos = Math.max(0L, interval.toNanos());
        this.maxBytes = Math.max(64, maxBytes);
        this.emitter = Objects.requireNonNull(emitter, "emitter is required");
    }

    public synchronized void append(String eventType, String chunk) {
        if (chunk == null || chunk.isEmpty()) {
            return;
        }
        if (pendingEventType != null && !pendingEventType.equals(eventType)) {
            flushLocked();
        }
        if (pendingEventType == null) {
            pendingEventType = eventType;
            windowStartNanos = System.nanoTime();
        }
        buffer.append(chunk);
        bufferedBytes += chunk.getBytes(StandardCharsets.UTF_8).length;
        long elapsed = System.nanoTime() - windowStartNanos;
        if (bufferedBytes >= maxBytes || elapsed >= coalesceNanos) {
            flushLocked();
        }
    }

    public synchronized void flush() {
        flushLocked();
    }

    public synchronized void emitReplacement(String content) {
        flushLocked();
        long seq = deltaSeq.incrementAndGet();
        emitter.accept(RunEventEnvelope.ephemeralReplacement(runId, chatId, driver, targetVersion, seq, content));
    }

    private void flushLocked() {
        if (pendingEventType == null || buffer.isEmpty()) {
            pendingEventType = null;
            bufferedBytes = 0;
            return;
        }
        long seq = deltaSeq.incrementAndGet();
        RunEventEnvelope envelope = RunEventEnvelope.ephemeralDelta(
                runId, chatId, driver, targetVersion, pendingEventType, seq, buffer.toString());
        buffer.setLength(0);
        bufferedBytes = 0;
        pendingEventType = null;
        emitter.accept(envelope);
    }
}
