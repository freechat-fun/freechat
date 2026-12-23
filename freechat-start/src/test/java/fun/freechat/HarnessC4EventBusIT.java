package fun.freechat;

import static fun.freechat.util.TestCommonUtils.MYSQL_IMAGE;
import static fun.freechat.util.TestCommonUtils.REDIS_IMAGE;
import static org.junit.jupiter.api.Assertions.*;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import dev.langchain4j.data.message.UserMessage;
import fun.freechat.mapper.ChatRunCoordinationMapper;
import fun.freechat.service.chat.harness.ConversationCoordinator;
import fun.freechat.service.chat.harness.DeltaCoalescer;
import fun.freechat.service.chat.harness.HarnessProperties;
import fun.freechat.service.chat.harness.RunEventBus;
import fun.freechat.service.chat.harness.RunEventEnvelope;
import fun.freechat.service.chat.harness.RunForbiddenException;
import fun.freechat.service.chat.harness.RunGoneException;
import fun.freechat.service.chat.harness.RunJournal;
import fun.freechat.service.chat.harness.RunQuotaRepository;
import fun.freechat.service.chat.harness.RunRepository;
import fun.freechat.service.chat.harness.RunScopeRepository;
import fun.freechat.service.chat.harness.RunState;
import java.lang.reflect.Proxy;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.apache.ibatis.logging.nologging.NoLoggingImpl;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.SqlSessionTemplate;
import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.config.Config;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

/**
 * Slice C4 real MySQL 9.4 + Redis 8.2.2 integration tests covering:
 * E05 (200 deltas with ZERO MySQL delta writes, cross-node Node A -> Node B SSE replay+tail with
 * ZERO MySQL polling during tail, and Redis-down graceful degradation),
 * E03 (slow/failing SSE subscriber disconnects cleanly without cancelling run),
 * and E04 (cross-user, cross-chat, and stale/deleted generation access control).
 */
@Testcontainers
@Timeout(90)
class HarnessC4EventBusIT {

    @Container
    private static final MySQLContainer<?> MYSQL = new MySQLContainer<>(MYSQL_IMAGE)
            .withUsername("root")
            .withDatabaseName("freechat")
            .withInitScript("sql/schema.sql");

    @Container
    private static final GenericContainer<?> REDIS =
            new GenericContainer<>(DockerImageName.parse(REDIS_IMAGE)).withExposedPorts(6379);

    private static HikariDataSource dataSource;
    private static JdbcTemplate jdbc;
    private static ChatRunCoordinationMapper rawMapper;
    private static DataSourceTransactionManager txManager;
    private static RedissonClient redisNodeA;
    private static RedissonClient redisNodeB;

    @BeforeAll
    static void setUp() throws Exception {
        HikariConfig hikari = new HikariConfig();
        hikari.setJdbcUrl(MYSQL.getJdbcUrl() + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
        hikari.setUsername(MYSQL.getUsername());
        hikari.setPassword(MYSQL.getPassword());
        hikari.setMaximumPoolSize(8);
        dataSource = new HikariDataSource(hikari);
        jdbc = new JdbcTemplate(dataSource);

        Configuration mybatisConfig = new Configuration();
        mybatisConfig.setLogImpl(NoLoggingImpl.class);
        mybatisConfig.addMapper(ChatRunCoordinationMapper.class);

        SqlSessionFactoryBean factory = new SqlSessionFactoryBean();
        factory.setDataSource(dataSource);
        factory.setConfiguration(mybatisConfig);
        SqlSessionTemplate template = new SqlSessionTemplate(Objects.requireNonNull(factory.getObject()));
        rawMapper = template.getMapper(ChatRunCoordinationMapper.class);
        txManager = new DataSourceTransactionManager(dataSource);

        String redisAddress = "redis://" + REDIS.getHost() + ":" + REDIS.getMappedPort(6379);
        Config cfgA = new Config();
        cfgA.useSingleServer().setAddress(redisAddress);
        redisNodeA = Redisson.create(cfgA);

        Config cfgB = new Config();
        cfgB.useSingleServer().setAddress(redisAddress);
        redisNodeB = Redisson.create(cfgB);
    }

    @AfterAll
    static void tearDown() {
        if (redisNodeA != null) {
            redisNodeA.shutdown();
        }
        if (redisNodeB != null) {
            redisNodeB.shutdown();
        }
        if (dataSource != null) {
            dataSource.close();
        }
    }

    @Test
    void e05CrossNodeReplayAndTailStreams200DeltasWithZeroMysqlDeltaWritesAndZeroTailPolling() throws Exception {
        HarnessProperties props = new HarnessProperties();
        props.getEvents().setDeltaCoalesceInterval(Duration.ofMillis(10));
        props.getEvents().setDeltaCoalesceBytes(128);

        // Node A stack (producer/executor)
        RunScopeRepository scopesA = new RunScopeRepository(rawMapper, txManager);
        RunJournal journalA = new RunJournal(rawMapper, txManager);
        RunQuotaRepository quotasA = new RunQuotaRepository(rawMapper, txManager);
        RunRepository runsA = new RunRepository(rawMapper, scopesA, journalA, quotasA, txManager);
        RunEventBus busA = new RunEventBus(redisNodeA, props);
        ConversationCoordinator nodeA = new ConversationCoordinator(runsA, scopesA, journalA, busA, null, props);

        // Node B stack (separate JVM-isolated RedissonClient & RunEventBus, plus SQL query counter!)
        AtomicInteger nodeBMapperCalls = new AtomicInteger();
        ChatRunCoordinationMapper countingMapperB = (ChatRunCoordinationMapper) Proxy.newProxyInstance(
                ChatRunCoordinationMapper.class.getClassLoader(),
                new Class<?>[] {ChatRunCoordinationMapper.class},
                (proxy, method, args) -> {
                    nodeBMapperCalls.incrementAndGet();
                    return method.invoke(rawMapper, args);
                });
        RunScopeRepository scopesB = new RunScopeRepository(countingMapperB, txManager);
        RunJournal journalB = new RunJournal(countingMapperB, txManager);
        RunQuotaRepository quotasB = new RunQuotaRepository(countingMapperB, txManager);
        RunRepository runsB = new RunRepository(countingMapperB, scopesB, journalB, quotasB, txManager);
        RunEventBus busB = new RunEventBus(redisNodeB, props);
        ConversationCoordinator nodeB = new ConversationCoordinator(runsB, scopesB, journalB, busB, null, props);

        String chatId = "chat-e05-" + shortId();
        var scope = new ConversationCoordinator.TrustedChatScope(chatId, "user-1", "char-1", "backend-1");
        var admitted = nodeA.admitForeground(scope, "req-e05", UserMessage.from("Tell me a story"), null);
        String runId = admitted.run().getRunId();

        // Node A claims run and emits first 100 deltas BEFORE Node B connects.
        var claimed = runsA.claim(runId, Duration.ofSeconds(30), "running", null, null, null, null)
                .orElseThrow();
        busA.publishLifecycle(RunEventEnvelope.fromDurableRecord(claimed.run(), claimed.event()));

        DeltaCoalescer coalescer = busA.newDeltaCoalescer(runId, chatId, "FOREGROUND", 1L);
        StringBuilder expectedText = new StringBuilder();
        for (int i = 0; i < 100; i++) {
            String piece = "chunk-" + i + " ";
            expectedText.append(piece);
            coalescer.append("message.delta", piece);
        }
        coalescer.flush();

        // Node B subscribes mid-flight: receives durable replay + Redis Stream buffered deltas + live tail!
        List<RunEventEnvelope> received = Collections.synchronizedList(new ArrayList<>());
        CountDownLatch terminalDone = new CountDownLatch(1);
        AutoCloseable subB = nodeB.replayAndTail(chatId, "user-1", runId, 0L, received::add, terminalDone::countDown);

        // Snapshot Node B's SQL call count immediately after initial catch-up completes.
        int sqlCallsAfterCatchUp = nodeBMapperCalls.get();

        // Node A streams 100 MORE deltas while Node B is tailing live across Redis, then completes!
        for (int i = 100; i < 200; i++) {
            String piece = "chunk-" + i + " ";
            expectedText.append(piece);
            coalescer.append("message.delta", piece);
        }
        coalescer.flush();

        var completed = runsA.complete(new RunRepository.CompleteRequest(
                claimed.lease(),
                RunState.SUCCEEDED,
                "succeeded",
                777L,
                null,
                null,
                "{}",
                "{}",
                Duration.ofDays(7),
                null,
                "{\"state\":\"SUCCEEDED\",\"result_message_id\":777}"));
        assertTrue(completed.committed());
        busA.publishLifecycle(RunEventEnvelope.fromDurableRecord(completed.run(), completed.event()));

        assertTrue(terminalDone.await(10, TimeUnit.SECONDS), "Node B must receive cross-node terminal via Redis");
        subB.close();

        // 1) ZERO MySQL polling during Node B live tail!
        assertEquals(
                sqlCallsAfterCatchUp,
                nodeBMapperCalls.get(),
                "Node B must perform ZERO MySQL queries during cross-node live tail");

        // 2) ZERO delta rows written to MySQL chat_run_event across all 200 deltas!
        Long deltaDbRows = jdbc.queryForObject(
                "SELECT COUNT(*) FROM chat_run_event WHERE run_id = ? AND event_type LIKE '%.delta'",
                Long.class, runId);
        assertEquals(0L, deltaDbRows);
        assertEquals(3L, journalA.countByRun(runId), "Only queued, started, terminal checkpoints in MySQL");

        // 3) Reassembled streamed text on Node B matches all 200 chunks seamlessly!
        StringBuilder actualText = new StringBuilder();
        for (RunEventEnvelope env : received) {
            if ("message.delta".equals(env.event())) {
                actualText.append(env.payload().path("delta").asText());
            }
        }
        assertEquals(expectedText.toString(), actualText.toString());
        assertTrue(received.stream().anyMatch(RunEventEnvelope::isTerminal));
    }

    @Test
    void e05RedisUnavailableDegradesGracefullyWithoutWritingDeltasToMysql() throws Exception {
        RunScopeRepository scopes = new RunScopeRepository(rawMapper, txManager);
        RunJournal journal = new RunJournal(rawMapper, txManager);
        RunQuotaRepository quotas = new RunQuotaRepository(rawMapper, txManager);
        RunRepository runs = new RunRepository(rawMapper, scopes, journal, quotas, txManager);
        // Simulate Redis down (null RedissonClient).
        RunEventBus degradedBus = new RunEventBus(null, new HarnessProperties());
        ConversationCoordinator coordinator =
                new ConversationCoordinator(runs, scopes, journal, degradedBus, null, new HarnessProperties());

        String chatId = "chat-redis-down-" + shortId();
        var scope = new ConversationCoordinator.TrustedChatScope(chatId, "user-1", "char-1", "backend-1");
        var admitted = coordinator.admitForeground(scope, "req-down", UserMessage.from("hi"), null);
        String runId = admitted.run().getRunId();
        var claimed = runs.claim(runId, Duration.ofSeconds(30), "running", null, null, null, null)
                .orElseThrow();

        // Emit 50 deltas while Redis is unavailable.
        DeltaCoalescer coalescer = degradedBus.newDeltaCoalescer(runId, chatId, "FOREGROUND", 1L);
        for (int i = 0; i < 50; i++) {
            coalescer.append("message.delta", "part-" + i);
        }
        coalescer.flush();

        // Must flag streamBufferUnavailable=true and write ZERO delta rows to MySQL!
        assertTrue(coordinator.getSnapshot(chatId, "user-1", runId).streamBufferUnavailable());
        Long deltaDbRows = jdbc.queryForObject(
                "SELECT COUNT(*) FROM chat_run_event WHERE run_id = ? AND event_type LIKE '%.delta'",
                Long.class, runId);
        assertEquals(0L, deltaDbRows);

        // Complete run and verify durable replay still delivers full lifecycle checkpoints cleanly.
        var completed = runs.complete(new RunRepository.CompleteRequest(
                claimed.lease(),
                RunState.SUCCEEDED,
                "succeeded",
                888L,
                null,
                null,
                "{}",
                "{}",
                Duration.ofDays(7),
                null,
                null));
        assertTrue(completed.committed());

        List<RunEventEnvelope> replayed = new ArrayList<>();
        AtomicBoolean done = new AtomicBoolean();
        coordinator
                .replayAndTail(chatId, "user-1", runId, 0L, replayed::add, () -> done.set(true))
                .close();
        assertTrue(done.get());
        assertEquals(
                List.of("run.queued", "run.started", "run.terminal"),
                replayed.stream().map(RunEventEnvelope::event).toList());
    }

    @Test
    void e03SlowSubscriberDisconnectDoesNotCancelRunAndE04EnforcesAccessAndGenerationBounds() throws Exception {
        RunScopeRepository scopes = new RunScopeRepository(rawMapper, txManager);
        RunJournal journal = new RunJournal(rawMapper, txManager);
        RunQuotaRepository quotas = new RunQuotaRepository(rawMapper, txManager);
        RunRepository runs = new RunRepository(rawMapper, scopes, journal, quotas, txManager);
        RunEventBus bus = new RunEventBus(redisNodeA, new HarnessProperties());
        ConversationCoordinator coordinator =
                new ConversationCoordinator(runs, scopes, journal, bus, null, new HarnessProperties());

        String chatId = "chat-e034-" + shortId();
        var scope = new ConversationCoordinator.TrustedChatScope(chatId, "owner-1", "char-1", "backend-1");
        var admitted = coordinator.admitForeground(scope, "req-e034", UserMessage.from("hello"), null);
        String runId = admitted.run().getRunId();
        var claimed = runs.claim(runId, Duration.ofSeconds(30), "running", null, null, null, null)
                .orElseThrow();

        // E03: Subscriber whose sink throws IO/disconnect exception closes ONLY itself; run remains RUNNING.
        AtomicBoolean subscriberClosed = new AtomicBoolean();
        coordinator.replayAndTail(
                chatId,
                "owner-1",
                runId,
                0L,
                env -> {
                    throw new IllegalStateException("Simulated slow/broken SSE socket");
                },
                () -> subscriberClosed.set(true));
        assertTrue(subscriberClosed.get());
        assertEquals(RunState.RUNNING.name(), runs.find(runId).orElseThrow().getState());
        assertNull(runs.find(runId).orElseThrow().getCancelRequestedAt());

        // E04: Cross-user and cross-chat access rejected with RunForbiddenException (403).
        assertThrows(RunForbiddenException.class, () -> coordinator.getSnapshot(chatId, "intruder-2", runId));
        assertThrows(RunForbiddenException.class, () -> coordinator.getSnapshot("other-chat", "owner-1", runId));
        assertThrows(
                RunForbiddenException.class,
                () -> coordinator.replayAndTail(chatId, "intruder-2", runId, 0L, e -> {}, () -> {}));

        // E04: Advancing scope generation (clear/delete) returns RunGoneException (410).
        scopes.advanceGeneration(chatId, null);
        assertThrows(RunGoneException.class, () -> coordinator.getSnapshot(chatId, "owner-1", runId));
        assertThrows(
                RunGoneException.class,
                () -> coordinator.replayAndTail(chatId, "owner-1", runId, 0L, e -> {}, () -> {}));
        assertNotNull(claimed);
    }

    private static String shortId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }
}
