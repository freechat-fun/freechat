package fun.freechat.config;

import com.zaxxer.hikari.HikariDataSource;
import fun.freechat.service.chat.harness.HarnessMetrics;
import fun.freechat.service.chat.harness.HarnessProperties;
import fun.freechat.service.chat.live.LiveProperties;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.Timer;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** FreeChat Harness & Live runtime configuration and startup budget/pool validation (§15). */
@Configuration
@Slf4j
public class HarnessRuntimeConfig {

    @Bean
    @ConfigurationProperties(prefix = "chat.harness")
    public HarnessProperties harnessProperties() {
        return new HarnessProperties();
    }

    @Bean
    @ConfigurationProperties(prefix = "chat.live")
    public LiveProperties liveProperties() {
        return new LiveProperties();
    }

    @Bean
    public ApplicationRunner harnessStartupValidator(
            HarnessProperties properties,
            LiveProperties liveProperties,
            ObjectProvider<DataSource> dataSourceProvider,
            ObjectProvider<HarnessMetrics> metricsProvider,
            ObjectProvider<MeterRegistry> meterRegistryProvider) {
        return args -> {
            if (properties.getForeground().getMaxToolRounds() <= 0) {
                throw new IllegalStateException("chat.harness.foreground.maxToolRounds must be positive");
            }
            if (properties.getTask().getMaxSteps() <= 0) {
                throw new IllegalStateException("chat.harness.task.maxSteps must be positive");
            }
            if (properties.getLease() == null
                    || properties.getLease().isZero()
                    || properties.getLease().isNegative()) {
                throw new IllegalStateException("chat.harness.lease must be positive");
            }
            if (liveProperties.getMaxConcurrentPerUser() <= 0) {
                throw new IllegalStateException("chat.live.maxConcurrentPerUser must be positive");
            }
            if (liveProperties.getMaxDuration() == null
                    || liveProperties.getCreatorTrialMaxDuration() == null
                    || liveProperties.getCreatorTrialMaxDuration().compareTo(liveProperties.getMaxDuration()) > 0) {
                throw new IllegalStateException("chat.live.creatorTrialMaxDuration must be <= chat.live.maxDuration");
            }
            DataSource ds = dataSourceProvider.getIfAvailable();
            if (ds instanceof HikariDataSource hikari && hikari.getMaximumPoolSize() < 16) {
                log.warn(
                        "HikariCP maximumPoolSize={} is below recommended >=16 for virtual-thread harness workloads",
                        hikari.getMaximumPoolSize());
            }
            HarnessMetrics metrics = metricsProvider.getIfAvailable();
            MeterRegistry registry = meterRegistryProvider.getIfAvailable();
            if (metrics != null && registry != null) {
                metrics.setBackend(new HarnessMetrics.BackendRecorder() {
                    @Override
                    public void increment(String metricName, double amount, Map<String, String> tags) {
                        Counter.builder(metricName)
                                .tags(toTags(tags))
                                .register(registry)
                                .increment(amount);
                    }

                    @Override
                    public void recordTimer(String metricName, Duration duration, Map<String, String> tags) {
                        Timer.builder(metricName)
                                .tags(toTags(tags))
                                .register(registry)
                                .record(duration);
                    }

                    @Override
                    public void recordDistribution(String metricName, double value, Map<String, String> tags) {
                        DistributionSummary.builder(metricName)
                                .tags(toTags(tags))
                                .register(registry)
                                .record(value);
                    }

                    private List<Tag> toTags(Map<String, String> tags) {
                        return tags.entrySet().stream()
                                .map(e -> Tag.of(e.getKey(), e.getValue()))
                                .toList();
                    }
                });
            }
        };
    }
}
