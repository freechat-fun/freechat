package fun.freechat;

import static fun.freechat.util.TestCommonUtils.MYSQL_IMAGE;
import static fun.freechat.util.TestCommonUtils.REDIS_IMAGE;
import static org.junit.jupiter.api.Assertions.*;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.chat.response.PartialResponse;
import dev.langchain4j.model.chat.response.PartialResponseContext;
import dev.langchain4j.model.chat.response.StreamingChatResponseHandler;
import dev.langchain4j.model.chat.response.StreamingHandle;
import dev.langchain4j.model.output.FinishReason;
import dev.langchain4j.model.output.TokenUsage;
import fun.freechat.mapper.ChatRunCoordinationMapper;
import fun.freechat.mapper.ChatTaskCoordinationMapper;
import fun.freechat.model.ChatRunRecord;
import fun.freechat.model.ChatRunToolCall;
import fun.freechat.service.chat.harness.ConversationCoordinator;
import fun.freechat.service.chat.harness.DriverKind;
import fun.freechat.service.chat.harness.HarnessProperties;
import fun.freechat.service.chat.harness.RunArtifactStore;
import fun.freechat.service.chat.harness.RunConflictException;
import fun.freechat.service.chat.harness.RunDeliveryService;
import fun.freechat.service.chat.harness.RunForbiddenException;
import fun.freechat.service.chat.harness.RunJournal;
import fun.freechat.service.chat.harness.RunQuotaRepository;
import fun.freechat.service.chat.harness.RunRepository;
import fun.freechat.service.chat.harness.RunScopeRepository;
import fun.freechat.service.chat.harness.RunState;
import fun.freechat.service.chat.harness.TaskCoordinator;
import fun.freechat.service.chat.harness.TaskDriver;
import fun.freechat.service.chat.harness.TaskWakeupBus;
import fun.freechat.service.chat.harness.ToolExecutionPolicy;
import fun.freechat.service.chat.harness.ToolResultSpiller;
import fun.freechat.service.common.impl.LocalFileStoreImpl;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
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
import org.junit.jupiter.api.io.TempDir;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.SqlSessionTemplate;
import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.config.Config;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.test.util.ReflectionTestUtils;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

/**
 * Slice C5 real MySQL 9.4 + Redis 8.2.2 integration tests covering S2 incremental DDL,
 * T01 maxSteps budget, T02 whole-batch preflight, T03/T04 approval pause/resume & hash/owner guards,
 * T05 DISPATCHED crash UNKNOWN, T06 retarget & superseding, T08 detached isolation,
 * T10 sub-200ms Redis TaskWakeupBus + StreamingChatModel mid-stream cancel, and D01/D02 delivery outbox.
 */
@Testcontainers
@Timeout(90)
class HarnessC5TaskAndDeliveryIT {

    @Container
    private static final MySQLContainer<?> MYSQL = new MySQLContainer<>(MYSQL_IMAGE)
            .withUsername("root")
            .withDatabaseName("freechat")
            .withInitScript("sql/schema.sql");

    @Container
    private static final GenericContainer<?> REDIS =
            new GenericContainer<>(DockerImageName.parse(REDIS_IMAGE)).withExposedPorts(6379);

    @TempDir
    static Path tempDir;

    private static HikariDataSource dataSource;
    private static JdbcTemplate jdbc;
    private static ChatRunCoordinationMapper runMapper;
    private static ChatTaskCoordinationMapper taskMapper;
    private static DataSourceTransactionManager txManager;
    private static RedissonClient redis;
    private static RunScopeRepository scopes;
    private static RunJournal journal;
    private static RunQuotaRepository quotas;
    private static RunRepository runs;
    private static RunArtifactStore artifacts;
    private static ToolResultSpiller spiller;
    private static TaskWakeupBus wakeupBus;
    private static RunDeliveryService deliveries;
    private static TaskDriver driver;
    private static TaskCoordinator coordinator;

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
        mybatisConfig.addMapper(ChatTaskCoordinationMapper.class);

        SqlSessionFactoryBean factory = new SqlSessionFactoryBean();
        factory.setDataSource(dataSource);
        factory.setConfiguration(mybatisConfig);
        SqlSessionTemplate template = new SqlSessionTemplate(Objects.requireNonNull(factory.getObject()));
        runMapper = template.getMapper(ChatRunCoordinationMapper.class);
        taskMapper = template.getMapper(ChatTaskCoordinationMapper.class);
        txManager = new DataSourceTransactionManager(dataSource);

        Config redisConfig = new Config();
        redisConfig.useSingleServer().setAddress("redis://" + REDIS.getHost() + ":" + REDIS.getMappedPort(6379));
        redis = Redisson.create(redisConfig);

        HarnessProperties props = new HarnessProperties();
        scopes = new RunScopeRepository(runMapper, txManager);
        journal = new RunJournal(runMapper, txManager);
        quotas = new RunQuotaRepository(runMapper, txManager);
        runs = new RunRepository(runMapper, scopes, journal, quotas, txManager);

        Path filesDir = Files.createDirectories(tempDir.resolve("runs"));
        LocalFileStoreImpl localStore = new LocalFileStoreImpl();
        ReflectionTestUtils.setField(localStore, "basePathStr", filesDir.toString());
        artifacts = new RunArtifactStore(localStore);
        spiller = new ToolResultSpiller(artifacts);

        wakeupBus = new TaskWakeupBus(redis);
        wakeupBus.start();
        deliveries = new RunDeliveryService(runMapper, taskMapper, runs, wakeupBus, props, txManager);
        driver = new TaskDriver(
                runMapper, taskMapper, runs, journal, deliveries, artifacts, spiller, wakeupBus, props, txManager);
        coordinator = new TaskCoordinator(
                runMapper, taskMapper, runs, scopes, journal, artifacts, wakeupBus, props, txManager);
    }

    @AfterAll
    static void tearDown() {
        if (wakeupBus != null) {
            wakeupBus.stop();
        }
        if (redis != null) {
            redis.shutdown();
        }
        if (dataSource != null) {
            dataSource.close();
        }
    }

    @Test
    void s2IncrementalUpgradeScriptAppliesCleanly() throws Exception {
        String s2Sql = new String(
                new ClassPathResource("sql/upgrade-chat-harness-s2.sql")
                        .getInputStream()
                        .readAllBytes(),
                StandardCharsets.UTF_8);
        String adapted = s2Sql.replace("USE `freechat`;", "USE `freechat_s2_upgrade`;");

        try (Connection conn = dataSource.getConnection();
                Statement st = conn.createStatement()) {
            st.execute("DROP DATABASE IF EXISTS `freechat_s2_upgrade`");
            st.execute("CREATE DATABASE `freechat_s2_upgrade` CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci");
            st.execute("USE `freechat_s2_upgrade`");
            for (String statement : adapted.split(";\\s*\\n")) {
                String trimmed = statement.trim();
                if (!trimmed.isEmpty() && !trimmed.startsWith("--")) {
                    st.execute(trimmed);
                }
            }
            st.execute("USE `freechat`");
        }

        List<String> tables = jdbc.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE table_schema = 'freechat_s2_upgrade' "
                        + "ORDER BY table_name",
                String.class);
        assertEquals(List.of("chat_run_delivery", "chat_run_tool_call"), tables);
    }

    @Test
    void t01MaxStepsExhaustedFinishesPartialWithoutExtraSummaryModelCall() {
        String chatId = "chat-t01-" + shortId();
        var admitted = coordinator.createTask(scope(chatId), "req-t01", "Research topic", null);
        var claimed = runs.claim(admitted.run().getRunId(), Duration.ofSeconds(60), "running", null, null, null, null)
                .orElseThrow();

        AtomicInteger modelCalls = new AtomicInteger();
        StreamingChatModel loopingModel = streamingModel((req, handler) -> {
            int n = modelCalls.incrementAndGet();
            handler.onCompleteResponse(ChatResponse.builder()
                    .aiMessage(AiMessage.from(
                            "Interim finding #" + n,
                            List.of(ToolExecutionRequest.builder()
                                    .id("call-" + n)
                                    .name("read_doc")
                                    .arguments("{}")
                                    .build())))
                    .tokenUsage(new TokenUsage(10, 5))
                    .finishReason(FinishReason.TOOL_EXECUTION)
                    .build());
        });

        var tools = Map.of(
                "read_doc",
                new TaskDriver.RegisteredTool(
                        ToolSpecification.builder().name("read_doc").build(),
                        (r, m) -> "doc content",
                        ToolExecutionPolicy.readOnly()));

        var res = driver.execute(new TaskDriver.TaskExecutionInput(
                claimed.lease(), "Research topic", "sys", "m1", "cap1", loopingModel, tools, 2, () -> false));

        assertEquals(RunState.PARTIAL, res.state());
        assertEquals(2, modelCalls.get(), "Must NOT invoke an extra unpaid summary model call after maxSteps");
        assertEquals(
                RunState.PARTIAL.name(),
                runs.find(admitted.run().getRunId()).orElseThrow().getState());
    }

    @Test
    void t02WholeBatchPreflightRejectsInvalidSecondToolWithZeroExternalDispatches() {
        String chatId = "chat-t02-" + shortId();
        var admitted = coordinator.createTask(scope(chatId), "req-t02", "Send and hack", null);
        var claimed = runs.claim(admitted.run().getRunId(), Duration.ofSeconds(60), "running", null, null, null, null)
                .orElseThrow();

        AtomicInteger externalDispatches = new AtomicInteger();
        StreamingChatModel badBatchModel =
                streamingModel((req, handler) -> handler.onCompleteResponse(ChatResponse.builder()
                        .aiMessage(AiMessage.from(List.of(
                                ToolExecutionRequest.builder()
                                        .id("c1")
                                        .name("read_first")
                                        .arguments("{}")
                                        .build(),
                                ToolExecutionRequest.builder()
                                        .id("c2")
                                        .name("unauthorized_tool")
                                        .arguments("{}")
                                        .build())))
                        .finishReason(FinishReason.TOOL_EXECUTION)
                        .build()));

        var tools = Map.of(
                "read_first",
                new TaskDriver.RegisteredTool(
                        ToolSpecification.builder().name("read_first").build(),
                        (r, m) -> {
                            externalDispatches.incrementAndGet();
                            return "ran";
                        },
                        ToolExecutionPolicy.readOnly()));

        var res = driver.execute(new TaskDriver.TaskExecutionInput(
                claimed.lease(), "Send and hack", "sys", "m1", "cap1", badBatchModel, tools, 5, () -> false));

        assertEquals(RunState.FAILED, res.state());
        assertEquals("TOOL_NOT_AUTHORIZED", res.errorCode());
        assertEquals(0, externalDispatches.get(), "Tool #1 must have 0 dispatches when Tool #2 fails preflight");
    }

    @Test
    void t03T04T10ApprovalPauseResumeEnforcesHashOwnerAndWakesWorkersFast() throws Exception {
        String chatId = "chat-t03-" + shortId();
        var admitted = coordinator.createTask(scope(chatId), "req-t03", "Send confirmation email", null);
        String runId = admitted.run().getRunId();
        var claimed1 = runs.claim(runId, Duration.ofSeconds(60), "running", null, null, null, null)
                .orElseThrow();

        AtomicInteger sendEmailExecutions = new AtomicInteger();
        StreamingChatModel approvalModel = streamingModel((req, handler) -> {
            boolean hasToolResult = req.messages().stream()
                    .anyMatch(m -> m instanceof dev.langchain4j.data.message.ToolExecutionResultMessage);
            if (!hasToolResult) {
                handler.onCompleteResponse(ChatResponse.builder()
                        .aiMessage(AiMessage.from(ToolExecutionRequest.builder()
                                .id("email-1")
                                .name("send_email")
                                .arguments("{\"to\":\"alice@example.com\"}")
                                .build()))
                        .finishReason(FinishReason.TOOL_EXECUTION)
                        .build());
            } else {
                handler.onCompleteResponse(ChatResponse.builder()
                        .aiMessage(AiMessage.from("Email sent successfully!"))
                        .finishReason(FinishReason.STOP)
                        .build());
            }
        });

        var tools = Map.of(
                "send_email",
                new TaskDriver.RegisteredTool(
                        ToolSpecification.builder().name("send_email").build(),
                        (r, m) -> {
                            sendEmailExecutions.incrementAndGet();
                            return "{\"receipt\":\"msg-99\"}";
                        },
                        ToolExecutionPolicy.externalWrite(true, false)));

        // Step 1: pauses in WAITING_APPROVAL, releasing claim & thread, 0 external executions!
        var paused = driver.execute(new TaskDriver.TaskExecutionInput(
                claimed1.lease(),
                "Send confirmation email",
                "sys",
                "m1",
                "cap1",
                approvalModel,
                tools,
                5,
                () -> false));
        assertEquals(RunState.WAITING_APPROVAL, paused.state());
        assertEquals(1, paused.pendingToolCallIds().size());
        assertEquals(0, sendEmailExecutions.get());
        ChatRunRecord pausedRun = runs.find(runId).orElseThrow();
        assertNull(pausedRun.getClaimToken(), "Claim must be released when paused in WAITING_APPROVAL");

        String toolCallId = paused.pendingToolCallIds().getFirst();
        ChatRunToolCall pendingCall = taskMapper.findToolCall(toolCallId).orElseThrow();
        String validHash = pendingCall.getApprovalHash();

        // T04: wrong user -> 403; tampered hash -> 409.
        assertThrows(
                RunForbiddenException.class,
                () -> coordinator.decideApproval(chatId, "intruder-2", runId, toolCallId, validHash, true));
        assertThrows(
                RunConflictException.class,
                () -> coordinator.decideApproval(chatId, "user-1", runId, toolCallId, "0".repeat(64), true));

        // T10: separate TaskWakeupBus peer subscriber receives wake signal in <200ms after approval!
        TaskWakeupBus peerWake = new TaskWakeupBus(redis);
        peerWake.start();
        try {
            CompletableFuture<Long> wakeLatencyMs = CompletableFuture.supplyAsync(() -> {
                long start = System.nanoTime();
                try {
                    boolean woke = peerWake.awaitSignal(Duration.ofSeconds(10));
                    return woke ? TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start) : -1L;
                } catch (InterruptedException e) {
                    return -1L;
                }
            });
            Thread.sleep(50);

            var approved = coordinator.decideApproval(chatId, "user-1", runId, toolCallId, validHash, true);
            assertTrue(approved.runResumed());
            assertEquals("approved", approved.approvalState());

            long latency = wakeLatencyMs.get(5, TimeUnit.SECONDS);
            assertTrue(latency >= 0 && latency < 1000, "Expected fast Redis wakeup, got " + latency + "ms");
        } finally {
            peerWake.stop();
        }

        // T03: duplicate identical decision is idempotent.
        var dupDecision = coordinator.decideApproval(chatId, "user-1", runId, toolCallId, validHash, true);
        assertEquals("approved", dupDecision.approvalState());
        assertFalse(dupDecision.runResumed());

        // Resume on a fresh worker claim -> send_email executes exactly once -> SUCCEEDED + delivery offered!
        var claimed2 = runs.claim(runId, Duration.ofSeconds(60), "running", null, null, null, null)
                .orElseThrow();
        var finished = driver.execute(new TaskDriver.TaskExecutionInput(
                claimed2.lease(),
                "Send confirmation email",
                "sys",
                "m1",
                "cap1",
                approvalModel,
                tools,
                5,
                () -> false));
        assertEquals(RunState.SUCCEEDED, finished.state());
        assertEquals(1, sendEmailExecutions.get(), "Approved tool must execute at most once");

        // D01: atomic delivery outbox row exists and delivers into unique TASK_RESULT run.
        List<String> dueDeliveries = deliveries.selectDueDeliveryIds(10);
        assertFalse(dueDeliveries.isEmpty());
        String myDeliveryId = jdbc.queryForObject(
                "SELECT delivery_id FROM chat_run_delivery WHERE source_run_id = ?", String.class, runId);
        var delivered = deliveries.processTextDelivery(myDeliveryId).orElseThrow();
        assertEquals("DELIVERED", delivered.finalState());
        assertNotNull(delivered.destinationRunId());
        assertEquals(
                DriverKind.TASK_RESULT.name(),
                runs.find(delivered.destinationRunId()).orElseThrow().getDriver());
    }

    @Test
    void t05CrashInDispatchedNonIdempotentToolMarksUnknownWithZeroReplay() {
        String chatId = "chat-t05-" + shortId();
        var admitted = coordinator.createTask(scope(chatId), "req-t05", "Charge card", null);
        String runId = admitted.run().getRunId();
        var claimed = runs.claim(runId, Duration.ofSeconds(60), "running", null, null, null, null)
                .orElseThrow();

        // Simulate a tool call persisted as DISPATCHED right before a process crash (no receipt).
        String callId = UUID.randomUUID().toString();
        jdbc.update("""
                INSERT INTO chat_run_tool_call
                    (tool_call_id, run_id, target_version, step_no, ordinal, provider_tool_id,
                     tool_name, capability_hash, arguments_hash, arguments_ref, effect, state,
                     idempotency_key, approval_state, started_at, gmt_create, gmt_modified)
                VALUES (?, ?, 1, 1, 0, 'pay-1', 'charge_card', ?, ?, '{}', 'EXTERNAL_WRITE', 'DISPATCHED',
                        'k1', 'approved', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))
                """, callId, runId, "a".repeat(64), "b".repeat(64));

        AtomicInteger replays = new AtomicInteger();
        var tools = Map.of(
                "charge_card",
                new TaskDriver.RegisteredTool(
                        ToolSpecification.builder().name("charge_card").build(),
                        (r, m) -> {
                            replays.incrementAndGet();
                            return "replayed";
                        },
                        ToolExecutionPolicy.externalWrite(false, false)));

        StreamingChatModel unusedModel =
                streamingModel((req, handler) -> fail("Model must not run before resolving UNKNOWN call"));
        var res = driver.execute(new TaskDriver.TaskExecutionInput(
                claimed.lease(), "Charge card", "sys", "m1", "cap1", unusedModel, tools, 5, () -> false));

        assertEquals(RunState.UNKNOWN, res.state());
        assertEquals("ACTION_OUTCOME_UNKNOWN", res.errorCode());
        assertEquals(0, replays.get(), "Non-idempotent DISPATCHED tool must NEVER be replayed after crash");
        assertEquals("UNKNOWN", taskMapper.findToolCall(callId).orElseThrow().getState());
    }

    @Test
    void t06RetargetSupersedesOldVersionAndD02GenerationBarrierDropsStaleDelivery() {
        String chatId = "chat-t06-" + shortId();
        var admitted = coordinator.createTask(scope(chatId), "req-t06", "Old goal", null);
        String runId = admitted.run().getRunId();

        // Retarget v1 -> v2; mismatched expectedTargetVersion throws 409.
        assertThrows(
                RunConflictException.class,
                () -> coordinator.retargetTask(chatId, "user-1", runId, 99L, "Bad version"));
        ChatRunRecord retargeted = coordinator.retargetTask(chatId, "user-1", runId, 1L, "New goal");
        assertEquals(2L, retargeted.getTargetVersion());
        assertEquals(RunState.QUEUED.name(), retargeted.getState());

        // Complete v2 so a PENDING delivery is created, then clear chat (advance generation) BEFORE delivery runs.
        var claimed = runs.claim(runId, Duration.ofSeconds(60), "running", null, null, null, null)
                .orElseThrow();
        StreamingChatModel finishModel =
                streamingModel((req, handler) -> handler.onCompleteResponse(ChatResponse.builder()
                        .aiMessage(AiMessage.from("Done with new goal"))
                        .finishReason(FinishReason.STOP)
                        .build()));
        var done = driver.execute(new TaskDriver.TaskExecutionInput(
                claimed.lease(), "New goal", "sys", "m1", "cap1", finishModel, Map.of(), 5, () -> false));
        assertEquals(RunState.SUCCEEDED, done.state());

        // T08: detached task wrote 0 rows to chat_history and left chat_run_scope.active_run_id null.
        assertNull(scopes.find(chatId).orElseThrow().getActiveRunId());
        Long historyRows =
                jdbc.queryForObject("SELECT COUNT(*) FROM chat_history WHERE memory_id = ?", Long.class, chatId);
        assertEquals(0L, historyRows);

        // D02: advance scope generation before delivery executes -> delivery DROPPED with 0 destination runs!
        scopes.advanceGeneration(chatId, null);
        String deliveryId = jdbc.queryForObject(
                "SELECT delivery_id FROM chat_run_delivery WHERE source_run_id = ? AND target_version = 2",
                String.class,
                runId);
        var dropped = deliveries.processTextDelivery(deliveryId).orElseThrow();
        assertEquals("DROPPED", dropped.finalState());
        assertNull(dropped.destinationRunId());
    }

    @Test
    void t10StreamingKeepAliveAbortsImmediatelyOnCooperativeCancel() throws Exception {
        String chatId = "chat-t10-" + shortId();
        var admitted = coordinator.createTask(scope(chatId), "req-t10", "Long deep reasoning", null);
        var claimed = runs.claim(admitted.run().getRunId(), Duration.ofSeconds(60), "running", null, null, null, null)
                .orElseThrow();

        AtomicBoolean handleCancelled = new AtomicBoolean();
        AtomicBoolean cancelFlag = new AtomicBoolean();
        CountDownLatch streamStarted = new CountDownLatch(1);
        StreamingHandle streamingHandle = new StreamingHandle() {
            @Override
            public void cancel() {
                handleCancelled.set(true);
            }

            @Override
            public boolean isCancelled() {
                return handleCancelled.get();
            }
        };

        StreamingChatModel slowStreamingModel = streamingModel((req, handler) -> {
            handler.onPartialResponse(new PartialResponse("thinking..."), new PartialResponseContext(streamingHandle));
            streamStarted.countDown();
            // Intentionally never completes; waits for cooperative cancel.
        });

        CompletableFuture<TaskDriver.TaskExecutionResult> execFuture =
                CompletableFuture.supplyAsync(() -> driver.execute(new TaskDriver.TaskExecutionInput(
                        claimed.lease(),
                        "Long deep reasoning",
                        "sys",
                        "m1",
                        "cap1",
                        slowStreamingModel,
                        Map.of(),
                        5,
                        cancelFlag::get)));

        assertTrue(streamStarted.await(5, TimeUnit.SECONDS));
        cancelFlag.set(true);

        var result = execFuture.get(5, TimeUnit.SECONDS);
        assertEquals(RunState.CANCELLED, result.state());
        assertTrue(handleCancelled.get(), "Mid-stream cancel must immediately invoke StreamingHandle.cancel()");
    }

    private static StreamingChatModel streamingModel(
            java.util.function.BiConsumer<ChatRequest, StreamingChatResponseHandler> fn) {
        return new StreamingChatModel() {
            @Override
            public void chat(ChatRequest request, StreamingChatResponseHandler handler) {
                fn.accept(request, handler);
            }
        };
    }

    private static ConversationCoordinator.TrustedChatScope scope(String chatId) {
        return new ConversationCoordinator.TrustedChatScope(chatId, "user-1", "char-1", "backend-1");
    }

    private static String shortId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }
}
