package fun.freechat;

import static fun.freechat.util.TestCommonUtils.MYSQL_IMAGE;
import static org.junit.jupiter.api.Assertions.*;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import fun.freechat.mapper.ChatHarnessGcMapper;
import fun.freechat.mapper.ChatLiveCoordinationMapper;
import fun.freechat.mapper.ChatRunCoordinationMapper;
import fun.freechat.mapper.ChatTaskCoordinationMapper;
import fun.freechat.model.ChatLiveSegment;
import fun.freechat.model.ChatLiveSession;
import fun.freechat.model.ChatRunDelivery;
import fun.freechat.model.ChatRunRecord;
import fun.freechat.service.chat.harness.DriverKind;
import fun.freechat.service.chat.harness.HarnessGarbageCollector;
import fun.freechat.service.chat.harness.HarnessMetrics;
import fun.freechat.service.chat.harness.HarnessProperties;
import fun.freechat.service.chat.harness.QuotaSubject;
import fun.freechat.service.chat.harness.RunQuotaRepository;
import fun.freechat.service.chat.harness.RunScopeRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.ibatis.logging.nologging.NoLoggingImpl;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Slice C7 real MySQL 9.4 integration tests covering X01 (batched index-backed GC via idx_timestamp_run,
 * idx_gc_delivery, and idx_gc_run; generation barrier + quota preservation) and §15 low-cardinality observability.
 */
@Testcontainers
@Timeout(90)
class HarnessC7GcAndMetricsIT {

    @Container
    private static final MySQLContainer<?> MYSQL = new MySQLContainer<>(MYSQL_IMAGE)
            .withUsername("root")
            .withDatabaseName("freechat")
            .withInitScript("sql/schema.sql");

    private static HikariDataSource dataSource;
    private static DataSourceTransactionManager txManager;
    private static JdbcTemplate jdbc;
    private static ChatRunCoordinationMapper runMapper;
    private static ChatTaskCoordinationMapper taskMapper;
    private static ChatLiveCoordinationMapper liveMapper;
    private static ChatHarnessGcMapper gcMapper;
    private static RunScopeRepository scopes;
    private static RunQuotaRepository quotas;

    @BeforeAll
    static void setUp() throws Exception {
        HikariConfig cfg = new HikariConfig();
        cfg.setJdbcUrl(MYSQL.getJdbcUrl());
        cfg.setUsername(MYSQL.getUsername());
        cfg.setPassword(MYSQL.getPassword());
        cfg.setMaximumPoolSize(16);
        dataSource = new HikariDataSource(cfg);
        txManager = new DataSourceTransactionManager(dataSource);
        jdbc = new JdbcTemplate(dataSource);

        Configuration mybatisCfg = new Configuration();
        mybatisCfg.setLogImpl(NoLoggingImpl.class);
        mybatisCfg.addMapper(ChatRunCoordinationMapper.class);
        mybatisCfg.addMapper(ChatTaskCoordinationMapper.class);
        mybatisCfg.addMapper(ChatLiveCoordinationMapper.class);
        mybatisCfg.addMapper(ChatHarnessGcMapper.class);

        SqlSessionFactoryBean factory = new SqlSessionFactoryBean();
        factory.setDataSource(dataSource);
        factory.setConfiguration(mybatisCfg);
        SqlSessionTemplate template = new SqlSessionTemplate(factory.getObject());
        runMapper = template.getMapper(ChatRunCoordinationMapper.class);
        taskMapper = template.getMapper(ChatTaskCoordinationMapper.class);
        liveMapper = template.getMapper(ChatLiveCoordinationMapper.class);
        gcMapper = template.getMapper(ChatHarnessGcMapper.class);
        scopes = new RunScopeRepository(runMapper, txManager);
        quotas = new RunQuotaRepository(runMapper, txManager);
    }

    @AfterAll
    static void tearDown() {
        if (dataSource != null) {
            dataSource.close();
        }
    }

    @Test
    void x01IndexBackedBatchedGcPreservesActiveRunsAndQuotaAndUsesAllThreeGcIndexes() {
        Instant now = Instant.parse("2026-12-24T00:00:00Z");
        Clock fixedClock = Clock.fixed(now, ZoneOffset.UTC);
        LocalDateTime nowUtc = LocalDateTime.ofInstant(now, ZoneOffset.UTC);
        LocalDateTime expiredGc = nowUtc.minusHours(2);
        LocalDateTime futureGc = nowUtc.plusDays(3);
        LocalDateTime oldEventTs = nowUtc.minusDays(10);
        LocalDateTime recentEventTs = nowUtc.minusHours(1);

        String chatId = "chat-gc-" + UUID.randomUUID().toString().substring(0, 6);
        scopes.ensureActive(chatId, "user-gc", "char-gc");
        String quotaSubject = QuotaSubject.forChat(chatId);
        quotas.ensureSeeded(quotaSubject, () -> new RunQuotaRepository.TextUsageBaseline(500L, 10L));

        // Seed 3 expired terminal runs (one with a chat_live_session + chat_live_segment) and 1 active run
        // (gc_after=NULL)
        // plus 1 future-gc terminal run
        String expiredRun1 = UUID.randomUUID().toString();
        String expiredRun2 = UUID.randomUUID().toString();
        String expiredRun3 = UUID.randomUUID().toString();
        String activeRun = UUID.randomUUID().toString();
        String futureRun = UUID.randomUUID().toString();

        insertRun(expiredRun1, chatId, "SUCCEEDED", expiredGc, nowUtc);
        insertRun(expiredRun2, chatId, "FAILED", expiredGc, nowUtc);
        insertRun(expiredRun3, chatId, "CANCELLED", expiredGc, nowUtc);
        insertRun(activeRun, chatId, "RUNNING", null, nowUtc);
        insertRun(futureRun, chatId, "SUCCEEDED", futureGc, nowUtc);

        // Attach a live session + segment to expiredRun1
        String liveId = UUID.randomUUID().toString();
        liveMapper.insertSession(new ChatLiveSession()
                .withLiveId(liveId)
                .withRunId(expiredRun1)
                .withChatId(chatId)
                .withGeneration(1L)
                .withConnectionGeneration(1L)
                .withClientRequestId("req-gc-live")
                .withRequestHash("a".repeat(64))
                .withProvider("open_ai")
                .withModelId("[open_ai]gpt-live-1.2|live")
                .withState("CLOSED_CONFIRMED")
                .withCapabilityHash("b".repeat(64))
                .withPromptBinding("{}")
                .withConsentVersion("v1")
                .withAudioInput((byte) 1)
                .withVideoInput((byte) 0)
                .withScreenInput((byte) 0)
                .withBillingMode("CREATOR_QUOTA")
                .withUsageSeconds(new BigDecimal("12.000"))
                .withUsageStatus("confirmed")
                .withReservedSliceSeconds(new BigDecimal("60.000"))
                .withQuotaSubject("live-user:user-gc")
                .withChatQuotaSubject("live-chat:" + chatId)
                .withQuotaReleased((byte) 1)
                .withLastProviderSeq(1L)
                .withDeadline(nowUtc));
        liveMapper.batchUpsertSegments(List.of(new ChatLiveSegment()
                .withLiveId(liveId)
                .withSegmentSeq(1L)
                .withDirection("in")
                .withStartMs(0L)
                .withEndMs(1000L)
                .withTextRef("hello gc")
                .withTextHash("c".repeat(64))
                .withSegmentState("SEALED")
                .withTranscriptRevision(1L)
                .withPlaybackState("unknown")));

        // Seed expired and recent chat_run_event rows on activeRun
        jdbc.update("""
                INSERT INTO chat_run_event
                    (run_id, seq, event_key, event_type, schema_version, visibility, payload, timestamp, gmt_create, gmt_modified)
                VALUES (?, ?, ?, ?, 2, 'PUBLIC', '{}', ?, ?, ?)""", activeRun, 1L, "ev-old", "run.queued", oldEventTs, oldEventTs, oldEventTs);
        jdbc.update("""
                INSERT INTO chat_run_event
                    (run_id, seq, event_key, event_type, schema_version, visibility, payload, timestamp, gmt_create, gmt_modified)
                VALUES (?, ?, ?, ?, 2, 'PUBLIC', '{}', ?, ?, ?)""", activeRun, 2L, "ev-recent", "run.started", recentEventTs, recentEventTs, recentEventTs);

        // Seed 1 expired delivery and 1 non-expired delivery
        String expiredDelId = UUID.randomUUID().toString();
        String futureDelId = UUID.randomUUID().toString();
        taskMapper.insertDeliveryIgnore(new ChatRunDelivery()
                .withDeliveryId(expiredDelId)
                .withSourceRunId(expiredRun2)
                .withTargetVersion(1L)
                .withChatId(chatId)
                .withGeneration(1L)
                .withDestination("TEXT")
                .withResultHash("d".repeat(64))
                .withPayloadRef("old")
                .withState("DELIVERED")
                .withDueAt(expiredGc)
                .withGcAfter(expiredGc)
                .withGmtCreate(expiredGc)
                .withGmtModified(expiredGc));
        taskMapper.insertDeliveryIgnore(new ChatRunDelivery()
                .withDeliveryId(futureDelId)
                .withSourceRunId(futureRun)
                .withTargetVersion(1L)
                .withChatId(chatId)
                .withGeneration(1L)
                .withDestination("TEXT")
                .withResultHash("e".repeat(64))
                .withPayloadRef("keep")
                .withState("DELIVERED")
                .withDueAt(nowUtc)
                .withGcAfter(futureGc)
                .withGmtCreate(nowUtc)
                .withGmtModified(nowUtc));

        // Verify EXPLAIN plans use the 3 dedicated GC indexes with ZERO filesort
        assertIndexUsedNoFilesort(
                "EXPLAIN SELECT run_id FROM chat_run WHERE gc_after IS NOT NULL AND gc_after <= UTC_TIMESTAMP(6) ORDER BY gc_after ASC, run_id ASC LIMIT 10",
                "idx_gc_run");
        assertIndexUsedNoFilesort(
                "EXPLAIN SELECT delivery_id FROM chat_run_delivery WHERE gc_after IS NOT NULL AND gc_after <= UTC_TIMESTAMP(6) ORDER BY gc_after ASC, delivery_id ASC LIMIT 10",
                "idx_gc_delivery");
        assertIndexUsedNoFilesort(
                "EXPLAIN SELECT run_id FROM chat_run_event WHERE timestamp <= UTC_TIMESTAMP(6) ORDER BY timestamp ASC, run_id ASC LIMIT 10",
                "idx_timestamp_run");

        // Advance scope generation barrier (X01 clear/delete barrier)
        long newGen = scopes.advanceGeneration(chatId, null).orElseThrow().getGeneration();
        assertEquals(2L, newGen);

        // Run bounded batch GC with batchSize=2 (verify bounding!) then second sweep for remainder
        HarnessProperties props = new HarnessProperties();
        HarnessGarbageCollector gc = new HarnessGarbageCollector(gcMapper, props, txManager, fixedClock);

        var pass1 = gc.sweepOnce(2);
        assertEquals(1, pass1.eventsDeleted(), "Should delete only old event (>7d retention)");
        assertEquals(1, pass1.deliveriesDeleted(), "Should delete only expired delivery");
        assertEquals(2, pass1.runsDeleted(), "Batch size 2 must bound run deletion to 2");

        var pass2 = gc.sweepOnce(2);
        assertEquals(0, pass2.eventsDeleted());
        assertEquals(0, pass2.deliveriesDeleted());
        assertEquals(1, pass2.runsDeleted(), "Second sweep deletes the 3rd expired run");

        // Verify expired rows & live child rows are gone, while activeRun, futureRun, recent event, future delivery,
        // AND chat_run_quota usage ledger are ALL preserved!
        assertTrue(runMapper.findRun(expiredRun1).isEmpty());
        assertTrue(runMapper.findRun(expiredRun2).isEmpty());
        assertTrue(runMapper.findRun(expiredRun3).isEmpty());
        assertTrue(liveMapper.findSession(liveId).isEmpty());
        assertTrue(liveMapper.listSegments(liveId).isEmpty());
        assertTrue(taskMapper.findDelivery(expiredDelId).isEmpty());

        assertTrue(runMapper.findRun(activeRun).isPresent(), "Active run (gc_after=NULL) MUST NOT be GC'd");
        assertTrue(runMapper.findRun(futureRun).isPresent(), "Non-expired terminal run MUST NOT be GC'd");
        assertTrue(taskMapper.findDelivery(futureDelId).isPresent(), "Non-expired delivery MUST NOT be GC'd");
        Integer remainingEvents =
                jdbc.queryForObject("SELECT COUNT(*) FROM chat_run_event WHERE run_id = ?", Integer.class, activeRun);
        assertEquals(1, remainingEvents, "Recent event MUST be kept");
        assertEquals(500L, quotas.find(quotaSubject).orElseThrow().getSettledTokens(), "Quota ledger MUST survive GC");
    }

    @Test
    void metricsEnforceLowCardinalityAndRecordPromptCacheHitRatioAndMicrometerCounters() {
        HarnessMetrics metrics = new HarnessMetrics();
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        metrics.setBackend(new HarnessMetrics.BackendRecorder() {
            @Override
            public void increment(String metricName, double amount, Map<String, String> tags) {
                var builder = io.micrometer.core.instrument.Counter.builder(metricName);
                tags.forEach(builder::tag);
                builder.register(registry).increment(amount);
            }

            @Override
            public void recordTimer(String metricName, Duration duration, Map<String, String> tags) {
                var builder = io.micrometer.core.instrument.Timer.builder(metricName);
                tags.forEach(builder::tag);
                builder.register(registry).record(duration);
            }

            @Override
            public void recordDistribution(String metricName, double value, Map<String, String> tags) {
                var builder = io.micrometer.core.instrument.DistributionSummary.builder(metricName);
                tags.forEach(builder::tag);
                builder.register(registry).record(value);
            }
        });

        // High-cardinality labels MUST be rejected (§15)
        assertThrows(IllegalArgumentException.class, () -> HarnessMetrics.validateTags(Map.of("chatId", "c-123")));
        assertThrows(IllegalArgumentException.class, () -> HarnessMetrics.validateTags(Map.of("userId", "u-123")));
        assertThrows(IllegalArgumentException.class, () -> HarnessMetrics.validateTags(Map.of("runId", "r-123")));

        metrics.recordStageLatency("prompt_compile", "FOREGROUND", Duration.ofMillis(12));
        metrics.recordPromptCacheUsage("PREFIX_CACHED", 1000L, 750L);
        metrics.recordWakeupLatency("redis", Duration.ofMillis(18));
        metrics.recordUnknownAction("TASK");
        metrics.recordLiveClose("CLOSED_UNCONFIRMED", "CREATOR_QUOTA", 121.5d);

        assertEquals(0.75d, metrics.promptCacheHitRatio(), 0.0001d);
        assertEquals(1L, metrics.counterValue("unknown.actions"));
        assertEquals(1L, metrics.counterValue("live.close.CLOSED_UNCONFIRMED"));
        assertNotNull(registry.find("freechat.harness.stage.latency").timer());
        assertEquals(
                750.0d,
                registry.find("freechat.harness.prompt.cached_tokens").counter().count(),
                0.01d);
    }

    private void insertRun(String runId, String chatId, String state, LocalDateTime gcAfter, LocalDateTime nowUtc) {
        runMapper.insertRun(new ChatRunRecord()
                .withRunId(runId)
                .withRootRunId(runId)
                .withChatId(chatId)
                .withUserId("user-gc")
                .withCharacterUid("char-gc")
                .withBackendId("b-gc")
                .withGeneration(1L)
                .withDriver(DriverKind.FOREGROUND.name())
                .withState(state)
                .withPhase("test")
                .withTargetVersion(1L)
                .withRevision(0L)
                .withRetryCount(0)
                .withClaimEpoch(1L)
                .withClientRequestId("req-" + runId)
                .withRequestHash("f".repeat(64))
                .withDeadline(nowUtc.plusMinutes(10))
                .withPromptBinding("{}")
                .withBudgetLimits("{}")
                .withBudgetReserved("{}")
                .withBudgetReported("{}")
                .withLastSeq(0L)
                .withGcAfter(gcAfter)
                .withGmtCreate(nowUtc)
                .withGmtModified(nowUtc));
    }

    private void assertIndexUsedNoFilesort(String explainSql, String expectedIndex) {
        List<Map<String, Object>> plan = jdbc.queryForList(explainSql);
        assertFalse(plan.isEmpty());
        String key = String.valueOf(plan.getFirst().get("key"));
        String extra = String.valueOf(plan.getFirst().get("Extra"));
        assertEquals(
                expectedIndex,
                key,
                "Expected index " + expectedIndex + " for: " + explainSql + " (extra=" + extra + ")");
        assertFalse(extra.contains("Using filesort"), "GC query MUST NOT filesort: " + extra);
    }
}
