package fun.freechat;

import static fun.freechat.util.TestCommonUtils.MYSQL_IMAGE;
import static org.junit.jupiter.api.Assertions.*;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import fun.freechat.mapper.ChatHistoryMapper;
import fun.freechat.mapper.ChatRunCoordinationMapper;
import fun.freechat.model.ChatRunQuota;
import fun.freechat.model.ChatRunRecord;
import fun.freechat.service.chat.harness.DriverKind;
import fun.freechat.service.chat.harness.QuotaExhaustedException;
import fun.freechat.service.chat.harness.QuotaSubject;
import fun.freechat.service.chat.harness.RunAttemptState;
import fun.freechat.service.chat.harness.RunConflictException;
import fun.freechat.service.chat.harness.RunEventVisibility;
import fun.freechat.service.chat.harness.RunJournal;
import fun.freechat.service.chat.harness.RunQuotaRepository;
import fun.freechat.service.chat.harness.RunRepository;
import fun.freechat.service.chat.harness.RunScopeRepository;
import fun.freechat.service.chat.harness.RunState;
import fun.freechat.service.chat.harness.RunUsageStatus;
import fun.freechat.service.enums.QuotaType;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.Statement;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.apache.ibatis.logging.nologging.NoLoggingImpl;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.TransactionStatus;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Slice C2 real MySQL 8 verification tests covering fresh/incremental DDL, EXPLAIN index plans,
 * R01 idempotency & 409 conflict, R04 atomic rollback, R09 stale-worker fencing, R12 3-TX budget,
 * B05 O(1) lazy-seeded quota ledger, and FOR UPDATE SKIP LOCKED concurrency.
 */
@Testcontainers
@Timeout(90)
class HarnessS1StorageIT {

    @Container
    private static final MySQLContainer<?> MYSQL = new MySQLContainer<>(MYSQL_IMAGE)
            .withUsername("root")
            .withDatabaseName("freechat")
            .withInitScript("sql/schema.sql");

    private static HikariDataSource dataSource;
    private static JdbcTemplate jdbc;
    private static ChatRunCoordinationMapper mapper;
    private static CountingTransactionManager txManager;
    private static RunScopeRepository scopes;
    private static RunJournal journal;
    private static RunQuotaRepository quotas;
    private static RunRepository runs;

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
        mybatisConfig.addMapper(ChatHistoryMapper.class);

        SqlSessionFactoryBean factory = new SqlSessionFactoryBean();
        factory.setDataSource(dataSource);
        factory.setConfiguration(mybatisConfig);
        SqlSessionTemplate template = new SqlSessionTemplate(Objects.requireNonNull(factory.getObject()));
        mapper = template.getMapper(ChatRunCoordinationMapper.class);

        txManager = new CountingTransactionManager(new DataSourceTransactionManager(dataSource));
        scopes = new RunScopeRepository(mapper, txManager);
        journal = new RunJournal(mapper, txManager);
        quotas = new RunQuotaRepository(mapper, txManager);
        runs = new RunRepository(mapper, scopes, journal, quotas, txManager);
    }

    @AfterAll
    static void tearDown() {
        if (dataSource != null) {
            dataSource.close();
        }
    }

    @Test
    void freshAndIncrementalUpgradeDdlAreValidAndExplainUsesExpectedIndexes() throws Exception {
        // 1) Verify incremental upgrade script applies cleanly onto a baseline pre-S1 database.
        String upgradeSql = new String(
                new ClassPathResource("sql/upgrade-chat-harness-s1.sql")
                        .getInputStream()
                        .readAllBytes(),
                StandardCharsets.UTF_8);
        String adaptedUpgrade = upgradeSql.replace("USE `freechat`;", "USE `freechat_upgrade`;");

        try (Connection conn = dataSource.getConnection();
                Statement st = conn.createStatement()) {
            st.execute("DROP DATABASE IF EXISTS `freechat_upgrade`");
            st.execute("CREATE DATABASE `freechat_upgrade` CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci");
            st.execute("USE `freechat_upgrade`");
            st.execute("""
                    CREATE TABLE `chat_history` (
                      `id` bigint unsigned NOT NULL AUTO_INCREMENT,
                      `memory_id` varchar(32) NOT NULL,
                      `gmt_create` datetime NOT NULL,
                      `gmt_modified` datetime NOT NULL,
                      `message` json DEFAULT NULL,
                      `ext` json DEFAULT NULL,
                      `enabled` tinyint NOT NULL DEFAULT 1,
                      `tg_message_id` bigint DEFAULT NULL,
                      `turn_id` varchar(36) DEFAULT NULL,
                      `record_kind` varchar(24) NOT NULL DEFAULT 'message',
                      `source_message` json DEFAULT NULL,
                      `message_origin` varchar(24) DEFAULT NULL,
                      `system_message_ref` varchar(160) DEFAULT NULL,
                      `episode` bigint NOT NULL DEFAULT 0,
                      PRIMARY KEY (`id`),
                      INDEX `idx_memory_turn_id` (`memory_id`, `turn_id`, `id`)
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
                    """);
            for (String statement : adaptedUpgrade.split(";\\s*\\n")) {
                String trimmed = statement.trim();
                if (!trimmed.isEmpty() && !trimmed.startsWith("--")) {
                    st.execute(trimmed);
                }
            }
            st.execute("USE `freechat`");
        }

        List<String> upgradeTables = jdbc.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE table_schema = 'freechat_upgrade' "
                        + "AND table_name LIKE 'chat_run%' ORDER BY table_name",
                String.class);
        assertEquals(
                List.of("chat_run", "chat_run_attempt", "chat_run_event", "chat_run_quota", "chat_run_scope"),
                upgradeTables);
        Integer upgradeRunIdCol = jdbc.queryForObject(
                "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = 'freechat_upgrade' "
                        + "AND table_name = 'chat_history' AND column_name = 'run_id'",
                Integer.class);
        assertEquals(1, upgradeRunIdCol);

        // 2) Seed realistic selectivity (completed historical rows + few wakeable/GC-eligible rows)
        //    and verify EXPLAIN uses the intended S1 indexes (no full table scans).
        String chatId = "chat-explain-" + shortId();
        for (int i = 0; i < 60; i++) {
            var admitted = runs.admit(admitReq(chatId, DriverKind.TASK, "req-" + i, hash("body-" + i)));
            String rid = admitted.run().getRunId();
            if (i >= 3) {
                // Mark majority as SUCCEEDED (terminal, next_wake_at = NULL, future gc_after).
                jdbc.update(
                        "UPDATE chat_run SET state = 'SUCCEEDED', next_wake_at = NULL, "
                                + "completed_at = UTC_TIMESTAMP(6), gc_after = UTC_TIMESTAMP(6) + INTERVAL 7 DAY "
                                + "WHERE run_id = ?",
                        rid);
            }
            if (i >= 5 && i < 8) {
                // Small subset eligible for GC now.
                jdbc.update(
                        "UPDATE chat_run SET gc_after = UTC_TIMESTAMP(6) - INTERVAL 1 MINUTE WHERE run_id = ?", rid);
            }
            jdbc.update(
                    "INSERT INTO chat_history (memory_id, gmt_create, gmt_modified, enabled, run_id) "
                            + "VALUES (?, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 1, ?)",
                    chatId,
                    rid);
        }
        quotas.ensureSeeded(QuotaSubject.forChat(chatId), () -> new RunQuotaRepository.TextUsageBaseline(0, 0));
        jdbc.execute("ANALYZE TABLE chat_run, chat_run_event, chat_run_quota, chat_history");

        Map<String, Object> wakeExplain = jdbc.queryForMap("""
                EXPLAIN SELECT run_id FROM chat_run
                WHERE state IN ('QUEUED', 'RETRY_WAIT', 'RUNNING', 'WAITING_APPROVAL', 'WAITING_EXTERNAL')
                  AND driver IN ('TASK', 'LIVE_DELEGATION')
                  AND next_wake_at IS NOT NULL
                  AND next_wake_at <= UTC_TIMESTAMP(6)
                ORDER BY next_wake_at, run_id
                LIMIT 10
                """);
        assertEquals("idx_state_wake_run", wakeExplain.get("key"));
        assertNotEquals("ALL", wakeExplain.get("type"));
        String wakeExtra = String.valueOf(wakeExplain.get("Extra"));
        assertFalse(
                wakeExtra.contains("Using filesort"), "Wakeup query must avoid filesort for SKIP LOCKED: " + wakeExtra);

        Map<String, Object> gcExplain = jdbc.queryForMap("""
                EXPLAIN SELECT run_id FROM chat_run
                WHERE gc_after IS NOT NULL AND gc_after <= UTC_TIMESTAMP(6)
                ORDER BY gc_after, run_id
                LIMIT 50
                """);
        assertEquals("idx_gc_run", gcExplain.get("key"));
        assertNotEquals("ALL", gcExplain.get("type"));

        Map<String, Object> quotaExplain = jdbc.queryForMap(
                "EXPLAIN SELECT * FROM chat_run_quota WHERE quota_subject = ?", QuotaSubject.forChat(chatId));
        assertEquals("PRIMARY", quotaExplain.get("key"));

        Map<String, Object> historyRunExplain = jdbc.queryForMap(
                "EXPLAIN SELECT id FROM chat_history WHERE memory_id = ? AND run_id = ? ORDER BY id",
                chatId,
                UUID.randomUUID().toString());
        assertEquals("idx_memory_run_id", historyRunExplain.get("key"));
    }

    @Test
    void r01ConcurrentSameClientRequestIdDeduplicatesAndDifferentPayloadReturnsConflict() throws Exception {
        String chatId = "chat-r01-" + shortId();
        String reqId = "client-req-1";
        String bodyHash = hash("hello world");

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(2);
        try {
            Future<RunRepository.AdmitResult> f1 = pool.submit(() -> {
                ready.countDown();
                go.await(5, TimeUnit.SECONDS);
                return runs.admit(admitReq(chatId, DriverKind.FOREGROUND, reqId, bodyHash));
            });
            Future<RunRepository.AdmitResult> f2 = pool.submit(() -> {
                ready.countDown();
                go.await(5, TimeUnit.SECONDS);
                return runs.admit(admitReq(chatId, DriverKind.FOREGROUND, reqId, bodyHash));
            });
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            go.countDown();

            RunRepository.AdmitResult r1 = f1.get(10, TimeUnit.SECONDS);
            RunRepository.AdmitResult r2 = f2.get(10, TimeUnit.SECONDS);
            assertEquals(r1.run().getRunId(), r2.run().getRunId());
            assertTrue(r1.created() ^ r2.created(), "Exactly one caller should create the run");

            Integer count =
                    jdbc.queryForObject("SELECT COUNT(*) FROM chat_run WHERE chat_id = ?", Integer.class, chatId);
            assertEquals(1, count);

            // Different request body with same clientRequestId => conflict (409).
            RunConflictException conflict = assertThrows(
                    RunConflictException.class,
                    () -> runs.admit(admitReq(chatId, DriverKind.FOREGROUND, reqId, hash("different body"))));
            assertEquals("CLIENT_REQUEST_ID_CONFLICT", conflict.errorCode());

            // Advancing scope generation allows a fresh run with the same clientRequestId.
            scopes.advanceGeneration(chatId, null);
            RunRepository.AdmitResult gen2 =
                    runs.admit(admitReq(chatId, DriverKind.FOREGROUND, reqId, hash("different body")));
            assertTrue(gen2.created());
            assertEquals(2L, gen2.run().getGeneration());
            assertNotEquals(r1.run().getRunId(), gen2.run().getRunId());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void r04RollbackInsideTransactionLeavesNoOrphanQuotaOrRunState() {
        String chatId = "chat-r04-" + shortId();
        String subject = QuotaSubject.forChat(chatId);
        quotas.ensureSeeded(subject, () -> new RunQuotaRepository.TextUsageBaseline(100, 1));
        var admitted = runs.admit(admitReq(chatId, DriverKind.FOREGROUND, "req-r04", hash("payload")));

        // Force a SQL failure during claim by inserting a duplicate attemptId beforehand? No, even cleaner:
        // attempt to claim with a quota reservation that exceeds the limit (throws QuotaExhaustedException inside TX2).
        assertThrows(
                QuotaExhaustedException.class,
                () -> runs.claim(
                        admitted.run().getRunId(),
                        Duration.ofSeconds(30),
                        "running",
                        null,
                        null,
                        new RunQuotaRepository.TextReservation(subject, QuotaType.TOKENS, 150, 100, 1),
                        attemptSpec(UUID.randomUUID().toString(), subject)));

        ChatRunRecord unchanged = runs.find(admitted.run().getRunId()).orElseThrow();
        assertEquals(RunState.QUEUED.name(), unchanged.getState());
        assertEquals(0L, unchanged.getClaimEpoch());
        assertEquals(1L, journal.countByRun(admitted.run().getRunId()));

        ChatRunQuota quota = quotas.find(subject).orElseThrow();
        assertEquals(100L, quota.getSettledTokens());
        assertEquals(0L, quota.getReservedTokens());
    }

    @Test
    void r09ExpiredLeaseReclaimIncrementsEpochAndFencesStaleWorkerWhileSettlingUsage() {
        String chatId = "chat-r09-" + shortId();
        String subject = QuotaSubject.forChat(chatId);
        quotas.ensureSeeded(subject, () -> new RunQuotaRepository.TextUsageBaseline(0, 0));
        var admitted = runs.admit(admitReq(chatId, DriverKind.FOREGROUND, "req-r09", hash("hello")));
        String runId = admitted.run().getRunId();

        // Worker A claims (epoch 1).
        String attemptA = UUID.randomUUID().toString();
        var claimA = runs.claim(
                        runId,
                        Duration.ofSeconds(30),
                        "running",
                        null,
                        null,
                        new RunQuotaRepository.TextReservation(subject, QuotaType.TOKENS, 1000, 200, 1),
                        attemptSpec(attemptA, subject))
                .orElseThrow();
        assertEquals(1L, claimA.lease().claimEpoch());

        // Simulate lease expiration in DB.
        jdbc.update(
                "UPDATE chat_run SET lease_until = UTC_TIMESTAMP(6) - INTERVAL 1 SECOND, "
                        + "next_wake_at = UTC_TIMESTAMP(6) - INTERVAL 1 SECOND WHERE run_id = ?",
                runId);
        jdbc.update(
                "UPDATE chat_run_scope SET active_lease_until = UTC_TIMESTAMP(6) - INTERVAL 1 SECOND WHERE chat_id = ?",
                chatId);

        // Worker B reclaims (epoch 2).
        String attemptB = UUID.randomUUID().toString();
        var claimB = runs.claim(
                        runId,
                        Duration.ofSeconds(30),
                        "running",
                        null,
                        null,
                        new RunQuotaRepository.TextReservation(subject, QuotaType.TOKENS, 1000, 200, 1),
                        new RunRepository.AttemptSpec(
                                attemptB,
                                1,
                                2,
                                "gpt-test",
                                hash("cap"),
                                hash("req"),
                                null,
                                subject,
                                "{\"tokens\":200}",
                                RunUsageStatus.PENDING))
                .orElseThrow();
        assertEquals(2L, claimB.lease().claimEpoch());
        assertNotEquals(claimA.lease().claimToken(), claimB.lease().claimToken());

        // Stale Worker A tries to complete: run completion MUST be fenced (committed=false),
        // while its provider usage IS settled in chat_run_attempt + chat_run_quota!
        var staleResult = runs.complete(new RunRepository.CompleteRequest(
                claimA.lease(),
                RunState.SUCCEEDED,
                "succeeded",
                999L,
                null,
                null,
                "{}",
                "{\"tokens\":75}",
                Duration.ofDays(7),
                new RunQuotaRepository.AttemptSettlement(
                        attemptA,
                        RunAttemptState.SUCCEEDED,
                        "prov-A",
                        "{\"total\":75}",
                        75L,
                        1L,
                        200L,
                        1L,
                        RunUsageStatus.SETTLED,
                        null,
                        null),
                null));
        assertFalse(staleResult.committed(), "Stale worker must be fenced by claimEpoch");
        assertEquals(RunState.RUNNING.name(), runs.find(runId).orElseThrow().getState());
        assertNull(runs.find(runId).orElseThrow().getResultMessageId());

        // Worker B completes cleanly.
        var freshResult = runs.complete(new RunRepository.CompleteRequest(
                claimB.lease(),
                RunState.SUCCEEDED,
                "succeeded",
                1001L,
                null,
                null,
                "{}",
                "{\"tokens\":125}",
                Duration.ofDays(7),
                new RunQuotaRepository.AttemptSettlement(
                        attemptB,
                        RunAttemptState.SUCCEEDED,
                        "prov-B",
                        "{\"total\":125}",
                        125L,
                        1L,
                        200L,
                        1L,
                        RunUsageStatus.SETTLED,
                        null,
                        null),
                null));
        assertTrue(freshResult.committed());
        assertEquals(RunState.SUCCEEDED.name(), freshResult.run().getState());
        assertEquals(1001L, freshResult.run().getResultMessageId());
        assertNull(freshResult.run().getNextWakeAt());

        // Both attempts' usage settled cleanly: 75 + 125 = 200 settled tokens, 0 reserved.
        ChatRunQuota finalQuota = quotas.find(subject).orElseThrow();
        assertEquals(200L, finalQuota.getSettledTokens());
        assertEquals(2L, finalQuota.getSettledMessages());
        assertEquals(0L, finalQuota.getReservedTokens());
        assertEquals(0L, finalQuota.getReservedMessages());
    }

    @Test
    void r12ZeroToolForegroundLifecycleUsesExactlyThreeWriteTransactionsAndAtMostFiveEvents() {
        String chatId = "chat-r12-" + shortId();
        String subject = QuotaSubject.forChat(chatId);
        quotas.ensureSeeded(subject, () -> new RunQuotaRepository.TextUsageBaseline(0, 0));

        txManager.reset();

        // TX1: Admit
        var admitted = runs.admit(admitReq(chatId, DriverKind.FOREGROUND, "req-r12", hash("hi there")));
        String runId = admitted.run().getRunId();
        assertNull(admitted.run().getRequestRef(), "Pure foreground chat must skip FileStore request_ref write");

        // TX2: Claim + O(1) reserve + attempt + started
        String attemptId = UUID.randomUUID().toString();
        var claimed = runs.claim(
                        runId,
                        Duration.ofSeconds(30),
                        "running",
                        null,
                        101L,
                        new RunQuotaRepository.TextReservation(subject, QuotaType.TOKENS, 5000, 300, 1),
                        attemptSpec(attemptId, subject))
                .orElseThrow();

        // TX3: Complete + O(1) settle + terminal
        var completed = runs.complete(new RunRepository.CompleteRequest(
                claimed.lease(),
                RunState.SUCCEEDED,
                "succeeded",
                102L,
                null,
                null,
                "{}",
                "{\"totalTokens\":120}",
                Duration.ofDays(7),
                new RunQuotaRepository.AttemptSettlement(
                        attemptId,
                        RunAttemptState.SUCCEEDED,
                        "prov-1",
                        "{\"totalTokens\":120}",
                        120L,
                        1L,
                        300L,
                        1L,
                        RunUsageStatus.SETTLED,
                        null,
                        null),
                null));

        assertTrue(completed.committed());
        assertEquals(
                3, txManager.count(), "Pure 0-tool foreground lifecycle must execute in exactly 3 SQL transactions");
        long eventCount = journal.countByRun(runId);
        assertTrue(eventCount <= 5 && eventCount == 3, "Expected <= 5 lifecycle events, got " + eventCount);
        var events = journal.listAfterSeq(runId, 0, RunEventVisibility.PUBLIC, 10);
        assertEquals(
                List.of("run.queued", "run.started", "run.terminal"),
                events.stream().map(e -> e.getEventType()).toList());
    }

    @Test
    void b05QuotaLazySeedsOnceAndRunsFiftyReserveSettleCyclesInO1WithZeroExtraScans() {
        String chatId = "chat-b05-" + shortId();
        String subject = QuotaSubject.forChat(chatId);
        AtomicInteger baselineScans = new AtomicInteger();

        // Simulate 1,000-message historical baseline scanned once outside write lock.
        ChatRunQuota seeded = quotas.ensureSeeded(subject, () -> {
            baselineScans.incrementAndGet();
            return new RunQuotaRepository.TextUsageBaseline(50_000L, 1_000L);
        });
        assertEquals((byte) 1, seeded.getSeeded());
        assertEquals(1, baselineScans.get());

        // 50 consecutive turns: ensureSeeded MUST NOT re-invoke baseline scan; reserve/settle are O(1) single-row ops.
        for (int i = 0; i < 50; i++) {
            quotas.ensureSeeded(subject, () -> {
                baselineScans.incrementAndGet();
                return new RunQuotaRepository.TextUsageBaseline(999_999L, 999_999L);
            });
            var admitted = runs.admit(admitReq(chatId, DriverKind.FOREGROUND, "b05-req-" + i, hash("msg-" + i)));
            String attemptId = UUID.randomUUID().toString();
            var claimed = runs.claim(
                            admitted.run().getRunId(),
                            Duration.ofSeconds(30),
                            "running",
                            null,
                            null,
                            new RunQuotaRepository.TextReservation(subject, QuotaType.TOKENS, 200_000L, 100L, 1L),
                            attemptSpec(attemptId, subject))
                    .orElseThrow();
            var settlement = new RunQuotaRepository.AttemptSettlement(
                    attemptId,
                    RunAttemptState.SUCCEEDED,
                    "prov-" + i,
                    "{\"totalTokens\":40}",
                    40L,
                    1L,
                    100L,
                    1L,
                    RunUsageStatus.SETTLED,
                    null,
                    null);
            assertTrue(runs.complete(new RunRepository.CompleteRequest(
                            claimed.lease(),
                            RunState.SUCCEEDED,
                            "succeeded",
                            null,
                            null,
                            null,
                            "{}",
                            "{\"totalTokens\":40}",
                            Duration.ofDays(7),
                            settlement,
                            null))
                    .committed());
            // Duplicate settlement for the same attemptId MUST be a no-op (no double counting).
            assertFalse(quotas.settleAttempt(settlement));
            // Release foreground active slot once cleanup/settlement completes (T03).
            assertTrue(scopes.releaseActiveRun(chatId, admitted.run().getRunId()));
        }

        assertEquals(1, baselineScans.get(), "Baseline conversationUsage scan must run ONLY ONCE across 50 turns");
        ChatRunQuota finalQuota = quotas.find(subject).orElseThrow();
        assertEquals(50_000L + 50 * 40L, finalQuota.getSettledTokens());
        assertEquals(1_000L + 50L, finalQuota.getSettledMessages());
        assertEquals(0L, finalQuota.getReservedTokens());
        assertEquals(0L, finalQuota.getReservedMessages());
    }

    @Test
    void skipLockedWakeupSelectsDisjointTaskRunsConcurrently() throws Exception {
        // Ensure prior test rows are not wakeable so we observe our exact 2 task runs cleanly.
        jdbc.update("UPDATE chat_run SET next_wake_at = NULL WHERE driver IN ('TASK', 'LIVE_DELEGATION')");
        String chatId = "chat-skip-" + shortId();
        var r1 = runs.admit(admitReq(chatId, DriverKind.TASK, "skip-1", hash("t1")));
        var r2 = runs.admit(admitReq(chatId, DriverKind.TASK, "skip-2", hash("t2")));
        String id1 = r1.run().getRunId();
        String id2 = r2.run().getRunId();

        // Hold a FOR UPDATE SKIP LOCKED row on connection 1 (READ COMMITTED, matching T01)
        // while connection 2 executes the exact production wakeup query and gets the second run.
        try (Connection c1 = dataSource.getConnection();
                Connection c2 = dataSource.getConnection()) {
            c1.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            c2.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            c1.setAutoCommit(false);
            c2.setAutoCommit(false);
            String first;
            String second;
            String query = """
                    SELECT run_id FROM chat_run
                    WHERE state IN ('QUEUED', 'RETRY_WAIT', 'RUNNING', 'WAITING_APPROVAL', 'WAITING_EXTERNAL')
                      AND driver IN ('TASK', 'LIVE_DELEGATION')
                      AND next_wake_at IS NOT NULL
                      AND next_wake_at <= UTC_TIMESTAMP(6)
                    ORDER BY next_wake_at, run_id
                    LIMIT 1
                    FOR UPDATE SKIP LOCKED
                    """;
            try (var ps1 = c1.prepareStatement(query);
                    var rs1 = ps1.executeQuery()) {
                assertTrue(rs1.next());
                first = rs1.getString(1);
            }
            try (var ps2 = c2.prepareStatement(query);
                    var rs2 = ps2.executeQuery()) {
                assertTrue(rs2.next());
                second = rs2.getString(1);
            }
            c1.commit();
            c2.commit();
            assertNotEquals(first, second, "FOR UPDATE SKIP LOCKED must assign disjoint runs to concurrent workers");
            assertTrue((first.equals(id1) && second.equals(id2)) || (first.equals(id2) && second.equals(id1)));
        }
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
