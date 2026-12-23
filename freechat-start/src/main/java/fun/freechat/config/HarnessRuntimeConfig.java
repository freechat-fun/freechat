package fun.freechat.config;

import com.zaxxer.hikari.HikariDataSource;
import fun.freechat.service.chat.harness.HarnessProperties;
import javax.sql.DataSource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** FreeChat Harness runtime configuration and startup budget/pool validation (§15). */
@Configuration
@Slf4j
public class HarnessRuntimeConfig {

    @Bean
    @ConfigurationProperties(prefix = "chat.harness")
    public HarnessProperties harnessProperties() {
        return new HarnessProperties();
    }

    @Bean
    public ApplicationRunner harnessStartupValidator(
            HarnessProperties properties, ObjectProvider<DataSource> dataSourceProvider) {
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
            DataSource ds = dataSourceProvider.getIfAvailable();
            if (ds instanceof HikariDataSource hikari && hikari.getMaximumPoolSize() < 16) {
                log.warn(
                        "HikariCP maximumPoolSize={} is below recommended >=16 for virtual-thread harness workloads",
                        hikari.getMaximumPoolSize());
            }
        };
    }
}
