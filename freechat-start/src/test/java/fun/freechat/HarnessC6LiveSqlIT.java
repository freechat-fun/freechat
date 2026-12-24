package fun.freechat;

import static fun.freechat.util.TestCommonUtils.MYSQL_IMAGE;
import static org.junit.jupiter.api.Assertions.*;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import fun.freechat.api.dto.CharacterBackendDetailsDTO;
import fun.freechat.api.dto.ChatSessionDTO;
import fun.freechat.api.dto.MemoryUsageDTO;
import fun.freechat.mapper.CharacterBackendMapper;
import fun.freechat.mapper.ChatContextMapper;
import fun.freechat.mapper.ChatLiveCoordinationMapper;
import fun.freechat.mapper.ChatRunCoordinationMapper;
import fun.freechat.mapper.ChatTaskCoordinationMapper;
import fun.freechat.model.CharacterBackend;
import fun.freechat.model.ChatContext;
import fun.freechat.model.ChatLiveSession;
import fun.freechat.model.PromptTask;
import fun.freechat.service.ai.AiApiKeyService;
import fun.freechat.service.ai.CloseableAiApiKey;
import fun.freechat.service.character.CharacterService;
import fun.freechat.service.chat.ChatContextService;
import fun.freechat.service.chat.MemoryUsage;
import fun.freechat.service.chat.harness.HarnessProperties;
import fun.freechat.service.chat.harness.QuotaSubject;
import fun.freechat.service.chat.harness.RunEventBus;
import fun.freechat.service.chat.harness.RunEventEnvelope;
import fun.freechat.service.chat.harness.RunJournal;
import fun.freechat.service.chat.harness.RunQuotaRepository;
import fun.freechat.service.chat.harness.RunRepository;
import fun.freechat.service.chat.harness.RunScopeRepository;
import fun.freechat.service.chat.live.LiveBillingMode;
import fun.freechat.service.chat.live.LiveCapabilityCatalog;
import fun.freechat.service.chat.live.LiveCoordinator;
import fun.freechat.service.chat.live.LiveCredentialResolver;
import fun.freechat.service.chat.live.LiveEndpointValidator;
import fun.freechat.service.chat.live.LiveException;
import fun.freechat.service.chat.live.LiveParams;
import fun.freechat.service.chat.live.LiveProperties;
import fun.freechat.service.chat.live.LiveProviderAdapter;
import fun.freechat.service.chat.live.LiveSessionState;
import fun.freechat.service.chat.live.TranscriptAssembler;
import fun.freechat.service.prompt.PromptTaskService;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.Statement;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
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
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Real MySQL 9.4 integration tests for Slice C6 (S3 Live schema + incremental upgrade, EXPLAIN index check,
 * L01, L02, L05, L06, L07, L10, L12, L13).
 */
@Testcontainers
@Timeout(90)
class HarnessC6LiveSqlIT {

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
    private static CharacterBackendMapper backendMapper;
    private static ChatContextMapper contextMapper;
    private static RunScopeRepository scopes;
    private static RunQuotaRepository quotas;
    private static RunJournal journal;
    private static RunRepository runs;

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
        mybatisCfg.addMapper(CharacterBackendMapper.class);
        mybatisCfg.addMapper(ChatContextMapper.class);

        SqlSessionFactoryBean factory = new SqlSessionFactoryBean();
        factory.setDataSource(dataSource);
        factory.setConfiguration(mybatisCfg);
        SqlSessionTemplate template = new SqlSessionTemplate(factory.getObject());
        runMapper = template.getMapper(ChatRunCoordinationMapper.class);
        taskMapper = template.getMapper(ChatTaskCoordinationMapper.class);
        liveMapper = template.getMapper(ChatLiveCoordinationMapper.class);
        backendMapper = template.getMapper(CharacterBackendMapper.class);
        contextMapper = template.getMapper(ChatContextMapper.class);

        scopes = new RunScopeRepository(runMapper, txManager);
        quotas = new RunQuotaRepository(runMapper, txManager);
        journal = new RunJournal(runMapper, txManager);
        runs = new RunRepository(runMapper, scopes, journal, quotas, txManager);
    }

    @AfterAll
    static void tearDown() {
        if (dataSource != null) {
            dataSource.close();
        }
    }

    @Test
    void s3IncrementalMigrationAndExplainIndexesHaveZeroFilesort() throws Exception {
        // Verify incremental upgrade SQL applies cleanly on a pre-S3 database
        try (Connection conn = dataSource.getConnection();
                Statement st = conn.createStatement()) {
            st.execute("CREATE DATABASE freechat_s3_upgrade");
            st.execute("USE freechat_s3_upgrade");
            st.execute("""
                    CREATE TABLE character_backend (
                      backend_id varchar(32) NOT NULL PRIMARY KEY,
                      tts_speaker_type varchar(8) DEFAULT 'idx'
                    ) ENGINE=InnoDB""");
            st.execute("""
                    CREATE TABLE chat_context (
                      chat_id varchar(32) NOT NULL PRIMARY KEY,
                      quota_type varchar(16) DEFAULT 'none'
                    ) ENGINE=InnoDB""");
            String s3Sql = new ClassPathResource("sql/upgrade-chat-harness-s3.sql")
                    .getContentAsString(StandardCharsets.UTF_8)
                    .replace("USE `freechat`;", "USE `freechat_s3_upgrade`;");
            for (String stmt : s3Sql.split(";")) {
                String trimmed = stmt.replaceAll("(?m)^--.*$", "").trim();
                if (!trimmed.isEmpty()) {
                    st.execute(trimmed);
                }
            }
            st.execute("DROP DATABASE freechat_s3_upgrade");
            st.execute("USE freechat");
        }

        // Verify EXPLAIN on findExpiredLeaseSessions uses idx_lease_state with zero filesort
        List<Map<String, Object>> plan = jdbc.queryForList("""
                EXPLAIN SELECT * FROM chat_live_session
                WHERE state IN ('CREATING', 'ACTIVE', 'IDLE', 'CLOSE_REQUESTED')
                  AND lease_until IS NOT NULL
                  AND lease_until <= UTC_TIMESTAMP(6)
                ORDER BY lease_until ASC, live_id ASC
                LIMIT 10
                FOR UPDATE SKIP LOCKED""");
        assertFalse(plan.isEmpty());
        String key = String.valueOf(plan.getFirst().get("key"));
        String extra = String.valueOf(plan.getFirst().get("Extra"));
        assertTrue(
                "idx_lease_state".equals(key) || extra.contains("Empty table") || extra.contains("Impossible"),
                "Expected idx_lease_state or empty-table short-circuit, got key=" + key + ", extra=" + extra);
        assertFalse(extra.contains("Using filesort"), "Lease recovery query MUST NOT filesort: " + extra);
    }

    @Test
    void l01SidebandRequiredNoSecretLeakToClientAndRejectsLeakingAdapter() {
        var harness = new LiveHarness();
        String chatId =
                harness.seedChat("u-l01", "c-l01", "b-l01", true, 300L, "seconds", "sk-creator-secret-01", null);

        // 1. Adapter that tries to leak long-lived secret -> rejected and quota released
        harness.adapter.leakSecretOnConnect.set(true);
        LiveException leaked = assertThrows(
                LiveException.class,
                () -> harness.coordinator.admit(new LiveCoordinator.AdmitLiveRequest(
                        chatId, "u-l01", "req-leak", "v1", "v=0", true, false, false)));
        assertEquals("LIVE_PROTOCOL_UNSUPPORTED", leaked.errorCode());
        assertEquals(
                0, quotas.find(QuotaSubject.forLiveUser("u-l01")).orElseThrow().getActiveLiveConnections());

        // 2. Normal connect returns ephemeral token only, NEVER the long-lived secret
        harness.adapter.leakSecretOnConnect.set(false);
        harness.adapter.sidebandActive.set(false); // WebRTC ok, sideband refused
        var resNoSideband = harness.coordinator.admit(
                new LiveCoordinator.AdmitLiveRequest(chatId, "u-l01", "req-nosb", "v1", "v=0", true, false, false));
        assertNotEquals("sk-creator-secret-01", resNoSideband.clientMaterial().ephemeralToken());
        assertFalse(resNoSideband.clientMaterial().sidebandActive());

        // Without active sideband, side-effect delegation MUST be refused (L01)
        LiveException noSideband = assertThrows(
                LiveException.class,
                () -> harness.coordinator.handleDelegationCreated(
                        resNoSideband.liveId(), "del-1", "book flights", 0L, 1000L));
        assertEquals("LIVE_PROTOCOL_UNSUPPORTED", noSideband.errorCode());

        harness.coordinator.onProviderSessionClosed(resNoSideband.liveId(), new BigDecimal("2.000"), "done");
    }

    @Test
    void l02L05L06DelegationDedupClarificationStaleConnectionAppendCapAndUnknownAck() {
        var harness = new LiveHarness();
        String chatId = harness.seedChat("u-l02", "c-l02", "b-l02", true, 600L, "seconds", "sk-creator-02", null);

        var conn1 = harness.coordinator.admit(
                new LiveCoordinator.AdmitLiveRequest(chatId, "u-l02", "req-1", "v1", "v=0", true, false, false));
        assertEquals(1L, conn1.connectionGeneration());
        assertEquals(LiveSessionState.ACTIVE, conn1.state());

        // Blank goal -> asks clarification via THINKING, spawns 0 tasks
        var clarified = harness.coordinator.handleDelegationCreated(conn1.liveId(), "del-blank", "   ", 0L, 500L);
        assertTrue(clarified.isEmpty());
        assertEquals(1, harness.adapter.appends.size());
        assertEquals(
                LiveProviderAdapter.AppendKind.THINKING,
                harness.adapter.appends.getFirst().kind());

        // Duplicate delegationId -> maps to the EXACT SAME LIVE_DELEGATION task (L02)
        var taskA = harness.coordinator
                .handleDelegationCreated(conn1.liveId(), "del-42", "Summarize recent messages", 1000L, 2000L)
                .orElseThrow();
        var taskB = harness.coordinator
                .handleDelegationCreated(conn1.liveId(), "del-42", "Summarize recent messages", 1000L, 2000L)
                .orElseThrow();
        assertEquals(taskA, taskB);

        // L06: > 500 tokens append rejected without sending to provider
        int beforeAppends = harness.adapter.appends.size();
        LiveException tooLarge = assertThrows(
                LiveException.class,
                () -> harness.coordinator.appendToSession(
                        conn1.liveId(), LiveProviderAdapter.AppendKind.COMMENTARY, "字".repeat(501)));
        assertEquals("LIVE_APPEND_TOO_LARGE", tooLarge.errorCode());
        assertEquals(beforeAppends, harness.adapter.appends.size());

        // L06: Lost ACK on non-idempotent commentary marks delivery UNKNOWN without blind replay
        harness.adapter.ackAppends.set(false);
        var lostAck = harness.coordinator.deliverTaskResultToLive(
                conn1.liveId(),
                conn1.connectionGeneration(),
                taskA,
                1L,
                "del-42",
                LiveProviderAdapter.AppendKind.COMMENTARY,
                "Here is your summary.");
        assertFalse(lostAck.delivered());
        assertEquals("UNKNOWN", lostAck.state());
        harness.adapter.ackAppends.set(true);

        // L04/L05: Independent controls: stopPlayback & mute do NOT cancel background task; modifyTask advances version
        var stopRes = harness.coordinator.control(
                chatId,
                "u-l02",
                conn1.liveId(),
                new LiveCoordinator.ControlCommand(
                        "cmd-1", 1L, LiveCoordinator.ControlAction.STOP_PLAYBACK, null, null, null, null, null));
        assertTrue(stopRes.accepted());
        assertEquals(1, harness.adapter.stopPlaybackCount.get());
        assertEquals("QUEUED", runMapper.findRun(taskA).orElseThrow().getState());

        var modRes = harness.coordinator.control(
                chatId,
                "u-l02",
                conn1.liveId(),
                new LiveCoordinator.ControlCommand(
                        "cmd-2",
                        1L,
                        LiveCoordinator.ControlAction.MODIFY_TASK,
                        null,
                        taskA,
                        1L,
                        "Revised budget goal",
                        null));
        assertTrue(modRes.accepted());
        assertEquals(2L, runMapper.findRun(taskA).orElseThrow().getTargetVersion());

        // Close conn1 with CONTINUE policy, then reconnect as conn2 -> stale conn1 result rejected as SUPERSEDED
        harness.coordinator.control(
                chatId,
                "u-l02",
                conn1.liveId(),
                new LiveCoordinator.ControlCommand(
                        "cmd-3",
                        1L,
                        LiveCoordinator.ControlAction.CLOSE,
                        null,
                        null,
                        null,
                        null,
                        LiveCoordinator.BackgroundPolicy.CONTINUE));
        harness.coordinator.onProviderSessionClosed(conn1.liveId(), new BigDecimal("10.000"), "user_closed");
        assertEquals(
                "QUEUED", runMapper.findRun(taskA).orElseThrow().getState(), "CONTINUE policy must keep task running");

        var conn2 = harness.coordinator.admit(
                new LiveCoordinator.AdmitLiveRequest(chatId, "u-l02", "req-2", "v1", "v=0", true, false, false));
        assertEquals(2L, conn2.connectionGeneration());
        var staleDelivery = harness.coordinator.deliverTaskResultToLive(
                conn2.liveId(),
                1L, // stale connectionGeneration from conn1!
                taskA,
                2L,
                "del-42",
                LiveProviderAdapter.AppendKind.COMMENTARY,
                "Stale result");
        assertFalse(staleDelivery.delivered());
        assertEquals("SUPERSEDED", staleDelivery.state());

        harness.coordinator.onProviderSessionClosed(conn2.liveId(), new BigDecimal("5.000"), "done");
    }

    @Test
    void l07MonotonicUsageAndConfirmedVsUnconfirmedClose() {
        var harness = new LiveHarness();
        String chatId = harness.seedChat("u-l07", "c-l07", "b-l07", true, 300L, "seconds", "sk-creator-07", null);

        // Normal close path
        var s1 = harness.coordinator.admit(
                new LiveCoordinator.AdmitLiveRequest(chatId, "u-l07", "req-1", "v1", "v=0", true, false, false));
        harness.coordinator.onUsageUpdated(s1.liveId(), 1L, new BigDecimal("12.000"));
        harness.coordinator.onUsageUpdated(s1.liveId(), 2L, new BigDecimal("15.000"));
        harness.coordinator.onUsageUpdated(s1.liveId(), 1L, new BigDecimal("12.000")); // duplicate lower value!
        assertEquals(
                0,
                new BigDecimal("15.000")
                        .compareTo(liveMapper
                                .findSession(s1.liveId())
                                .orElseThrow()
                                .getUsageSeconds()));

        assertTrue(harness.coordinator.onProviderSessionClosed(s1.liveId(), new BigDecimal("15.000"), "normal"));
        assertFalse(
                harness.coordinator.onProviderSessionClosed(s1.liveId(), new BigDecimal("15.000"), "dup"),
                "CAS quota_released must make second close idempotent");

        ChatLiveSession closed1 = liveMapper.findSession(s1.liveId()).orElseThrow();
        assertEquals("CLOSED_CONFIRMED", closed1.getState());
        assertEquals("confirmed", closed1.getUsageStatus());
        assertEquals((byte) 1, closed1.getQuotaReleased());
        assertEquals(0, new BigDecimal("15.000").compareTo(harness.coordinator.getChatLiveUsageSeconds(chatId)));

        // Unconfirmed socket disconnect path
        var s2 = harness.coordinator.admit(
                new LiveCoordinator.AdmitLiveRequest(chatId, "u-l07", "req-2", "v1", "v=0", true, false, false));
        harness.clock.advance(Duration.ofSeconds(8));
        assertTrue(harness.coordinator.onSidebandDisconnected(s2.liveId(), "socket_eof"));
        ChatLiveSession closed2 = liveMapper.findSession(s2.liveId()).orElseThrow();
        assertEquals("CLOSED_UNCONFIRMED", closed2.getState());
        assertEquals("unconfirmed", closed2.getUsageStatus());
        assertTrue(closed2.getUsageSeconds().compareTo(new BigDecimal("8.000")) >= 0);
    }

    @Test
    void l10DtoProjectionMasksSecretsAndExposesReadOnlyLiveFields() {
        CharacterBackend backend = new CharacterBackend()
                .withBackendId("b-dto")
                .withEnableLive((byte) 1)
                .withLiveModelId("[open_ai]gpt-live-1.2|live")
                .withLiveApiKeyValue("sk-super-secret-live-key-9999")
                .withLiveInitQuota(300L)
                .withLiveQuotaType("seconds")
                .withLiveParams(LiveParams.empty().toJson());

        CharacterBackendDetailsDTO details = CharacterBackendDetailsDTO.from(backend);
        assertTrue(Boolean.TRUE.equals(details.getEnableLive()));
        assertNotEquals("sk-super-secret-live-key-9999", details.getLiveApiKeyValue());
        assertTrue(details.getLiveApiKeyValue().contains("*"));

        ChatContext ctx = new ChatContext()
                .withChatId("c-dto")
                .withUserId("u-dto")
                .withBackendId("b-dto")
                .withLiveQuota(300L)
                .withLiveQuotaType("seconds")
                .withLiveApiKeyValue("sk-chatter-secret-123456");
        var ctxDto = fun.freechat.api.dto.ChatContextDTO.from(ctx);
        assertNotEquals("sk-chatter-secret-123456", ctxDto.getLiveApiKeyValue());
        assertTrue(ctxDto.getLiveApiKeyValue().contains("*"));
        ChatSessionDTO sessionDto = ChatSessionDTO.builder()
                .context(ctxDto)
                .provider("dash_scope")
                .isLiveEnabled(true)
                .liveProvider("open_ai")
                .liveVideoEnabled(false)
                .liveScreenEnabled(false)
                .isCustomizedLiveApiKeyEnabled(true)
                .build();
        assertTrue(Boolean.TRUE.equals(sessionDto.getIsLiveEnabled()));
        assertEquals("open_ai", sessionDto.getLiveProvider());
        assertTrue(Boolean.TRUE.equals(sessionDto.getIsCustomizedLiveApiKeyEnabled()));
        assertNotEquals("sk-chatter-secret-123456", sessionDto.getContext().getLiveApiKeyValue());

        MemoryUsageDTO usageDto = MemoryUsageDTO.from(new MemoryUsage(5L, null), new BigDecimal("42.500"));
        assertEquals(0, new BigDecimal("42.500").compareTo(usageDto.getLiveUsageSeconds()));
    }

    @Test
    void l12LazyBackfillConcurrencySliceCapAndCrashRecoveryConservativeDeduction() {
        var harness = new LiveHarness();
        // Seed legacy chat_context with live_quota_type = NULL (pre-S3 row!) and backend live_init_quota = 300s
        String chatId = harness.seedChat("u-l12", "c-l12", "b-l12", true, 300L, null, "sk-creator-12", null);
        assertNull(contextMapper.selectByPrimaryKey(chatId).orElseThrow().getLiveQuotaType());

        var s1 = harness.coordinator.admit(
                new LiveCoordinator.AdmitLiveRequest(chatId, "u-l12", "req-1", "v1", "v=0", true, false, false));
        // Lazy backfill populated chat_context.live_quota=300, live_quota_type='seconds'
        ChatContext backfilled = contextMapper.selectByPrimaryKey(chatId).orElseThrow();
        assertEquals(300L, backfilled.getLiveQuota());
        assertEquals("seconds", backfilled.getLiveQuotaType());
        // Single session capped at creatorTrialMaxDuration (300s)
        assertEquals(0, new BigDecimal("300.000").compareTo(s1.reservedSliceSeconds()));

        // Concurrent second session by same user rejected with 429 LIVE_CONCURRENCY_EXCEEDED
        LiveException concurrent = assertThrows(
                LiveException.class,
                () -> harness.coordinator.admit(new LiveCoordinator.AdmitLiveRequest(
                        chatId, "u-l12", "req-2", "v1", "v=0", true, false, false)));
        assertEquals(429, concurrent.httpStatus());
        assertEquals("LIVE_CONCURRENCY_EXCEEDED", concurrent.errorCode());

        // Simulate node crash: lease expires (advance clock past lease=60s)
        harness.clock.advance(Duration.ofSeconds(120));
        int recovered = harness.coordinator.recoverExpiredLeases(10);
        assertEquals(1, recovered);
        assertEquals(1, harness.adapter.remoteCloseCalls.get(), "Recovery must attempt remoteCloseSession");

        ChatLiveSession crashed = liveMapper.findSession(s1.liveId()).orElseThrow();
        assertEquals("CLOSED_UNCONFIRMED", crashed.getState());
        assertEquals((byte) 1, crashed.getQuotaReleased());
        // Conservative deduction: max(reported=0, wallElapsed, reservedSlice=300) >= 300 -> NEVER zeroed!
        assertTrue(
                crashed.getUsageSeconds().compareTo(new BigDecimal("300.000")) >= 0,
                "Crash recovery MUST deduct conservatively (never zero out), got " + crashed.getUsageSeconds());

        // Quota now exhausted -> next admission MUST return 429 LIVE_QUOTA_EXHAUSTED
        LiveException exhausted = assertThrows(
                LiveException.class,
                () -> harness.coordinator.admit(new LiveCoordinator.AdmitLiveRequest(
                        chatId, "u-l12", "req-3", "v1", "v=0", true, false, false)));
        assertEquals(429, exhausted.httpStatus());
        assertEquals("LIVE_QUOTA_EXHAUSTED", exhausted.errorCode());
    }

    @Test
    void l13DualClockServerSidebandCutoffAndVideoByokIsolation() {
        var harness = new LiveHarness();
        // Backend enables video input, with default videoRequiresByok=true, trial quota = 120s
        String chatId = harness.seedChatWithParams(
                "u-l13",
                "c-l13",
                "b-l13",
                120L,
                "seconds",
                "sk-creator-13",
                null,
                new LiveParams(null, "coral", "medium", true, true, true, 120));

        // 1. Creator trial + videoRequiresByok=true rejects video on admission with 403 LIVE_VIDEO_REQUIRES_BYOK
        LiveException videoDenied = assertThrows(
                LiveException.class,
                () -> harness.coordinator.admit(new LiveCoordinator.AdmitLiveRequest(
                        chatId, "u-l13", "req-vid-deny", "v1", "v=0", true, true, false)));
        assertEquals(403, videoDenied.httpStatus());
        assertEquals("LIVE_VIDEO_REQUIRES_BYOK", videoDenied.errorCode());

        // 2. Audio-only trial admitted with 120s slice; toggling video mid-call is also denied with 403
        var audioSession = harness.coordinator.admit(
                new LiveCoordinator.AdmitLiveRequest(chatId, "u-l13", "req-audio", "v1", "v=0", true, false, false));
        assertEquals(LiveBillingMode.CREATOR_QUOTA, audioSession.billingMode());
        assertEquals(0, new BigDecimal("120.000").compareTo(audioSession.reservedSliceSeconds()));

        LiveException midCallVideoDenied = assertThrows(
                LiveException.class,
                () -> harness.coordinator.control(
                        chatId,
                        "u-l13",
                        audioSession.liveId(),
                        new LiveCoordinator.ControlCommand(
                                "cmd-v", 1L, LiveCoordinator.ControlAction.VIDEO, true, null, null, null, null)));
        assertEquals("LIVE_VIDEO_REQUIRES_BYOK", midCallVideoDenied.errorCode());

        // 3. Dual-clock test: advance clock to deadline - 30s -> emits live.quota_warning once
        harness.clock.advance(Duration.ofSeconds(90));
        var warnDecision = harness.coordinator.evaluateDualClock(audioSession.liveId());
        assertTrue(warnDecision.warningSent());
        assertFalse(warnDecision.closeTriggered());
        assertTrue(harness.publishedEvents.stream().anyMatch(e -> "live.quota_warning".equals(e.event())));

        // 4. Advance clock to deadline - 2s (malicious client sends NO close!) -> server sideband sends session.close!
        harness.clock.advance(Duration.ofSeconds(28));
        var cutoffDecision = harness.coordinator.evaluateDualClock(audioSession.liveId());
        assertTrue(cutoffDecision.closeTriggered());
        assertEquals(1, harness.adapter.serverCloseCalls.get(), "Server sideband MUST fire session.close");
        assertTrue(harness.publishedEvents.stream().anyMatch(e -> "live.quota_exhausted".equals(e.event())));

        // Provider closes 1.5s later (RTT tail -> 121.5s settled accurately)
        harness.coordinator.onProviderSessionClosed(audioSession.liveId(), new BigDecimal("121.500"), "quota_cutoff");
        assertEquals(0, new BigDecimal("121.500").compareTo(harness.coordinator.getChatLiveUsageSeconds(chatId)));

        // 5. Chatter adds their own Live BYOK key -> bypasses exhausted creator quota AND unlocks video!
        harness.contexts.get(chatId).setLiveApiKeyValue("sk-chatter-byok-13");
        var byokVideo = harness.coordinator.admit(
                new LiveCoordinator.AdmitLiveRequest(chatId, "u-l13", "req-byok-vid", "v1", "v=0", true, true, false));
        assertEquals(LiveBillingMode.CHATTER_BYOK, byokVideo.billingMode());
        assertEquals(LiveSessionState.ACTIVE, byokVideo.state());
        harness.coordinator.onProviderSessionClosed(byokVideo.liveId(), new BigDecimal("30.000"), "done");
    }

    // -------------------------------------------------------------------------
    // Test harness fixtures
    // -------------------------------------------------------------------------

    private static final class MutableClock extends Clock {
        private Instant now;

        MutableClock(Instant start) {
            this.now = start;
        }

        void advance(Duration d) {
            now = now.plus(d);
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    private record RecordedAppend(LiveProviderAdapter.AppendKind kind, String text, int tokens) {}

    private static final class FakeLiveProviderAdapter implements LiveProviderAdapter {
        final AtomicBoolean sidebandActive = new AtomicBoolean(true);
        final AtomicBoolean leakSecretOnConnect = new AtomicBoolean(false);
        final AtomicBoolean ackAppends = new AtomicBoolean(true);
        final AtomicInteger stopPlaybackCount = new AtomicInteger();
        final AtomicInteger serverCloseCalls = new AtomicInteger();
        final AtomicInteger remoteCloseCalls = new AtomicInteger();
        final List<RecordedAppend> appends = new CopyOnWriteArrayList<>();

        @Override
        public SidebandConnection openSession(SessionCreateCommand command, SidebandEventListener listener) {
            String providerSessionId = "psess-" + UUID.randomUUID().toString().substring(0, 8);
            String token = leakSecretOnConnect.get() ? command.apiKeySecret() : "ephem-" + providerSessionId;
            boolean active = sidebandActive.get();
            ClientConnectionMaterial material = new ClientConnectionMaterial(
                    "v=0\r\na=answer", token, Instant.now().plusSeconds(60), active);
            return new SidebandConnection() {
                @Override
                public String providerSessionId() {
                    return providerSessionId;
                }

                @Override
                public boolean isSidebandActive() {
                    return active;
                }

                @Override
                public ClientConnectionMaterial clientMaterial() {
                    return material;
                }

                @Override
                public AppendResult append(AppendKind kind, String text, int estimatedTokens) {
                    appends.add(new RecordedAppend(kind, text, estimatedTokens));
                    if (ackAppends.get()) {
                        return new AppendResult(true, "pev-" + appends.size(), null);
                    }
                    return new AppendResult(false, null, "ACK_TIMEOUT");
                }

                @Override
                public void stopPlayback() {
                    stopPlaybackCount.incrementAndGet();
                }

                @Override
                public void sendClose(String reason) {
                    serverCloseCalls.incrementAndGet();
                }

                @Override
                public void close() {}
            };
        }

        @Override
        public boolean remoteCloseSession(
                String provider, String baseUrl, String apiKeySecret, String providerSessionId) {
            remoteCloseCalls.incrementAndGet();
            return true;
        }
    }

    private static final class LiveHarness {
        final MutableClock clock = new MutableClock(Instant.parse("2026-12-24T00:00:00Z"));
        final Map<String, ChatContext> contexts = new ConcurrentHashMap<>();
        final Map<String, CharacterBackend> backends = new ConcurrentHashMap<>();
        final Map<String, PromptTask> tasks = new ConcurrentHashMap<>();
        final List<RunEventEnvelope> publishedEvents = new CopyOnWriteArrayList<>();
        final FakeLiveProviderAdapter adapter = new FakeLiveProviderAdapter();
        final LiveProperties liveProps = new LiveProperties();
        final LiveCoordinator coordinator;

        LiveHarness() {
            HarnessProperties hp = new HarnessProperties();
            RunEventBus bus = new RunEventBus(null, hp) {
                @Override
                public void publishDelta(RunEventEnvelope envelope) {
                    publishedEvents.add(envelope);
                }
            };
            ChatContextService ctxSvc = (ChatContextService) Proxy.newProxyInstance(
                    ChatContextService.class.getClassLoader(),
                    new Class<?>[] {ChatContextService.class},
                    (p, m, a) -> "get".equals(m.getName()) ? contexts.get(a[0]) : null);
            CharacterService charSvc = (CharacterService) Proxy.newProxyInstance(
                    CharacterService.class.getClassLoader(),
                    new Class<?>[] {CharacterService.class},
                    (p, m, a) -> switch (m.getName()) {
                        case "getBackend" -> backends.get(a[0]);
                        case "getBackendOwner" -> "creator-owner";
                        default -> null;
                    });
            PromptTaskService taskSvc = (PromptTaskService) Proxy.newProxyInstance(
                    PromptTaskService.class.getClassLoader(),
                    new Class<?>[] {PromptTaskService.class},
                    (p, m, a) -> "get".equals(m.getName()) ? tasks.get(a[0]) : null);
            AiApiKeyService keySvc = (AiApiKeyService) Proxy.newProxyInstance(
                    AiApiKeyService.class.getClassLoader(),
                    new Class<?>[] {AiApiKeyService.class},
                    (p, m, a) -> "use".equals(m.getName()) && a.length == 1 && a[0] instanceof String s
                            ? new CloseableAiApiKey(s)
                            : null);

            TranscriptAssembler assembler = new TranscriptAssembler(liveMapper, null, liveProps, clock);
            coordinator = new LiveCoordinator(
                    liveMapper,
                    runMapper,
                    taskMapper,
                    scopes,
                    quotas,
                    runs,
                    journal,
                    bus,
                    null,
                    ctxSvc,
                    charSvc,
                    taskSvc,
                    new LiveCredentialResolver(keySvc),
                    new LiveEndpointValidator(liveProps),
                    new LiveCapabilityCatalog(liveProps),
                    assembler,
                    adapter,
                    liveProps,
                    txManager,
                    clock);
        }

        String seedChat(
                String userId,
                String chatIdPrefix,
                String backendIdPrefix,
                boolean enableLive,
                long liveQuota,
                String chatLiveQuotaType,
                String creatorLiveKey,
                String chatterLiveKey) {
            return seedChatWithParams(
                    userId,
                    chatIdPrefix,
                    backendIdPrefix,
                    liveQuota,
                    chatLiveQuotaType,
                    creatorLiveKey,
                    chatterLiveKey,
                    LiveParams.empty());
        }

        String seedChatWithParams(
                String userId,
                String chatIdPrefix,
                String backendIdPrefix,
                long liveQuota,
                String chatLiveQuotaType,
                String creatorLiveKey,
                String chatterLiveKey,
                LiveParams params) {
            String suffix = UUID.randomUUID().toString().substring(0, 6);
            String chatId = chatIdPrefix + "-" + suffix;
            String backendId = backendIdPrefix + "-" + suffix;
            String promptTaskId = "pt-" + suffix;
            LocalDateTime now = LocalDateTime.ofInstant(clock.instant(), ZoneOffset.UTC);

            CharacterBackend backend = new CharacterBackend()
                    .withBackendId(backendId)
                    .withGmtCreate(now)
                    .withGmtModified(now)
                    .withCharacterUid("char-" + suffix)
                    .withIsDefault((byte) 1)
                    .withChatPromptTaskId(promptTaskId)
                    .withEnableLive((byte) 1)
                    .withLiveModelId("[open_ai]gpt-live-1.2|live")
                    .withLiveApiKeyValue(creatorLiveKey)
                    .withLiveParams(params.toJson())
                    .withLiveInitQuota(liveQuota)
                    .withLiveQuotaType("seconds");
            backendMapper.insertSelective(backend);
            backends.put(backendId, backend);

            ChatContext ctx = new ChatContext()
                    .withChatId(chatId)
                    .withGmtCreate(now)
                    .withGmtModified(now)
                    .withChatType("u2c")
                    .withUserId(userId)
                    .withBackendId(backendId)
                    .withQuota(0L)
                    .withQuotaType("none")
                    .withLiveApiKeyValue(chatterLiveKey)
                    .withLiveQuota(chatLiveQuotaType == null ? 0L : liveQuota)
                    .withLiveQuotaType(chatLiveQuotaType);
            contextMapper.insertSelective(ctx);
            contexts.put(chatId, ctx);

            tasks.put(
                    promptTaskId,
                    new PromptTask().withTaskId(promptTaskId).withModelId("[dash_scope]qwen-max|text2chat"));
            return chatId;
        }
    }
}
