package fun.freechat.service.chat.harness;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RTopic;
import org.redisson.api.RedissonClient;
import org.redisson.client.codec.StringCodec;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Event-driven task & delivery wakeup bus (§6 / T10): combines an in-JVM {@link Semaphore} for
 * sub-millisecond local wakeups with Redis Pub/Sub channel {@code freechat:harness:wake} for
 * cross-node wakeups (&lt;50ms typical), leaving periodic table scans strictly as crash/drop fallback.
 */
@Service
@Slf4j
public class TaskWakeupBus {
    public static final String WAKE_CHANNEL = "freechat:harness:wake";

    private final RedissonClient redisson;
    private final Semaphore permits = new Semaphore(0);
    private volatile RTopic topic;
    private volatile Integer listenerId;

    @Autowired
    public TaskWakeupBus(@Autowired(required = false) RedissonClient redisson) {
        this.redisson = redisson;
    }

    @PostConstruct
    public void start() {
        if (redisson == null) {
            return;
        }
        try {
            RTopic t = redisson.getTopic(WAKE_CHANNEL, StringCodec.INSTANCE);
            this.topic = t;
            this.listenerId = t.addListener(String.class, (channel, reason) -> releaseLocalPermit());
        } catch (RuntimeException ex) {
            log.warn("TaskWakeupBus Redis subscription unavailable; falling back to local wakeup + scan interval");
        }
    }

    @PreDestroy
    public void stop() {
        RTopic t = this.topic;
        Integer id = this.listenerId;
        if (t != null && id != null) {
            try {
                t.removeListener(id);
            } catch (RuntimeException ignored) {
                // Best-effort shutdown cleanup.
            }
        }
    }

    /** Signals local workers immediately and broadcasts to peer nodes over Redis Pub/Sub. */
    public void signal(String reason) {
        releaseLocalPermit();
        if (redisson != null) {
            try {
                redisson.getTopic(WAKE_CHANNEL, StringCodec.INSTANCE).publishAsync(reason == null ? "wake" : reason);
            } catch (RuntimeException ex) {
                log.debug("TaskWakeupBus Redis publish skipped (fallback scan active)");
            }
        }
    }

    /** Waits until a wake signal arrives or {@code fallbackInterval} elapses. Returns true if woken early. */
    public boolean awaitSignal(Duration fallbackInterval) throws InterruptedException {
        long millis = fallbackInterval == null ? 10_000L : Math.max(1L, fallbackInterval.toMillis());
        return permits.tryAcquire(millis, TimeUnit.MILLISECONDS);
    }

    private void releaseLocalPermit() {
        if (permits.availablePermits() < 64) {
            permits.release();
        }
    }
}
