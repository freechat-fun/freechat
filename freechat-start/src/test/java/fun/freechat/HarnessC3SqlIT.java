package fun.freechat;

import static fun.freechat.util.TestCommonUtils.MYSQL_IMAGE;
import static org.junit.jupiter.api.Assertions.*;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.output.TokenUsage;
import dev.langchain4j.store.memory.chat.InMemoryChatMemoryStore;
import fun.freechat.mapper.ChatContextMapper;
import fun.freechat.mapper.ChatHistoryMapper;
import fun.freechat.mapper.ChatMemoryCoordinationMapper;
import fun.freechat.mapper.ChatMemoryStateMapper;
import fun.freechat.mapper.ChatRunCoordinationMapper;
import fun.freechat.model.ChatHistory;
import fun.freechat.model.ChatRunQuota;
import fun.freechat.model.ChatRunRecord;
import fun.freechat.service.chat.SystemPromptSnapshotStore;
import fun.freechat.service.chat.harness.BudgetLedger;
import fun.freechat.service.chat.harness.DriverKind;
import fun.freechat.service.chat.harness.QuotaExhaustedException;
import fun.freechat.service.chat.harness.QuotaSubject;
import fun.freechat.service.chat.harness.RunAttemptState;
import fun.freechat.service.chat.harness.RunBoundChatMemory;
import fun.freechat.service.chat.harness.RunCommitBinding;
import fun.freechat.service.chat.harness.RunJournal;
import fun.freechat.service.chat.harness.RunQuotaRepository;
import fun.freechat.service.chat.harness.RunRepository;
import fun.freechat.service.chat.harness.RunScopeRepository;
import fun.freechat.service.chat.harness.RunState;
import fun.freechat.service.chat.harness.RunUsageStatus;
import fun.freechat.service.chat.memory.LongTermMemoryProperties;
import fun.freechat.service.chat.memory.MemoryLifecycleRepository;
import fun.freechat.service.chat.memory.MemoryScope;
import fun.freechat.service.chat.memory.MemoryTurnRepository;
import fun.freechat.service.common.impl.LocalFileStoreImpl;
import fun.freechat.service.enums.EmbeddingStoreType;
import fun.freechat.service.enums.QuotaType;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.apache.ibatis.logging.nologging.NoLoggingImpl;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.TransactionStatus;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Slice C3 real MySQL 9.4 integration tests covering R02 queued cancel, R05 cancel/complete race,
 * R10/T04 RunBoundChatMemory + fused MemoryTurnRepository commit hooks, T07 generation barrier,
 * B01 concurrent O(1) reserve contention, and B02/B04 idempotent/UNKNOWN usage settlement.
 */
@Testcontainers
@Timeout(90)
class HarnessC3SqlIT {

    @Container
    private static final MySQLContainer<?> MYSQL = new MySQLContainer<>(MYSQL_IMAGE)
            .withUsername("root")
            .withDatabaseName("freechat")
            .withInitScript("sql/schema.sql");

    @TempDir
    static Path tempDir;

    private static HikariDataSource dataSource;
    private static JdbcTemplate jdbc;
    private static ChatRunCoordinationMapper runMapper;
    private static ChatMemoryCoordinationMapper memCoordMapper;
    private static ChatMemoryStateMapper memStateMapper;
    private static ChatHistoryMapper historyMapper;
    private static ChatContextMapper contextMapper;
    private static CountingTransactionManager txManager;
    private static RunScopeRepository scopes;
    private static RunJournal journal;
    private static RunQuotaRepository quotas;
    private static RunRepository runs;
    private static BudgetLedger budgetLedger;
    private static SystemPromptSnapshotStore snapshotStore;
    private static MemoryTurnRepository turnRepository;
    private static MemoryLifecycleRepository lifecycleRepository;

    @BeforeAll
    static void setUp() throws Exception {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(MYSQL.getJdbcUrl() + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
        config.setUsername(MYSQL.getUsername());
        config.setPassword(MYSQL.getPassword());
        config.setMaximumPoolSize(8);
        dataSource = new HikariDataSource(config);
        jdbc = new JdbcTemplate(dataSource);

        Configuration mybatisConfig = new Configuration();
        mybatisConfig.setLogImpl(NoLoggingImpl.class);
        mybatisConfig.addMapper(ChatRunCoordinationMapper.class);
        mybatisConfig.addMapper(ChatMemoryCoordinationMapper.class);
        mybatisConfig.addMapper(ChatMemoryStateMapper.class);
        mybatisConfig.addMapper(ChatHistoryMapper.class);
        mybatisConfig.addMapper(ChatContextMapper.class);

        SqlSessionFactoryBean factory = new SqlSessionFactoryBean();
        factory.setDataSource(dataSource);
        factory.setConfiguration(mybatisConfig);
        SqlSessionTemplate template = new SqlSessionTemplate(Objects.requireNonNull(factory.getObject()));
        runMapper = template.getMapper(ChatRunCoordinationMapper.class);
        memCoordMapper = template.getMapper(ChatMemoryCoordinationMapper.class);
        memStateMapper = template.getMapper(ChatMemoryStateMapper.class);
        historyMapper = template.getMapper(ChatHistoryMapper.class);
        contextMapper = template.getMapper(ChatContextMapper.class);

        txManager = new CountingTransactionManager(new DataSourceTransactionManager(dataSource));
        scopes = new RunScopeRepository(runMapper, txManager);
        journal = new RunJournal(runMapper, txManager);
        quotas = new RunQuotaRepository(runMapper, txManager);
        runs = new RunRepository(runMapper, scopes, journal, quotas, txManager);
        budgetLedger = new BudgetLedger(quotas);

        Path workDir = Files.createDirectories(tempDir.resolve("files"));
        LocalFileStoreImpl localStore = new LocalFileStoreImpl();
        ReflectionTestUtils.setField(localStore, "basePathStr", workDir.toString());
        snapshotStore = new SystemPromptSnapshotStore(localStore);

        LongTermMemoryProperties ltmProps = new LongTermMemoryProperties();
        turnRepository = new MemoryTurnRepository(
                memCoordMapper, memStateMapper, historyMapper, txManager, ltmProps, snapshotStore);
        lifecycleRepository = new MemoryLifecycleRepository(
                memCoordMapper, memStateMapper, historyMapper, contextMapper, txManager, ltmProps, scopes);
    }

    @AfterAll
    static void tearDown() {
        if (dataSource != null) {
            dataSource.close();
        }
    }

    @Test
    void r02QueuedCancelTransitionsImmediatelyWithZeroClaimAndAllowsNextRun() {
        String chatId = "chat-r02-" + shortId();
        var r1 = runs.admit(admitReq(chatId, DriverKind.FOREGROUND, "r02-1", hash("m1")));
        var r2 = runs.admit(admitReq(chatId, DriverKind.FOREGROUND, "r02-2", hash("m2")));

        ChatRunRecord cancelled =
                runs.requestCancel(r1.run().getRunId(), 1L, Duration.ofDays(7)).orElseThrow();
        assertEquals(RunState.CANCELLED.name(), cancelled.getState());
        assertNull(cancelled.getNextWakeAt());

        // Cancelled run cannot be claimed.
        assertTrue(runs.claim(r1.run().getRunId(), Duration.ofSeconds(30), "running", null, null, null, null)
                .isEmpty());
        // Exactly 2 events: queued + terminal.
        assertEquals(2L, journal.countByRun(r1.run().getRunId()));

        // Next queued run on the same chat claims normally.
        var claimed2 = runs.claim(r2.run().getRunId(), Duration.ofSeconds(30), "running", null, null, null, null);
        assertTrue(claimed2.isPresent());
        assertEquals(RunState.RUNNING.name(), claimed2.get().run().getState());
    }

    @Test
    void r05ConcurrentCancelAndCompleteResolvesDeterministicallyViaSqlCas() throws Exception {
        String chatId = "chat-r05-" + shortId();
        String subject = QuotaSubject.forChat(chatId);
        quotas.ensureSeeded(subject, () -> new RunQuotaRepository.TextUsageBaseline(0, 0));

        var pool = Executors.newFixedThreadPool(2);
        try {
            for (int round = 0; round < 10; round++) {
                final int r = round;
                var admitted = runs.admit(admitReq(chatId, DriverKind.FOREGROUND, "r05-" + r, hash("m-" + r)));
                String runId = admitted.run().getRunId();
                String attemptId = UUID.randomUUID().toString();
                var claimed = runs.claim(
                                runId,
                                Duration.ofSeconds(30),
                                "running",
                                null,
                                null,
                                new RunQuotaRepository.TextReservation(subject, QuotaType.TOKENS, 100_000, 100, 1),
                                attemptSpec(attemptId, subject))
                        .orElseThrow();

                CountDownLatch ready = new CountDownLatch(2);
                CountDownLatch go = new CountDownLatch(1);
                Future<?> cancelFuture = pool.submit(() -> {
                    ready.countDown();
                    go.await(5, TimeUnit.SECONDS);
                    return runs.requestCancel(runId, 1L, Duration.ofDays(7));
                });
                Future<RunRepository.CompleteResult> completeFuture = pool.submit(() -> {
                    ready.countDown();
                    go.await(5, TimeUnit.SECONDS);
                    return runs.complete(new RunRepository.CompleteRequest(
                            claimed.lease(),
                            RunState.SUCCEEDED,
                            "succeeded",
                            null,
                            null,
                            null,
                            "{}",
                            "{\"totalTokens\":25}",
                            Duration.ofDays(7),
                            new RunQuotaRepository.AttemptSettlement(
                                    attemptId,
                                    RunAttemptState.SUCCEEDED,
                                    "prov-" + r,
                                    "{\"totalTokens\":25}",
                                    25L,
                                    1L,
                                    100L,
                                    1L,
                                    RunUsageStatus.SETTLED,
                                    null,
                                    null),
                            null));
                });
                assertTrue(ready.await(5, TimeUnit.SECONDS));
                go.countDown();
                cancelFuture.get(10, TimeUnit.SECONDS);
                RunRepository.CompleteResult res = completeFuture.get(10, TimeUnit.SECONDS);

                // Complete always wins against cancel_requested_at on a claimed RUNNING run; exactly 1 terminal event.
                assertTrue(res.committed());
                Long terminalEvents = jdbc.queryForObject(
                        "SELECT COUNT(*) FROM chat_run_event WHERE run_id = ? AND event_type = 'run.terminal'",
                        Long.class,
                        runId);
                assertEquals(1L, terminalEvents);
                scopes.releaseActiveRun(chatId, runId);
            }
            ChatRunQuota q = quotas.find(subject).orElseThrow();
            assertEquals(250L, q.getSettledTokens());
            assertEquals(0L, q.getReservedTokens());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void r10AndT04RunBoundChatMemoryFusesNonLtmMysqlWritesInThreeTransactionsWithRunId() {
        String chatId = "chat-t04-" + shortId();
        String subject = QuotaSubject.forChat(chatId);
        quotas.ensureSeeded(subject, () -> new RunQuotaRepository.TextUsageBaseline(0, 0));

        txManager.reset();

        // TX1: Admit
        var admitted = runs.admit(admitReq(chatId, DriverKind.FOREGROUND, "t04-req-1", hash("hello")));
        String runId = admitted.run().getRunId();
        String attemptId = UUID.randomUUID().toString();

        var memoryWindow = MessageWindowChatMemory.builder()
                .id(chatId)
                .maxMessages(20)
                .chatMemoryStore(new InMemoryChatMemoryStore())
                .build();
        RunBoundChatMemory boundMemory =
                new RunBoundChatMemory(chatId, runId, memoryWindow, historyMapper, snapshotStore, txManager);

        // TX2: Fused input insert + O(1) reserve + claim + attempt + run.started
        AtomicReference<RunRepository.ClaimResult> claimedRef = new AtomicReference<>();
        long inputRowId = boundMemory.commitInput(
                UserMessage.from("Hello!"),
                SystemMessage.from("Static persona"),
                new RunCommitBinding(
                        runId,
                        () -> quotas.reserveTextInsideTransaction(
                                new RunQuotaRepository.TextReservation(subject, QuotaType.TOKENS, 5000, 200, 1)),
                        rowId -> claimedRef.set(runs.claimInsideTransaction(
                                        runId,
                                        Duration.ofSeconds(30),
                                        "running",
                                        null,
                                        rowId,
                                        null,
                                        attemptSpec(attemptId, subject))
                                .orElseThrow())));
        assertNotNull(claimedRef.get());

        // TX3: Fused final AI insert + attempt/O(1) quota settle + complete + run.terminal
        TokenUsage usage = new TokenUsage(40, 20);
        long aiRowId = boundMemory.commitFinalAiMessage(
                AiMessage.from("Hi there!"), usage, new RunCommitBinding(runId, null, answerId -> {
                    var completed = runs.completeInsideTransaction(new RunRepository.CompleteRequest(
                            claimedRef.get().lease(),
                            RunState.SUCCEEDED,
                            "succeeded",
                            answerId,
                            null,
                            null,
                            "{}",
                            "{\"totalTokens\":60}",
                            Duration.ofDays(7),
                            new RunQuotaRepository.AttemptSettlement(
                                    attemptId,
                                    RunAttemptState.SUCCEEDED,
                                    "prov-t04",
                                    "{\"totalTokens\":60}",
                                    60L,
                                    1L,
                                    200L,
                                    1L,
                                    RunUsageStatus.SETTLED,
                                    null,
                                    null),
                            null));
                    assertTrue(completed.committed());
                }));

        assertEquals(3, txManager.count(), "Non-LTM MySQL fused lifecycle must execute in exactly 3 SQL transactions");
        ChatHistory userRow = historyMapper.selectByPrimaryKey(inputRowId).orElseThrow();
        ChatHistory aiRow = historyMapper.selectByPrimaryKey(aiRowId).orElseThrow();
        assertEquals(runId, userRow.getRunId());
        assertEquals(runId, aiRow.getRunId());
        assertTrue(aiRow.getExt().contains("40"));
        assertEquals(aiRowId, runs.find(runId).orElseThrow().getResultMessageId());
        assertEquals(60L, quotas.find(subject).orElseThrow().getSettledTokens());
        assertEquals(0L, quotas.find(subject).orElseThrow().getReservedTokens());
    }

    @Test
    void memoryTurnRepositoryCommitHooksFuseLtmTurnAndRunInT02LockOrder() {
        String chatId = "chat-ltm-hook-" + shortId();
        String subject = QuotaSubject.forChat(chatId);
        String fingerprint = hash("ltm-fp");
        quotas.ensureSeeded(subject, () -> new RunQuotaRepository.TextUsageBaseline(0, 0));

        MemoryScope memScope =
                new MemoryScope(chatId, "user-1", "char-1", 1L, EmbeddingStoreType.longTermMemoryTypeForLang("en"));
        turnRepository.initialize(memScope, fingerprint);
        MemoryTurnRepository.TurnLease memLease = turnRepository.begin(memScope, fingerprint);

        var admitted = runs.admit(admitReq(chatId, DriverKind.FOREGROUND, "ltm-req-1", hash("ltm-body")));
        String runId = admitted.run().getRunId();
        String attemptId = UUID.randomUUID().toString();

        AtomicReference<RunRepository.ClaimResult> claimedRef = new AtomicReference<>();
        // TX2 fused inside MemoryTurnRepository.append: quota -> chat_memory_state -> chat_run_scope -> chat_run
        long inputRowId = turnRepository.append(
                memLease,
                UserMessage.from("Remember my favorite tea is oolong"),
                UserMessage.from("Remember my favorite tea is oolong"),
                SystemMessage.from("LTM persona"),
                MemoryTurnRepository.Origin.USER_INPUT,
                null,
                new RunCommitBinding(
                        runId,
                        () -> quotas.reserveTextInsideTransaction(
                                new RunQuotaRepository.TextReservation(subject, QuotaType.TOKENS, 5000, 150, 1)),
                        rowId -> claimedRef.set(runs.claimInsideTransaction(
                                        runId,
                                        Duration.ofSeconds(30),
                                        "running",
                                        memLease.token(),
                                        rowId,
                                        null,
                                        attemptSpec(attemptId, subject))
                                .orElseThrow())));
        assertEquals(
                runId,
                historyMapper.selectByPrimaryKey(inputRowId).orElseThrow().getRunId());

        // TX3 fused inside MemoryTurnRepository.complete: quota -> chat_memory_state -> chat_run_scope -> chat_run
        long answerId = turnRepository.complete(
                memLease,
                AiMessage.from("Noted! Oolong tea is wonderful."),
                SystemMessage.from("LTM persona"),
                new TokenUsage(30, 15),
                new RunCommitBinding(runId, null, msgId -> {
                    var res = runs.completeInsideTransaction(new RunRepository.CompleteRequest(
                            claimedRef.get().lease(),
                            RunState.SUCCEEDED,
                            "succeeded",
                            msgId,
                            null,
                            null,
                            "{}",
                            "{\"totalTokens\":45}",
                            Duration.ofDays(7),
                            new RunQuotaRepository.AttemptSettlement(
                                    attemptId,
                                    RunAttemptState.SUCCEEDED,
                                    "prov-ltm",
                                    "{\"totalTokens\":45}",
                                    45L,
                                    1L,
                                    150L,
                                    1L,
                                    RunUsageStatus.SETTLED,
                                    null,
                                    null),
                            null));
                    assertTrue(res.committed());
                }));

        ChatHistory answerRow = historyMapper.selectByPrimaryKey(answerId).orElseThrow();
        assertEquals(runId, answerRow.getRunId());
        assertEquals(memLease.token(), answerRow.getTurnId());
        assertEquals(answerId, runs.find(runId).orElseThrow().getResultMessageId());
        assertEquals(45L, quotas.find(subject).orElseThrow().getSettledTokens());
        assertEquals(0L, quotas.find(subject).orElseThrow().getReservedTokens());
    }

    @Test
    void t07ClearAndRollbackAdvanceRunScopeGenerationEvenWithoutLtmState() {
        String chatId = "chat-t07-" + shortId();
        var scope1 = scopes.ensureActive(chatId, "user-1", "char-1");
        assertEquals(1L, scope1.getGeneration());

        // No chat_memory_state row exists (LTM disabled); clear MUST still advance chat_run_scope.generation!
        lifecycleRepository.clear(chatId);
        assertEquals(2L, scopes.find(chatId).orElseThrow().getGeneration());

        // Insert a history row and rollback; generation MUST advance again to 3!
        jdbc.update(
                "INSERT INTO chat_history (memory_id, gmt_create, gmt_modified, message, enabled) "
                        + "VALUES (?, UTC_TIMESTAMP(), UTC_TIMESTAMP(), '{\"type\":\"USER\",\"text\":\"hi\"}', 1)",
                chatId);
        List<Long> rolledBack = lifecycleRepository.rollback(chatId, 1);
        assertEquals(1, rolledBack.size());
        assertEquals(3L, scopes.find(chatId).orElseThrow().getGeneration());
    }

    @Test
    void b01ConcurrentReserveFitsOnlyOneAndB04UnknownCrashRetainsReservation() throws Exception {
        String chatId = "chat-b01-" + shortId();
        String subject = QuotaSubject.forChat(chatId);
        quotas.ensureSeeded(subject, () -> new RunQuotaRepository.TextUsageBaseline(0, 0));

        // Limit = 100 tokens; two concurrent callers each try to reserve 80 tokens => only 1 succeeds!
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger succeeded = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();
        var pool = Executors.newFixedThreadPool(2);
        try {
            Runnable worker = () -> {
                ready.countDown();
                try {
                    go.await(5, TimeUnit.SECONDS);
                    budgetLedger.reserveText(subject, QuotaType.TOKENS, 100L, 80L, 1L);
                    succeeded.incrementAndGet();
                } catch (QuotaExhaustedException ex) {
                    rejected.incrementAndGet();
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
            };
            Future<?> f1 = pool.submit(worker);
            Future<?> f2 = pool.submit(worker);
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            go.countDown();
            f1.get(10, TimeUnit.SECONDS);
            f2.get(10, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1, succeeded.get());
        assertEquals(1, rejected.get());
        ChatRunQuota afterReserve = quotas.find(subject).orElseThrow();
        assertEquals(80L, afterReserve.getReservedTokens());
        assertTrue(afterReserve.getSettledTokens() + afterReserve.getReservedTokens() <= 100L);

        // B04: Crash after DISPATCH_INTENT => markAttemptUnknown keeps reservation held (NOT zeroed).
        var admitted = runs.admit(admitReq(chatId, DriverKind.TASK, "b04-req", hash("b04")));
        String attemptId = UUID.randomUUID().toString();
        runs.recordAttempt(admitted.run(), attemptSpec(attemptId, subject));
        assertTrue(budgetLedger.markAttemptUnknown(attemptId, "WORKER_CRASHED", null));
        assertEquals(
                RunUsageStatus.UNKNOWN.name(),
                runs.findAttempt(attemptId).orElseThrow().getUsageStatus());
        assertEquals(
                80L, quotas.find(subject).orElseThrow().getReservedTokens(), "UNKNOWN crash must NOT zero reservation");
    }

    private static RunRepository.AdmitRequest admitReq(
            String chatId, DriverKind driver, String clientRequestId, String requestHash) {
        return new RunRepository.AdmitRequest(
                chatId,
                "user-1",
                "char-1",
                "backend-1",
                driver,
                null,
                clientRequestId,
                requestHash,
                null,
                null,
                null,
                null,
                Duration.ofMinutes(10),
                "{\"platformVersion\":\"fc-platform-v1\"}",
                "{\"maxToolRounds\":10}");
    }

    private static RunRepository.AttemptSpec attemptSpec(String attemptId, String quotaSubject) {
        return new RunRepository.AttemptSpec(
                attemptId,
                1,
                1,
                "gpt-test",
                hash("cap-v1"),
                hash("req-v1"),
                null,
                quotaSubject,
                "{\"tokens\":100}",
                RunUsageStatus.PENDING);
    }

    private static String shortId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }

    private static String hash(String seed) {
        return fun.freechat.service.chat.prompt.PromptCompiler.sha256(seed);
    }

    private static final class CountingTransactionManager implements PlatformTransactionManager {
        private final PlatformTransactionManager delegate;
        private final AtomicInteger started = new AtomicInteger();

        private CountingTransactionManager(PlatformTransactionManager delegate) {
            this.delegate = delegate;
        }

        void reset() {
            started.set(0);
        }

        int count() {
            return started.get();
        }

        @Override
        public TransactionStatus getTransaction(TransactionDefinition definition) throws TransactionException {
            started.incrementAndGet();
            return delegate.getTransaction(definition);
        }

        @Override
        public void commit(TransactionStatus status) throws TransactionException {
            delegate.commit(status);
        }

        @Override
        public void rollback(TransactionStatus status) throws TransactionException {
            delegate.rollback(status);
        }
    }
}
