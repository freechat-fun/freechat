package fun.freechat.service.chat.harness;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RStream;
import org.redisson.api.RTopic;
import org.redisson.api.RedissonClient;
import org.redisson.api.stream.StreamAddArgs;
import org.redisson.api.stream.StreamMessageId;
import org.redisson.client.codec.StringCodec;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Tiered run event bus (§12):
 * <ul>
 *   <li>Ephemeral streaming deltas ({@code durable=false}) write ONLY to Redis Stream
 *       ({@code freechat:run:stream:<runId>}, {@code MAXLEN ~ 512}, TTL 10m) and Redis Pub/Sub
 *       ({@code freechat:run:notify:<runId>}), with ZERO MySQL writes.</li>
 *   <li>Durable lifecycle checkpoints ({@code durable=true}) are persisted once in {@code chat_run_event}
 *       and broadcast post-commit to {@code freechat:run:notify:<runId>} so cross-node SSE tailing
 *       performs ZERO MySQL polling.</li>
 *   <li>If Redis is unavailable, gracefully degrades to local subscribers / durable lifecycle catch-up
 *       and NEVER falls back to writing high-frequency deltas into MySQL (E05).</li>
 * </ul>
 */
@Service
@Slf4j
public class RunEventBus {
    public static final String STREAM_KEY_PREFIX = "freechat:run:stream:";
    public static final String NOTIFY_TOPIC_PREFIX = "freechat:run:notify:";
    private static final String FIELD_ENVELOPE = "e";

    public record StreamReadResult(List<RunEventEnvelope> deltas, boolean streamBufferUnavailable) {}

    private final RedissonClient redisson;
    private final HarnessProperties properties;
    private final Map<String, CopyOnWriteArrayList<Consumer<RunEventEnvelope>>> localSubscribers =
            new ConcurrentHashMap<>();
    private final AtomicBoolean degraded = new AtomicBoolean(false);

    @Autowired
    public RunEventBus(
            @Autowired(required = false) RedissonClient redisson,
            @Autowired(required = false) HarnessProperties properties) {
        this.redisson = redisson;
        this.properties = properties == null ? new HarnessProperties() : properties;
    }

    public boolean isStreamBufferAvailable() {
        return redisson != null && !degraded.get();
    }

    public static String streamKey(String runId) {
        return STREAM_KEY_PREFIX + runId;
    }

    public static String notifyTopic(String runId) {
        return NOTIFY_TOPIC_PREFIX + runId;
    }

    /**
     * Broadcasts a post-commit durable lifecycle event to cross-node subscribers via Redis Pub/Sub
     * (and local subscribers if Redis is unavailable).
     */
    public void publishLifecycle(RunEventEnvelope envelope) {
        Objects.requireNonNull(envelope, "envelope is required");
        String json = envelope.toJson();
        if (!publishToRedisTopic(envelope.runId(), json)) {
            deliverLocal(envelope.runId(), envelope);
        }
    }

    /**
     * Publishes a coalesced ephemeral delta ({@code message.delta} / {@code reasoning.delta}) to Redis Stream
     * and Redis Pub/Sub. Never writes to MySQL, even if Redis is unavailable (E05).
     */
    public void publishDelta(RunEventEnvelope envelope) {
        Objects.requireNonNull(envelope, "envelope is required");
        String json = envelope.toJson();
        if (redisson == null) {
            degraded.set(true);
            deliverLocal(envelope.runId(), envelope);
            return;
        }
        try {
            RStream<String, String> stream = redisson.getStream(streamKey(envelope.runId()), StringCodec.INSTANCE);
            int maxLen = Math.max(16, properties.getEvents().getRedisStreamMaxLen());
            stream.add(StreamAddArgs.entry(FIELD_ENVELOPE, json)
                    .trimNonStrict()
                    .maxLen(maxLen)
                    .noLimit());
            Duration ttl = properties.getEvents().getRedisStreamTtl();
            if (ttl != null && !ttl.isZero() && !ttl.isNegative()) {
                stream.expire(ttl);
            }
            RTopic topic = redisson.getTopic(notifyTopic(envelope.runId()), StringCodec.INSTANCE);
            topic.publish(json);
            degraded.set(false);
        } catch (RuntimeException ex) {
            degraded.set(true);
            log.warn(
                    "Redis run event stream unavailable for run {}; degrading without MySQL delta writes",
                    envelope.runId());
            deliverLocal(envelope.runId(), envelope);
        }
    }

    /**
     * Reads buffered ephemeral deltas from Redis Stream for a mid-flight reconnect catch-up.
     * Returns {@code streamBufferUnavailable=true} when Redis cannot be reached.
     */
    public StreamReadResult readStreamDeltas(String runId) {
        Objects.requireNonNull(runId, "runId is required");
        if (redisson == null) {
            degraded.set(true);
            return new StreamReadResult(List.of(), true);
        }
        try {
            RStream<String, String> stream = redisson.getStream(streamKey(runId), StringCodec.INSTANCE);
            int maxLen = Math.max(16, properties.getEvents().getRedisStreamMaxLen());
            Map<StreamMessageId, Map<String, String>> entries =
                    stream.range(maxLen, StreamMessageId.MIN, StreamMessageId.MAX);
            degraded.set(false);
            if (entries == null || entries.isEmpty()) {
                return new StreamReadResult(List.of(), false);
            }
            List<RunEventEnvelope> result = new ArrayList<>(entries.size());
            for (Map<String, String> fields : entries.values()) {
                String raw = fields.get(FIELD_ENVELOPE);
                if (raw != null && !raw.isBlank()) {
                    try {
                        result.add(RunEventEnvelope.fromJson(raw));
                    } catch (IllegalArgumentException ignored) {
                        // Skip malformed frames cleanly.
                    }
                }
            }
            return new StreamReadResult(Collections.unmodifiableList(result), false);
        } catch (RuntimeException ex) {
            degraded.set(true);
            log.warn("Redis run stream catch-up unavailable for run {}", runId);
            return new StreamReadResult(List.of(), true);
        }
    }

    /**
     * Subscribes to live notifications for {@code runId}. Must be called BEFORE reading the MySQL
     * catch-up snapshot so zero events are lost between durable catch-up and live tail.
     */
    public AutoCloseable subscribe(String runId, Consumer<RunEventEnvelope> listener) {
        Objects.requireNonNull(runId, "runId is required");
        Objects.requireNonNull(listener, "listener is required");
        CopyOnWriteArrayList<Consumer<RunEventEnvelope>> locals =
                localSubscribers.computeIfAbsent(runId, ignored -> new CopyOnWriteArrayList<>());
        locals.add(listener);

        RTopic topic = null;
        Integer redisListenerId = null;
        if (redisson != null) {
            try {
                topic = redisson.getTopic(notifyTopic(runId), StringCodec.INSTANCE);
                redisListenerId = topic.addListener(String.class, (channel, raw) -> {
                    if (raw == null || raw.isBlank()) {
                        return;
                    }
                    try {
                        listener.accept(RunEventEnvelope.fromJson(raw));
                    } catch (RuntimeException ignored) {
                        // Listener error or malformed payload must not crash Redisson dispatch thread.
                    }
                });
                degraded.set(false);
            } catch (RuntimeException ex) {
                degraded.set(true);
                log.warn(
                        "Redis Pub/Sub subscription unavailable for run {}; falling back to local notifications",
                        runId);
            }
        }

        final RTopic finalTopic = topic;
        final Integer finalListenerId = redisListenerId;
        final AtomicBoolean closed = new AtomicBoolean(false);
        return () -> {
            if (!closed.compareAndSet(false, true)) {
                return;
            }
            locals.remove(listener);
            if (locals.isEmpty()) {
                localSubscribers.remove(runId, locals);
            }
            if (finalTopic != null && finalListenerId != null) {
                try {
                    finalTopic.removeListener(finalListenerId);
                } catch (RuntimeException ignored) {
                    // Best-effort unsubscribe.
                }
            }
        };
    }

    public DeltaCoalescer newDeltaCoalescer(String runId, String chatId, String driver, long targetVersion) {
        return new DeltaCoalescer(
                runId,
                chatId,
                driver,
                targetVersion,
                properties.getEvents().getDeltaCoalesceInterval(),
                properties.getEvents().getDeltaCoalesceBytes(),
                this::publishDelta);
    }

    private boolean publishToRedisTopic(String runId, String json) {
        if (redisson == null) {
            degraded.set(true);
            return false;
        }
        try {
            RTopic topic = redisson.getTopic(notifyTopic(runId), StringCodec.INSTANCE);
            topic.publish(json);
            degraded.set(false);
            return true;
        } catch (RuntimeException ex) {
            degraded.set(true);
            log.warn("Redis lifecycle broadcast unavailable for run {}", runId);
            return false;
        }
    }

    private void deliverLocal(String runId, RunEventEnvelope envelope) {
        CopyOnWriteArrayList<Consumer<RunEventEnvelope>> locals = localSubscribers.get(runId);
        if (locals == null || locals.isEmpty()) {
            return;
        }
        for (Consumer<RunEventEnvelope> consumer : locals) {
            try {
                consumer.accept(envelope);
            } catch (RuntimeException ignored) {
                // Isolate slow or failing subscribers.
            }
        }
    }
}
