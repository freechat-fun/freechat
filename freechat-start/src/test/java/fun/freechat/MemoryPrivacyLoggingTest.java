package fun.freechat;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.joran.JoranConfigurator;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.IThrowableProxy;
import ch.qos.logback.core.Appender;
import ch.qos.logback.core.read.ListAppender;
import com.alibaba.dashscope.protocol.okhttp.OkHttpWebSocketClient;
import com.azure.core.implementation.serializer.DefaultJsonSerializer;
import com.azure.core.util.serializer.TypeReference;
import dev.langchain4j.http.client.sse.ServerSentEventListenerUtils;
import dev.langchain4j.internal.RetryUtils;
import fun.freechat.channels.spi.*;
import fun.freechat.channels.telegram.DefaultTelegramChannel;
import fun.freechat.channels.telegram.TelegramChannelManager;
import fun.freechat.channels.telegram.command.HelpCommand;
import fun.freechat.channels.telegram.command.ResetCommand;
import fun.freechat.channels.telegram.command.StartCommand;
import fun.freechat.channels.telegram.handler.ChatBindingTelegramMessageHandler;
import fun.freechat.channels.telegram.handler.TelegramStreamingReplyEmitter;
import fun.freechat.channels.telegram.handler.TelegramUpdateDispatcher;
import fun.freechat.mapper.ChatContextMapper;
import fun.freechat.mapper.ChatHistoryMapper;
import fun.freechat.mapper.ChatMemoryCommitMapper;
import fun.freechat.mapper.ChatMemoryCoordinationMapper;
import fun.freechat.mapper.ChatMemoryStateMapper;
import fun.freechat.model.CharacterBackend;
import fun.freechat.service.channel.ChannelBackendEvents;
import fun.freechat.service.channel.ChannelRegistry;
import fun.freechat.service.channel.ChannelRuntime;
import fun.freechat.service.character.CharacterBackendEvent;
import fun.freechat.service.chat.ChatRunEvent;
import fun.freechat.service.chat.ChatRunHandle;
import fun.freechat.service.chat.ChatService;
import fun.freechat.service.chat.ChatSession;
import fun.freechat.service.chat.ChatSessionService;
import fun.freechat.service.chat.TgChatBindingService;
import fun.freechat.service.chat.TgMessageService;
import fun.freechat.service.chat.memory.LongTermMemoryProperties;
import fun.freechat.service.chat.memory.MemoryLifecycleRepository;
import fun.freechat.service.chat.memory.MemoryPublicationRepository;
import fun.freechat.service.chat.memory.MemoryTurnRepository;
import fun.freechat.service.chat.memory.MemoryWorkRepository;
import fun.freechat.service.enums.ChatVar;
import fun.freechat.service.util.EncryptionUtils;
import fun.freechat.service.util.InfoUtils;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;
import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import javax.sql.DataSource;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.apache.ibatis.exceptions.PersistenceException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.MockMakers;
import org.mybatis.dynamic.sql.select.render.SelectStatementProvider;
import org.mybatis.spring.MyBatisExceptionTranslator;
import org.redisson.api.RTopic;
import org.redisson.api.RedissonClient;
import org.redisson.api.listener.MessageListener;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.jdbc.support.SQLErrorCodeSQLExceptionTranslator;
import org.springframework.jdbc.support.SQLErrorCodes;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.send.SendPhoto;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;
import org.telegram.telegrambots.meta.api.objects.MessageEntity;
import org.telegram.telegrambots.meta.api.objects.ResponseParameters;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.chat.Chat;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.exceptions.TelegramApiRequestException;
import org.telegram.telegrambots.meta.generics.TelegramClient;
import org.w3c.dom.Element;

/** No network, database, real credentials, Spring application, or production file appenders. */
class MemoryPrivacyLoggingTest {
    private static final String PAYLOAD = "FABRICATED_PRIVATE_MEMORY_CREDENTIAL_SENTINEL";
    private final LoggerContext context = (LoggerContext) LoggerFactory.getILoggerFactory();
    private final Map<Logger, SavedLogger> saved = new HashMap<>();
    private final ListAppender<ILoggingEvent> events = new ListAppender<>();

    @BeforeEach
    void captureOnlyInMemoryAtRootDebug() {
        for (Logger logger : context.getLoggerList()) {
            List<Appender<ILoggingEvent>> appenders = new ArrayList<>();
            logger.iteratorForAppenders().forEachRemaining(appenders::add);
            saved.put(logger, new SavedLogger(logger.getLevel(), logger.isAdditive(), appenders));
            appenders.forEach(logger::detachAppender);
            logger.setLevel(Logger.ROOT_LOGGER_NAME.equals(logger.getName()) ? Level.DEBUG : null);
            logger.setAdditive(true);
        }
        context.getLogger(Logger.ROOT_LOGGER_NAME).setLevel(Level.DEBUG);
        events.setContext(context);
        events.start();
        context.getLogger(Logger.ROOT_LOGGER_NAME).addAppender(events);
    }

    @AfterEach
    void restoreLoggingWithoutPrintingCapturedPayloads() {
        for (Logger logger : context.getLoggerList()) {
            List<Appender<ILoggingEvent>> appenders = new ArrayList<>();
            logger.iteratorForAppenders().forEachRemaining(appenders::add);
            appenders.forEach(logger::detachAppender);
            SavedLogger old = saved.get(logger);
            logger.setLevel(old == null ? null : old.level());
            logger.setAdditive(old == null || old.additive());
            if (old != null) {
                old.appenders().forEach(logger::addAppender);
            }
        }
        events.list.clear();
        events.stop();
    }

    enum Repository {
        TURN("inTransaction", "Memory transaction failed", "Rejected", "Memory turn or scope is no longer valid"),
        PUBLICATION(
                "transaction",
                "Memory publication transaction failed",
                "Conflict",
                "Memory publication state changed or lease expired"),
        WORK(
                "transaction",
                "Memory work transaction failed",
                "Rejected",
                "Memory work claim or scope is no longer valid"),
        LIFECYCLE("transaction", "Memory lifecycle transaction failed", null, "Memory lifecycle transaction failed");

        final String method;
        final String failureMessage;
        final String rejectionClass;
        final String rejectionMessage;

        Repository(String method, String failureMessage, String rejectionClass, String rejectionMessage) {
            this.method = method;
            this.failureMessage = failureMessage;
            this.rejectionClass = rejectionClass;
            this.rejectionMessage = rejectionMessage;
        }

        Object create(PlatformTransactionManager manager) {
            var coordination = mock(ChatMemoryCoordinationMapper.class);
            var states = mock(ChatMemoryStateMapper.class);
            var histories = mock(ChatHistoryMapper.class);
            var properties = new LongTermMemoryProperties();
            return switch (this) {
                case TURN ->
                    new MemoryTurnRepository(
                            coordination,
                            states,
                            histories,
                            manager,
                            properties,
                            mock(fun.freechat.service.chat.SystemPromptSnapshotStore.class));
                case PUBLICATION ->
                    new MemoryPublicationRepository(
                            coordination, states, mock(ChatMemoryCommitMapper.class), histories, manager, properties);
                case WORK -> new MemoryWorkRepository(coordination, states, manager, properties);
                case LIFECYCLE ->
                    new MemoryLifecycleRepository(
                            coordination, states, histories, mock(ChatContextMapper.class), manager, properties);
            };
        }

        Object invoke(Object repository, Supplier<?> callback) throws Throwable {
            var helper = repository.getClass().getDeclaredMethod(method, Supplier.class);
            helper.setAccessible(true);
            try {
                return helper.invoke(repository, callback);
            } catch (InvocationTargetException failure) {
                throw failure.getCause();
            }
        }
    }

    enum FailureKind {
        RUNTIME,
        ERROR,
        CHECKED;

        Throwable create() {
            Throwable failure =
                    switch (this) {
                        case RUNTIME -> new IllegalStateException(PAYLOAD, new IOException(PAYLOAD));
                        case ERROR -> new LinkageError(PAYLOAD, new IOException(PAYLOAD));
                        case CHECKED -> new IOException(PAYLOAD, new IOException(PAYLOAD));
                    };
            failure.addSuppressed(new IOException(PAYLOAD));
            return failure;
        }
    }

    static Stream<Arguments> callbackFailures() {
        return Stream.of(Repository.values())
                .flatMap(repository -> Stream.of(FailureKind.values())
                        .flatMap(kind ->
                                Stream.of(false, true).map(rollback -> Arguments.of(repository, kind, rollback))));
    }

    @ParameterizedTest
    @MethodSource("callbackFailures")
    void callbackIsSanitizedBeforeSpringLogsDebugAndRollbackErrors(
            Repository repository, FailureKind kind, boolean rollbackFails) {
        var manager = new TestTransactions();
        if (rollbackFails) {
            manager.rollbackFailure = FailureKind.RUNTIME.create();
        }
        Object target = repository.create(manager);
        Throwable original = kind.create();
        Throwable failure = caught(() -> repository.invoke(target, () -> sneaky(original)));
        assertSanitized(failure, repository.failureMessage, kind == FailureKind.ERROR);
        assertEquals(1, manager.rollbacks);
        assertEquals(0, manager.commits);
        assertTrue(events.list.stream()
                .anyMatch(event -> event.getLevel() == Level.DEBUG
                        && event.getLoggerName().equals(TransactionTemplate.class.getName())));
        if (rollbackFails) {
            assertTrue(events.list.stream()
                    .anyMatch(event -> event.getLevel() == Level.ERROR
                            && event.getLoggerName().equals(TransactionTemplate.class.getName())));
        }
        assertNoPayload();
    }

    static Stream<Arguments> lifecycleFailures() {
        return Stream.of(Repository.values())
                .flatMap(repository -> Stream.of(FailureKind.values())
                        .flatMap(kind -> Stream.of("begin", "commit", "rollback")
                                .map(phase -> Arguments.of(repository, kind, phase))));
    }

    @ParameterizedTest
    @MethodSource("lifecycleFailures")
    void transactionBoundaryDoesNotExposeBeginCommitOrRollbackFailures(
            Repository repository, FailureKind kind, String phase) {
        var manager = new TestTransactions();
        switch (phase) {
            case "begin" -> manager.beginFailure = kind.create();
            case "commit" -> manager.commitFailure = kind.create();
            case "rollback" -> manager.rollbackFailure = kind.create();
            default -> fail("Unexpected transaction phase");
        }
        Object target = repository.create(manager);
        Throwable failure = caught(() -> repository.invoke(target, () -> {
            if (phase.equals("rollback")) {
                return sneaky(FailureKind.RUNTIME.create());
            }
            return "safe";
        }));
        assertSanitized(failure, repository.failureMessage, kind == FailureKind.ERROR);
        assertNoPayload();
    }

    @ParameterizedTest
    @EnumSource(Repository.class)
    void successfulTransactionsKeepRequiresNewAndReadCommitted(Repository repository) throws Throwable {
        var manager = new TestTransactions();
        assertEquals("safe", repository.invoke(repository.create(manager), () -> "safe"));
        assertEquals(TransactionDefinition.PROPAGATION_REQUIRES_NEW, manager.propagation);
        assertEquals(TransactionDefinition.ISOLATION_READ_COMMITTED, manager.isolation);
        assertEquals(1, manager.commits);
        assertEquals(0, manager.rollbacks);
    }

    @ParameterizedTest
    @EnumSource(Repository.class)
    void privateRejectionsKeepOnlyTheirFixedText(Repository repository) throws Exception {
        var manager = new TestTransactions();
        Object target = repository.create(manager);
        Throwable rejection;
        if (repository == Repository.LIFECYCLE) {
            // Lifecycle deliberately uses the exact public type, not a private Rejected subclass.
            rejection = new IllegalStateException(repository.rejectionMessage);
        } else {
            var constructor = Class.forName(target.getClass().getName() + "$" + repository.rejectionClass)
                    .getDeclaredConstructor();
            constructor.setAccessible(true);
            rejection = (Throwable) constructor.newInstance();
        }
        // Even an accidentally attached cause/suppressed payload must not survive the boundary.
        rejection.initCause(new IOException(PAYLOAD));
        rejection.addSuppressed(new IOException(PAYLOAD));
        Throwable failure = caught(() -> repository.invoke(target, () -> sneaky(rejection)));
        assertSanitized(failure, repository.rejectionMessage, false);
        assertTrue(failure.getClass() == rejection.getClass());
        assertEquals(1, manager.rollbacks);
        assertNoPayload();
    }

    enum Sink {
        SQL_TRANSLATION,
        DATASOURCE_CLEANUP,
        JDBC_CLEANUP,
        CONNECTION_RESET,
        CONNECTION_RELEASE,
        RETRY,
        SSE_DECODER,
        AZURE_DECODER,
        DASHSCOPE_WEBSOCKET
    }

    @ParameterizedTest
    @EnumSource(Sink.class)
    void productionLoggerRulesSuppressRealDependencyCallbacks(Sink sink) throws Exception {
        exercise(sink);
        assertTrue(
                events.list.stream().anyMatch(MemoryPrivacyLoggingTest::containsPayload),
                "Control callback must reach a payload-bearing dependency logger");
        events.list.clear();
        applyProductionLoggerRules();
        exercise(sink);
        assertNoPayload();
        context.getLogger("fun.freechat.privacy.UnrelatedOperation").debug("Safe diagnostic remains enabled");
        assertTrue(
                events.list.stream().anyMatch(event -> "Safe diagnostic remains enabled".equals(event.getMessage())));
    }

    @Test
    void exactSuppressionLevelsIncludeExistingMemoryProtections() throws Exception {
        applyProductionLoggerRules();
        for (String name : List.of(
                "org.springframework.jdbc.support.SQLErrorCodeSQLExceptionTranslator",
                "org.springframework.jdbc.datasource.DataSourceTransactionManager",
                "org.springframework.jdbc.support.JdbcTransactionManager",
                "org.springframework.jdbc.datasource.DataSourceUtils",
                "dev.langchain4j.internal.RetryUtils",
                "dev.langchain4j.http.client.sse.ServerSentEventListenerUtils",
                "com.alibaba.dashscope.protocol.okhttp.OkHttpHttpClient",
                "com.alibaba.dashscope.protocol.okhttp.OkHttpWebSocketClient",
                "com.azure.core.implementation.serializer.DefaultJsonSerializer",
                "io.grpc.netty.shaded.io.grpc.netty.NettyClientHandler",
                "fun.freechat.mapper.ChatHistoryMapper",
                "fun.freechat.mapper.ChatMemoryCoordinationMapper",
                "fun.freechat.mapper.ChatContextMapper",
                "fun.freechat.mapper.TgMessageMapper")) {
            assertEquals(Level.OFF, context.getLogger(name).getEffectiveLevel(), name);
        }
        assertEquals(Level.DEBUG, context.getLogger(TransactionTemplate.class).getEffectiveLevel());
        assertEquals(Level.DEBUG, context.getLogger(EncryptionUtils.class).getEffectiveLevel());
    }

    @ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {"selectHistoryPage", "conversationUsage"})
    void productionRulesSuppressCoordinationMapperResultRows(String statement) throws Exception {
        context.getLogger(Logger.ROOT_LOGGER_NAME).setLevel(Level.TRACE);
        var configuration = new org.apache.ibatis.session.Configuration();
        configuration.setLogImpl(org.apache.ibatis.logging.slf4j.Slf4jImpl.class);
        configuration.addMapper(ChatMemoryStateMapper.class);
        configuration.addMapper(ChatHistoryMapper.class);
        configuration.addMapper(ChatMemoryCoordinationMapper.class);
        var log = configuration
                .getMappedStatement(ChatMemoryCoordinationMapper.class.getName() + "." + statement)
                .getStatementLog();
        var metadata =
                mock(java.sql.ResultSetMetaData.class, withSettings().mockMaker(org.mockito.MockMakers.SUBCLASS));
        when(metadata.getColumnCount()).thenReturn(1);
        when(metadata.getColumnType(1)).thenReturn(java.sql.Types.VARCHAR);
        when(metadata.getColumnLabel(1)).thenReturn("result");
        var rows = mock(java.sql.ResultSet.class, withSettings().mockMaker(org.mockito.MockMakers.SUBCLASS));
        when(rows.getMetaData()).thenReturn(metadata);
        when(rows.getString(1)).thenReturn(PAYLOAD);
        when(rows.next()).thenReturn(true);
        var logged = org.apache.ibatis.logging.jdbc.ResultSetLogger.newInstance(rows, log, 1);
        assertTrue(logged.next());
        assertTrue(
                events.list.stream().anyMatch(MemoryPrivacyLoggingTest::containsPayload),
                "Control must exercise MyBatis result-row logging");
        events.list.clear();
        applyProductionLoggerRules();
        assertTrue(logged.next());
        assertNoPayload();
    }

    @Test
    void malformedLegacyUsageNeverLogsMetadataOrParserExcerpts() {
        assertNull(InfoUtils.deserialize("[\"" + PAYLOAD + "\"]"));
        assertTelegramLog(InfoUtils.class, Level.WARN, "Failed to deserialize token usage");
        assertNoPayload();
    }

    @Test
    void encryptionFailuresLogFixedMessagesAndPreserveLegacyFallbacks() throws Exception {
        var encryption = new EncryptionUtils("0123456789abcdef");
        String invalidCiphertext = Base64.getEncoder().encodeToString(PAYLOAD.getBytes(StandardCharsets.UTF_8));
        assertTrue(invalidCiphertext.equals(encryption.decrypt(invalidCiphertext)));
        Cipher noPadding = Cipher.getInstance("AES/ECB/NoPadding");
        noPadding.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(new byte[16], "AES"));
        var field = EncryptionUtils.class.getDeclaredField("encryptCipher");
        field.setAccessible(true);
        field.set(encryption, noPadding);
        assertTrue(PAYLOAD.equals(encryption.encrypt(PAYLOAD)));
        List<ILoggingEvent> failures = events.list.stream()
                .filter(event -> event.getLoggerName().equals(EncryptionUtils.class.getName()))
                .toList();
        assertEquals(2, failures.size());
        assertTrue(failures.stream()
                .allMatch(event -> event.getThrowableProxy() == null
                        && (event.getArgumentArray() == null || event.getArgumentArray().length == 0)
                        && List.of("Encryption failed", "Decryption failed").contains(event.getFormattedMessage())));
        assertNoPayload();
        assertTrue(
                events.list.stream()
                        .noneMatch(event -> event.getFormattedMessage().contains(invalidCiphertext)),
                "Ciphertext must not appear in logs");
    }

    @Test
    void shippedRulesKeepSpringMvcFromLoggingMemoryDerivedResponseBodies() throws Exception {
        var api = new fun.freechat.api.v3.ChatApi();
        ChatService chats = mock(ChatService.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        var contexts = mock(
                fun.freechat.service.chat.ChatContextService.class,
                withSettings().mockMaker(MockMakers.SUBCLASS));
        org.springframework.test.util.ReflectionTestUtils.setField(api, "chatService", chats);
        org.springframework.test.util.ReflectionTestUtils.setField(api, "chatContextService", contexts);
        when(contexts.get("chat")).thenReturn(new fun.freechat.model.ChatContext().withApiKeyName("synthetic"));
        when(chats.send(eq("chat"), any(), isNull()))
                .thenReturn(org.apache.commons.lang3.tuple.Pair.of(
                        dev.langchain4j.model.chat.response.ChatResponse.builder()
                                .aiMessage(dev.langchain4j.data.message.AiMessage.from(PAYLOAD))
                                .build(),
                        9L));
        var mvc = org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup(api)
                .build();
        var request = org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v3/chat/send/chat")
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .content("{\"role\":\"user\",\"contents\":[{\"type\":\"text\",\"content\":\"hello\"}]}");
        mvc.perform(request)
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status()
                        .isOk());
        assertEquals(
                List.of("org.springframework.web.servlet.mvc.method.annotation.RequestResponseBodyMethodProcessor"),
                events.list.stream()
                        .filter(MemoryPrivacyLoggingTest::containsPayload)
                        .map(ILoggingEvent::getLoggerName)
                        .distinct()
                        .toList());
        events.list.clear();
        applyProductionLoggerRules();
        var response = mvc.perform(request)
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status()
                        .isOk())
                .andReturn();
        assertTrue(response.getResponse().getContentAsString().contains(PAYLOAD));
        assertNoPayload();
    }

    enum TelegramFailure {
        PARTIAL,
        FINAL,
        EDIT,
        SECOND_SEGMENT,
        PHOTO,
        TYPING
    }

    @ParameterizedTest
    @EnumSource(TelegramFailure.class)
    void telegramDeliveryFailuresNeverLogReplyBodiesOrCredentials(TelegramFailure phase) throws Exception {
        var turn = new TelegramTurn();
        switch (phase) {
            case PARTIAL, FINAL ->
                when(turn.client.execute(any(SendMessage.class)))
                        .thenThrow(new IllegalStateException(PAYLOAD, telegramApiFailure()));
            case EDIT -> when(turn.client.execute(any(EditMessageText.class))).thenThrow(telegramApiFailure());
            case SECOND_SEGMENT ->
                when(turn.client.execute(any(SendMessage.class)))
                        .thenReturn(turn.textMessage)
                        .thenThrow(telegramApiFailure());
            case PHOTO -> when(turn.client.execute(any(SendPhoto.class))).thenThrow(telegramApiFailure());
            case TYPING -> when(turn.client.execute(any(SendChatAction.class))).thenThrow(telegramApiFailure());
        }
        var emitter = new TelegramStreamingReplyEmitter(turn);
        emitter.start().get(5, TimeUnit.SECONDS);
        verifyNoInteractions(turn.client);
        var run = new TelegramRun();
        run.start(emitter::onRunEvent);
        run.emit("run.started", Map.of("phase", "preparing"));
        run.emit("run.status", Map.of("phase", "waiting_model"));
        verify(turn.client).execute(any(SendChatAction.class));
        verify(turn.client, never()).execute(any(SendMessage.class));
        String body =
                switch (phase) {
                    case SECOND_SEGMENT -> PAYLOAD + "x".repeat(4001) + PAYLOAD;
                    case PHOTO -> PAYLOAD + "![img](https://unused.invalid/" + PAYLOAD + ")";
                    default -> PAYLOAD;
                };
        run.emit("message.delta", Map.of("delta", body));
        if (phase == TelegramFailure.PARTIAL || phase == TelegramFailure.EDIT) {
            turn.flush();
        }
        if (phase == TelegramFailure.EDIT) {
            // An edit needs a confirmed real body, not a startup placeholder.
            assertEquals(PAYLOAD, emitter.confirmedReply().text());
            body += " " + PAYLOAD;
            run.emit("message.delta", Map.of("delta", " " + PAYLOAD));
            turn.flush();
            assertFalse(emitter.completion().isDone(), "A failed partial edit still permits final delivery");
        }
        run.complete(body);
        var completion = emitter.completion();
        if (phase == TelegramFailure.TYPING) {
            assertEquals(PAYLOAD, completion.get(5, TimeUnit.SECONDS).text());
        } else {
            ChannelFailure safe = assertSafeChannelFailure(completion);
            assertEquals(
                    phase == TelegramFailure.EDIT ? ChannelFailure.Kind.RETRYABLE : ChannelFailure.Kind.AMBIGUOUS,
                    safe.kind());
        }
        assertEquals(1, turn.typingClosed.get());
        if (phase == TelegramFailure.FINAL
                || phase == TelegramFailure.PHOTO
                || phase == TelegramFailure.SECOND_SEGMENT) {
            verify(turn.timer).cancel(false);
        }
        assertTrue(emitter.confirmedReply().images().isEmpty());
        switch (phase) {
            case PARTIAL, FINAL -> {
                assertEquals("", emitter.confirmedReply().text());
                assertNull(emitter.confirmedReply().lastMessageId());
            }
            case EDIT, PHOTO, TYPING -> {
                assertEquals(PAYLOAD, emitter.confirmedReply().text());
                assertEquals("42", emitter.confirmedReply().lastMessageId());
            }
            case SECOND_SEGMENT -> {
                assertEquals(body.substring(0, 4000), emitter.confirmedReply().text());
                assertEquals("42", emitter.confirmedReply().lastMessageId());
            }
        }
        ArgumentCaptor<SendMessage> sent = ArgumentCaptor.forClass(SendMessage.class);
        verify(turn.client, times(phase == TelegramFailure.SECOND_SEGMENT ? 2 : 1))
                .execute(sent.capture());
        assertTrue(sent.getAllValues().stream()
                .allMatch(message ->
                        !message.getText().isBlank() && !message.getText().equals("…")));
        if (phase == TelegramFailure.SECOND_SEGMENT) {
            assertEquals(body.substring(0, 4000), sent.getAllValues().getFirst().getText());
            assertEquals(body.substring(4000), sent.getAllValues().getLast().getText());
        }
        verify(turn.client, times(phase == TelegramFailure.EDIT ? 2 : 0)).execute(any(EditMessageText.class));
        verify(turn.client, times(phase == TelegramFailure.PHOTO ? 1 : 0)).execute(any(SendPhoto.class));
        verifyNoMoreInteractions(turn.client);
        assertTelegramDiagnosticsSafe();
    }

    @Test
    void telegramThrottlingKeepsRetryDelayWithoutLoggingProviderError() throws Exception {
        var turn = new TelegramTurn();
        TelegramApiRequestException failure = subclassMock(TelegramApiRequestException.class);
        var parameters = new ResponseParameters();
        parameters.setRetryAfter(60);
        when(failure.getParameters()).thenReturn(parameters);
        when(failure.getMessage()).thenReturn(PAYLOAD);
        when(failure.getApiResponse()).thenReturn(PAYLOAD);
        when(turn.client.execute(any(EditMessageText.class))).thenThrow(failure);
        var emitter = new TelegramStreamingReplyEmitter(turn);
        emitter.start().get(5, TimeUnit.SECONDS);
        verifyNoInteractions(turn.client);
        var run = new TelegramRun();
        run.start(emitter::onRunEvent);
        verify(turn.client, never()).execute(any(SendMessage.class));
        run.emit("message.delta", Map.of("delta", PAYLOAD));
        turn.flush();
        run.complete(PAYLOAD);
        // The runtime, not emitter-private deadlines, now owns retry scheduling.
        ChannelFailure safe = assertSafeChannelFailure(emitter.completion());
        assertEquals(ChannelFailure.Kind.RATE_LIMITED, safe.kind());
        assertEquals(Duration.ofSeconds(60), safe.retryAfter());
        assertEquals(PAYLOAD, emitter.confirmedReply().text());
        assertEquals("42", emitter.confirmedReply().lastMessageId());
        verify(turn.client).execute(any(SendMessage.class));
        verify(turn.client).execute(any(EditMessageText.class));
        verify(turn.client).execute(any(SendChatAction.class));
        assertEquals(1, turn.typingClosed.get());
        assertTelegramDiagnosticsSafe();
    }

    @ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({"false, true", "true, true", "false, false", "true, false"})
    void imageToolReportsProviderFailureBeforeSanitizationWithoutPrivateContent(boolean editing, boolean knownCode) {
        var failure = new com.alibaba.dashscope.exception.ApiException(
                com.alibaba.dashscope.common.Status.builder()
                        .statusCode(400)
                        .code(knownCode ? "DataInspectionFailed" : PAYLOAD)
                        .message(PAYLOAD)
                        .requestId(PAYLOAD)
                        .build(),
                new IOException(PAYLOAD));
        dev.langchain4j.model.chat.ChatModel model = new dev.langchain4j.model.chat.ChatModel() {
            @Override
            public dev.langchain4j.model.chat.response.ChatResponse doChat(
                    dev.langchain4j.model.chat.request.ChatRequest request) {
                throw new IllegalStateException(PAYLOAD, failure);
            }
        };
        var tool = imageTool(model, editing);
        assertThrows(RuntimeException.class, () -> tool.findAnImage("image-chat", PAYLOAD));
        var diagnostic = events.list.stream()
                .filter(event -> event.getMessage().startsWith("Character image failed for chat {}"))
                .findFirst()
                .orElseThrow();
        assertEquals("generation", diagnostic.getArgumentArray()[1]);
        assertEquals(IOException.class.getName(), diagnostic.getArgumentArray()[3]);
        assertEquals(400, diagnostic.getArgumentArray()[4]);
        assertEquals(knownCode ? "DataInspectionFailed" : "other", diagnostic.getArgumentArray()[5]);
        assertNull(diagnostic.getThrowableProxy());
        assertNoPayload();
    }

    @Test
    void imageToolReportsMissingImageInsteadOfLoggingModelOutput() {
        dev.langchain4j.model.chat.ChatModel model = new dev.langchain4j.model.chat.ChatModel() {
            @Override
            public dev.langchain4j.model.chat.response.ChatResponse doChat(
                    dev.langchain4j.model.chat.request.ChatRequest request) {
                return dev.langchain4j.model.chat.response.ChatResponse.builder()
                        .aiMessage(dev.langchain4j.data.message.AiMessage.from(PAYLOAD))
                        .build();
            }
        };
        assertEquals(
                dev.langchain4j.data.message.TextContent.from(""),
                imageTool(model, false).findAnImage("image-chat", PAYLOAD));
        assertTrue(events.list.stream()
                .anyMatch(event ->
                        "Character image result contained no image URL for chat {}".equals(event.getMessage())));
        assertNoPayload();
    }

    @Test
    void imageToolDistinguishesTransferFailureWithoutLoggingTheGeneratedUrl() {
        dev.langchain4j.model.chat.ChatModel model = new dev.langchain4j.model.chat.ChatModel() {
            @Override
            public dev.langchain4j.model.chat.response.ChatResponse doChat(
                    dev.langchain4j.model.chat.request.ChatRequest request) {
                return dev.langchain4j.model.chat.response.ChatResponse.builder()
                        .aiMessage(dev.langchain4j.data.message.AiMessage.builder()
                                .text(PAYLOAD)
                                .attributes(Map.of(
                                        dev.langchain4j.data.message.AiMessage.GENERATED_IMAGES_KEY,
                                        List.of(dev.langchain4j.data.image.Image.builder()
                                                .url("unsupported://unused.invalid/" + PAYLOAD)
                                                .build())))
                                .build())
                        .build();
            }
        };
        assertThrows(RuntimeException.class, () -> imageTool(model, false).findAnImage("image-chat", PAYLOAD));
        var diagnostic = events.list.stream()
                .filter(event -> event.getMessage().startsWith("Character image failed for chat {}"))
                .findFirst()
                .orElseThrow();
        assertEquals("transfer", diagnostic.getArgumentArray()[1]);
        assertEquals(0, diagnostic.getArgumentArray()[4]);
        assertEquals("unavailable", diagnostic.getArgumentArray()[5]);
        assertNull(diagnostic.getThrowableProxy());
        assertNoPayload();
    }

    private static fun.freechat.service.chat.impl.AlbumTool imageTool(
            dev.langchain4j.model.chat.ChatModel model, boolean editing) {
        ChatSessionService sessions = subclassMock(ChatSessionService.class);
        when(sessions.get("image-chat"))
                .thenReturn(ChatSession.builder().imageChatModel(model).build());
        return new fun.freechat.service.chat.impl.AlbumTool(
                "https://unused.invalid",
                subclassMock(fun.freechat.service.character.CharacterService.class),
                subclassMock(fun.freechat.service.chat.ChatContextService.class),
                subclassMock(fun.freechat.service.common.ShortLinkService.class),
                sessions,
                "en") {
            @Override
            protected String loadLocalImage(Object memoryId, boolean forceDefault) {
                return editing ? "https://unused.invalid/" + PAYLOAD : null;
            }
        };
    }

    enum TelegramSetupFailure {
        FIRST_BODY,
        ENQUEUE,
        QUEUED_FAILURE,
        PREPARATION,
        EMITTER_REGISTER,
        CANCEL_REGISTER,
        EXECUTION,
        ASYNC_ERROR,
        CANCEL,
        CANCEL_FAILURE,
        SETTLEMENT,
        SUCCESS
    }

    @ParameterizedTest
    @EnumSource(TelegramSetupFailure.class)
    void telegramHandlerSanitizesErrorsAndClosesAdmittedRuns(TelegramSetupFailure phase) throws Exception {
        var fixture = new TelegramDispatchFixture();
        var run = new TelegramRun();
        when(fixture.chats.startRun(eq("chat"), any(), isNull(), any())).thenAnswer(call -> {
            run.start(call.getArgument(3));
            return run;
        });
        switch (phase) {
            case FIRST_BODY ->
                when(fixture.turn.client.execute(any(SendMessage.class))).thenThrow(telegramApiFailure());
            case ENQUEUE ->
                when(fixture.chats.startRun(eq("chat"), any(), isNull(), any()))
                        .thenThrow(FailureKind.RUNTIME.create());
            case EMITTER_REGISTER, CANCEL_REGISTER -> {
                fixture.turn.cancelRegistrationFailure = new IllegalStateException(PAYLOAD, telegramApiFailure());
                fixture.turn.failCancelRegistrationAt = phase == TelegramSetupFailure.EMITTER_REGISTER ? 1 : 2;
            }
            case CANCEL_FAILURE -> run.cancellationFailure = new IllegalStateException(PAYLOAD, telegramApiFailure());
            default -> {}
        }
        CompletableFuture<Void> result = fixture.dispatcher
                .handle(new ChannelEnvelope<>(fixture.turn.address(), "1", telegramUpdate(1, PAYLOAD)), fixture.turn)
                .toCompletableFuture();
        boolean admitted = phase != TelegramSetupFailure.ENQUEUE
                && phase != TelegramSetupFailure.EMITTER_REGISTER
                && phase != TelegramSetupFailure.CANCEL_REGISTER;
        if (admitted) {
            verify(fixture.turn.client, never()).execute(any(SendMessage.class));
            verify(fixture.turn.client).execute(any(SendChatAction.class));
            if (phase != TelegramSetupFailure.QUEUED_FAILURE) {
                run.emit("run.started", Map.of("phase", "preparing"));
            }
        }
        String safeNotice =
                switch (phase) {
                    case ENQUEUE, CANCEL_REGISTER -> "Sorry, I couldn't start this reply. Please try again.";
                    case PREPARATION -> "Conversation memory is still being prepared. Please retry your message.";
                    case QUEUED_FAILURE, EXECUTION, ASYNC_ERROR -> "The chat could not be completed. Please try again.";
                    default -> null;
                };
        switch (phase) {
            case FIRST_BODY -> {
                run.emit("message.delta", Map.of("delta", PAYLOAD));
                fixture.turn.flush();
            }
            case QUEUED_FAILURE -> run.fail("CHAT_QUEUE_UNAVAILABLE", safeNotice, false);
            case PREPARATION -> run.fail("CHAT_MEMORY_PREPARING", safeNotice, false);
            case EXECUTION -> {
                run.emit("run.status", Map.of("phase", "waiting_model"));
                run.fail("CHAT_RUN_FAILED", safeNotice, false);
            }
            case ASYNC_ERROR -> {
                run.emit("run.status", Map.of("phase", "responding"));
                run.emit("message.delta", Map.of("delta", PAYLOAD));
                fixture.turn.flush();
                run.emit(
                        "message.delta",
                        Map.of("delta", " " + PAYLOAD + "![img](https://unused.invalid/" + PAYLOAD + ")"));
                run.fail("CHAT_RUN_FAILED", safeNotice, true);
                run.complete(PAYLOAD); // A late success must not finalize the unconfirmed suffix or photo.
            }
            case CANCEL, CANCEL_FAILURE -> {
                run.emit("message.delta", Map.of("delta", PAYLOAD + "![img](https://unused.invalid/" + PAYLOAD + ")"));
                fixture.turn.cancel();
                fixture.turn.cancel();
                run.complete(PAYLOAD);
            }
            case SUCCESS -> {
                String body = PAYLOAD + "![img](https://unused.invalid/" + PAYLOAD + ")";
                run.emit("message.delta", Map.of("delta", body));
                run.complete(body);
                run.complete(body);
                run.fail("CHAT_RUN_FAILED", "The chat could not be completed. Please try again.", true);
            }
            case SETTLEMENT -> run.complete(PAYLOAD);
            default -> {}
        }
        if (admitted) {
            assertFalse(result.isDone(), "Neither terminal delivery nor cancellation may fake service settlement");
            if (phase == TelegramSetupFailure.SETTLEMENT) {
                run.settlement.completeExceptionally(FailureKind.RUNTIME.create());
            } else {
                run.settlement.complete(null);
            }
        }
        if (phase == TelegramSetupFailure.SUCCESS) {
            result.get(5, TimeUnit.SECONDS);
        } else {
            ChannelFailure safe = assertSafeChannelFailure(result);
            assertEquals(
                    switch (phase) {
                        case FIRST_BODY -> ChannelFailure.Kind.AMBIGUOUS;
                        case CANCEL, CANCEL_FAILURE -> ChannelFailure.Kind.CANCELLED;
                        default -> ChannelFailure.Kind.FAILED;
                    },
                    safe.kind());
        }
        assertEquals(
                admitted && phase != TelegramSetupFailure.SUCCESS && phase != TelegramSetupFailure.SETTLEMENT ? 1 : 0,
                run.cancelled.get(),
                "Admitted work must receive cancellation exactly once, without replacing actual settlement");
        if (phase == TelegramSetupFailure.EMITTER_REGISTER || phase == TelegramSetupFailure.CANCEL_REGISTER) {
            verifyNoInteractions(fixture.chats);
        } else {
            verify(fixture.chats).startRun(eq("chat"), any(), isNull(), any());
            verifyNoMoreInteractions(fixture.chats);
        }
        verify(fixture.messages).record("chat", 1L, null, "in", "text", PAYLOAD, null);
        if (phase == TelegramSetupFailure.SUCCESS
                || phase == TelegramSetupFailure.SETTLEMENT
                || phase == TelegramSetupFailure.ASYNC_ERROR) {
            verify(fixture.messages).record("chat", 42L, null, "out", "text", PAYLOAD, null);
        }
        if (phase == TelegramSetupFailure.SUCCESS) {
            verify(fixture.messages)
                    .record("chat", 43L, null, "out", "photo", "https://unused.invalid/" + PAYLOAD, null);
        }
        verifyNoMoreInteractions(fixture.messages); // Notices and unconfirmed content are never assistant history.
        List<String> expectedTexts =
                switch (phase) {
                    case FIRST_BODY, SETTLEMENT, SUCCESS -> List.of(PAYLOAD);
                    case ASYNC_ERROR -> List.of(PAYLOAD, safeNotice);
                    case ENQUEUE, CANCEL_REGISTER, QUEUED_FAILURE, PREPARATION, EXECUTION -> List.of(safeNotice);
                    default -> List.of();
                };
        ArgumentCaptor<SendMessage> sent = ArgumentCaptor.forClass(SendMessage.class);
        verify(fixture.turn.client, times(expectedTexts.size())).execute(sent.capture());
        assertEquals(
                expectedTexts,
                sent.getAllValues().stream().map(SendMessage::getText).toList());
        verify(fixture.turn.client, never()).execute(any(EditMessageText.class));
        verify(fixture.turn.client, times(phase == TelegramSetupFailure.SUCCESS ? 1 : 0))
                .execute(any(SendPhoto.class));
        verify(fixture.turn.client, times(admitted ? 1 : 0)).execute(any(SendChatAction.class));
        verifyNoMoreInteractions(fixture.turn.client);
        assertEquals(admitted ? 1 : 0, fixture.turn.typingClosed.get());
        if (phase == TelegramSetupFailure.CANCEL_FAILURE) {
            assertTelegramLog(
                    ChatBindingTelegramMessageHandler.class,
                    Level.WARN,
                    "Telegram chat stream cancellation failed for chat {}");
        }
        if (phase == TelegramSetupFailure.ENQUEUE || phase == TelegramSetupFailure.CANCEL_REGISTER) {
            assertTelegramLog(
                    ChatBindingTelegramMessageHandler.class, Level.WARN, "Failed to construct chat run for chat {}");
        }
        if (phase != TelegramSetupFailure.SUCCESS
                && phase != TelegramSetupFailure.SETTLEMENT
                && phase != TelegramSetupFailure.EMITTER_REGISTER) {
            assertTelegramLog(
                    ChatBindingTelegramMessageHandler.class, Level.WARN, "Telegram reply delivery failed for chat {}");
        }
        assertTelegramDiagnosticsSafe();
    }

    enum TelegramCommandFailure {
        START_GREETING("start", StartCommand.class, "Failed to resolve character greeting for chat {}"),
        START_SEND("start", StartCommand.class, "/start reply failed for chat {}"),
        RESET_CLEAR("reset", ResetCommand.class, "/reset clearMemory failed for chat {}"),
        RESET_SEND("reset", ResetCommand.class, "/reset reply failed for chat {}"),
        HELP_SEND("help", HelpCommand.class, "/help reply failed for chat {}");

        final String command;
        final Class<?> logger;
        final String logMessage;

        TelegramCommandFailure(String command, Class<?> logger, String logMessage) {
            this.command = command;
            this.logger = logger;
            this.logMessage = logMessage;
        }
    }

    @ParameterizedTest
    @EnumSource(TelegramCommandFailure.class)
    void telegramCommandsKeepFallbacksWithoutLoggingPrivateFailures(TelegramCommandFailure phase) throws Exception {
        var fixture = new TelegramDispatchFixture();
        switch (phase) {
            case START_GREETING -> when(fixture.sessions.get("chat")).thenThrow(FailureKind.RUNTIME.create());
            case START_SEND -> {
                ChatSession session = subclassMock(ChatSession.class);
                when(session.getVariables()).thenReturn(Map.of(ChatVar.CHARACTER_GREETING.text(), PAYLOAD));
                when(fixture.sessions.get("chat")).thenReturn(session);
            }
            case RESET_CLEAR ->
                doThrow(FailureKind.RUNTIME.create()).when(fixture.chats).clearMemory("chat");
            case RESET_SEND, HELP_SEND -> {}
        }
        boolean sendFails = phase == TelegramCommandFailure.START_SEND
                || phase == TelegramCommandFailure.RESET_SEND
                || phase == TelegramCommandFailure.HELP_SEND;
        if (sendFails) {
            when(fixture.turn.client.execute(any(SendMessage.class))).thenThrow(telegramApiFailure());
        }
        Update update = telegramUpdate(1, "/" + phase.command + "@safe_bot " + PAYLOAD);
        var result = fixture.dispatcher
                .handle(new ChannelEnvelope<>(fixture.turn.address(), "1", update), fixture.turn)
                .toCompletableFuture();
        if (sendFails) assertSafeChannelFailure(result);
        else result.get(5, TimeUnit.SECONDS);
        ArgumentCaptor<SendMessage> sent = ArgumentCaptor.forClass(SendMessage.class);
        verify(fixture.turn.client).execute(sent.capture());
        String reply = sent.getValue().getText();
        switch (phase) {
            case START_GREETING -> {
                verify(fixture.sessions).get("chat");
                assertTrue("Hi! I'm ready when you are — just send a message.".equals(reply));
            }
            case START_SEND -> {
                verify(fixture.sessions).get("chat");
                assertTrue(PAYLOAD.equals(reply), "Private greeting must still be delivered, not logged");
            }
            case RESET_CLEAR -> {
                verify(fixture.bindings).findChatId("backend", 7L);
                verify(fixture.chats).clearMemory("chat");
                assertTrue("Sorry — couldn't reset the conversation just now. Please try again.".equals(reply));
            }
            case RESET_SEND -> {
                verify(fixture.bindings).findChatId("backend", 7L);
                verify(fixture.chats).clearMemory("chat");
                assertTrue("Memory cleared. Say something to start fresh.".equals(reply));
            }
            case HELP_SEND -> assertTrue(reply.startsWith("Available commands:\n"));
        }
        verifyNoInteractions(fixture.messages);
        assertTelegramLog(phase.logger, Level.WARN, phase.logMessage);
        assertNoPayload();
    }

    enum TelegramEventFailure {
        TOPIC_LOOKUP,
        PUBLICATION,
        ASYNC_PUBLICATION,
        ACTIVATION
    }

    @ParameterizedTest
    @EnumSource(TelegramEventFailure.class)
    void telegramEventCallbacksNeverLogPrivateFailures(TelegramEventFailure phase) throws Exception {
        RedissonClient redisson = subclassMock(RedissonClient.class);
        RTopic topic = subclassMock(RTopic.class);
        when(redisson.getTopic(ChannelBackendEvents.TOPIC)).thenReturn(topic);
        TelegramChannelManager manager = subclassMock(TelegramChannelManager.class);
        var dispatch = new TelegramDispatchFixture();
        var plugin = new fun.freechat.channels.telegram.TelegramChannelPlugin(
                manager, new DefaultTelegramChannel(manager), dispatch.dispatcher);
        var runtime = new ChannelRuntime(new ChannelRegistry(List.of(plugin)));
        var bridge = new ChannelBackendEvents(redisson, runtime);
        try {
            runtime.start();
            await().atMost(Duration.ofSeconds(5))
                    .untilAsserted(() -> verify(manager).start(any()));
            if (phase == TelegramEventFailure.ACTIVATION) {
                AtomicReference<MessageListener<String>> callback = new AtomicReference<>();
                doAnswer(call -> {
                            callback.set(call.getArgument(1));
                            return 19;
                        })
                        .when(topic)
                        .addListener(eq(String.class), any());
                doThrow(FailureKind.RUNTIME.create()).doNothing().when(manager).activate("backend");
                bridge.subscribe();
                callback.get().onMessage(ChannelBackendEvents.TOPIC, null);
                callback.get().onMessage(ChannelBackendEvents.TOPIC, "backend");
                callback.get().onMessage(ChannelBackendEvents.TOPIC, "backend");
                await().atMost(Duration.ofSeconds(5))
                        .untilAsserted(() -> verify(manager, times(2)).activate("backend"));
            } else {
                if (phase == TelegramEventFailure.TOPIC_LOOKUP) {
                    when(redisson.getTopic(ChannelBackendEvents.TOPIC)).thenThrow(FailureKind.RUNTIME.create());
                } else if (phase == TelegramEventFailure.PUBLICATION) {
                    when(topic.publishAsync("backend")).thenThrow(FailureKind.RUNTIME.create());
                } else {
                    when(topic.publishAsync("backend"))
                            .thenReturn(new org.redisson.misc.CompletableFutureWrapper<>(
                                    CompletableFuture.<Long>failedFuture(FailureKind.RUNTIME.create())));
                }
                assertDoesNotThrow(() -> bridge.onBackendChanged(new CharacterBackendEvent(PAYLOAD, "backend")));
                assertTelegramLog(ChannelBackendEvents.class, Level.WARN, "Channel backend event publication deferred");
            }
        } finally {
            bridge.unsubscribe();
            runtime.stop();
        }
        if (phase == TelegramEventFailure.ACTIVATION) {
            verify(topic).removeListener(19);
            assertTelegramLog(ChannelRuntime.class, Level.WARN, "Channel {} backend refresh deferred");
        }
        assertTelegramDiagnosticsSafe();
    }

    enum TelegramDispatchFailure {
        BINDING,
        INCOMING_PERSISTENCE,
        START_LOOKUP,
        RESET_LOOKUP
    }

    @ParameterizedTest
    @EnumSource(TelegramDispatchFailure.class)
    void telegramPollingConsumersSanitizeEscapingFailuresAndContinueTheBatch(TelegramDispatchFailure phase)
            throws Exception {
        var dispatch = new TelegramDispatchFixture();
        switch (phase) {
            case BINDING, START_LOOKUP ->
                when(dispatch.bindings.getOrCreate(
                                eq("backend"), eq(7L), eq("private"), isNull(), isNull(), isNull(), isNull(), isNull()))
                        .thenThrow(FailureKind.RUNTIME.create())
                        .thenReturn("chat");
            case INCOMING_PERSISTENCE ->
                when(dispatch.messages.record("chat", 1L, null, "in", "text", PAYLOAD, null))
                        .thenThrow(FailureKind.RUNTIME.create());
            case RESET_LOOKUP ->
                when(dispatch.bindings.findChatId("backend", 7L)).thenThrow(FailureKind.RUNTIME.create());
        }
        String text =
                switch (phase) {
                    case START_LOOKUP -> "/start " + PAYLOAD;
                    case RESET_LOOKUP -> "/reset " + PAYLOAD;
                    default -> PAYLOAD;
                };
        try (var polling = new TelegramChannelManagerTest.Fixture()) {
            var plugin = new fun.freechat.channels.telegram.TelegramChannelPlugin(
                    polling.manager, new DefaultTelegramChannel(polling.manager), dispatch.dispatcher);
            var runtime = new ChannelRuntime(new ChannelRegistry(List.of(plugin)));
            try {
                runtime.start();
                var consumer = polling.registration().consumer();
                assertDoesNotThrow(() -> consumer.accept(List.of(telegramUpdate(1, text), telegramUpdate(2, null))));
                await().atMost(Duration.ofSeconds(5))
                        .untilAsserted(() ->
                                verify(dispatch.messages).record("chat", 2L, null, "in", "unsupported", null, null));
                await().atMost(Duration.ofSeconds(5)).until(() -> runtime.pendingReceives("telegram") == 0);
                verify(dispatch.bindings, times(phase == TelegramDispatchFailure.RESET_LOOKUP ? 1 : 2))
                        .getOrCreate(
                                eq("backend"), eq(7L), eq("private"), isNull(), isNull(), isNull(), isNull(), isNull());
                if (phase == TelegramDispatchFailure.INCOMING_PERSISTENCE) {
                    verify(dispatch.messages).record("chat", 1L, null, "in", "text", PAYLOAD, null);
                } else {
                    verify(dispatch.messages, never()).record(eq("chat"), eq(1L), any(), any(), any(), any(), any());
                }
                verifyNoInteractions(dispatch.chats, dispatch.sessions);
                verify(polling.client, never()).execute(any(SendMessage.class));
            } finally {
                runtime.stop();
            }
            assertTrue(events.list.stream()
                    .anyMatch(event -> "Channel {} receive operation ended with {}".equals(event.getMessage())));
        }
        assertTelegramDiagnosticsSafe();
    }

    enum TelegramManagerFailure {
        STARTUP_LOOKUP,
        ACCOUNT_LOOKUP,
        LOCK,
        REGISTER,
        DEACTIVATE,
        SHUTDOWN_API_CLOSE,
        SHUTDOWN_CLOSE,
        ADMISSION
    }

    @ParameterizedTest
    @EnumSource(TelegramManagerFailure.class)
    void telegramLifecycleFailuresKeepSafeDiagnosticsAndCleanup(TelegramManagerFailure phase) throws Exception {
        try (var fixture = new TelegramChannelManagerTest.Fixture()) {
            switch (phase) {
                case STARTUP_LOOKUP -> {
                    when(fixture.backends.selectMany(any(SelectStatementProvider.class)))
                            .thenReturn(List.of(
                                    new CharacterBackend().withBackendId("backend"),
                                    new CharacterBackend().withBackendId("next")));
                    when(fixture.backends.selectByPrimaryKey("backend")).thenThrow(FailureKind.RUNTIME.create());
                    when(fixture.backends.selectByPrimaryKey("next")).thenReturn(Optional.empty());
                }
                case ACCOUNT_LOOKUP ->
                    when(fixture.client.execute(any(org.telegram.telegrambots.meta.api.methods.GetMe.class)))
                            .thenThrow(telegramApiFailure());
                case LOCK ->
                    when(fixture.lock.tryLock()).thenAnswer(call -> {
                        fixture.owner.set(Thread.currentThread());
                        throw new IllegalStateException(PAYLOAD, telegramApiFailure());
                    });
                case REGISTER -> when(fixture.polling.start(anyString(), any())).thenThrow(telegramApiFailure());
                case DEACTIVATE, SHUTDOWN_API_CLOSE ->
                    doThrow(telegramApiFailure()).when(fixture.session).close();
                case SHUTDOWN_CLOSE ->
                    doThrow(FailureKind.RUNTIME.create()).when(fixture.session).close();
                default -> {}
            }
            fixture.start();
            if (phase == TelegramManagerFailure.STARTUP_LOOKUP) {
                verify(fixture.backends).selectByPrimaryKey("next");
                verifyNoInteractions(fixture.lock);
            } else if (phase == TelegramManagerFailure.ACCOUNT_LOOKUP) {
                assertNull(fixture.manager.getClient("backend"));
                verifyNoInteractions(fixture.lock);
            } else if (phase == TelegramManagerFailure.LOCK || phase == TelegramManagerFailure.REGISTER) {
                fixture.awaitOwnerExit();
                if (phase == TelegramManagerFailure.REGISTER) {
                    assertFalse(fixture.instances.getFirst().isActive());
                    verify(fixture.lock).unlock();
                }
                assertSame(fixture.client, fixture.manager.getClient("backend"));
            } else {
                var registration = fixture.registration();
                if (phase == TelegramManagerFailure.ADMISSION) {
                    registration.instance().admissionFailure = new IllegalStateException(PAYLOAD, telegramApiFailure());
                    registration.instance().failNext.set(true);
                    registration.consumer().accept(List.of(telegramUpdate(1, PAYLOAD), telegramUpdate(2, null)));
                    assertEquals(1, registration.instance().received.size());
                } else if (phase == TelegramManagerFailure.DEACTIVATE) {
                    fixture.manager.deactivate("backend");
                    fixture.awaitOwnerExit();
                    assertFalse(registration.instance().isActive());
                    assertNull(fixture.manager.getClient("backend"));
                } else {
                    fixture.manager.shutdown();
                    fixture.awaitOwnerExit();
                    assertFalse(registration.instance().isActive());
                    assertNull(fixture.manager.getClient("backend"));
                }
            }
            verify(fixture.lock, never()).forceUnlock();
            assertTrue(events.list.stream()
                    .anyMatch(event -> TelegramChannelManager.class.getName().equals(event.getLoggerName())
                            && event.getLevel() == Level.WARN));
        }
        assertTelegramDiagnosticsSafe();
    }

    private static <T> T subclassMock(Class<T> type) {
        return mock(type, withSettings().mockMaker(MockMakers.SUBCLASS));
    }

    private static TelegramApiException telegramApiFailure() {
        var failure = new TelegramApiException(PAYLOAD, FailureKind.RUNTIME.create());
        failure.addSuppressed(new IOException(PAYLOAD));
        return failure;
    }

    private static Update telegramUpdate(int messageId, String text) throws IOException {
        Message message = new Message();
        message.setChat(InfoUtils.defaultMapper().readValue("{\"id\":7,\"type\":\"private\"}", Chat.class));
        message.setMessageId(messageId);
        message.setText(text);
        if (text != null && text.startsWith("/")) {
            MessageEntity command = new MessageEntity("bot_command", 0, text.split("\\s+", 2)[0].length());
            message.setEntities(List.of(command));
            assertTrue(message.isCommand(), "Fixture must enter the real command dispatcher");
        }
        Update update = new Update();
        update.setMessage(message);
        return update;
    }

    private void assertTelegramLog(Class<?> logger, Level level, String message) {
        List<ILoggingEvent> matching = events.list.stream()
                .filter(event -> logger.getName().equals(event.getLoggerName())
                        && level.equals(event.getLevel())
                        && message.equals(event.getMessage()))
                .toList();
        assertEquals(1, matching.size(), "The intended catch boundary must log exactly once");
        assertTrue(matching.getFirst().getThrowableProxy() == null, "Exceptions must not be attached to diagnostics");
        Object[] arguments = matching.getFirst().getArgumentArray();
        if (arguments != null) {
            for (Object argument : arguments) {
                assertFalse(argument instanceof Throwable, "Exception arguments must not reach diagnostics");
            }
        }
    }

    /** Service-owned run events with independently controlled settlement; no raw TokenStream API. */
    private static final class TelegramRun implements ChatRunHandle {
        final CompletableFuture<Void> settlement = new CompletableFuture<>();
        final CompletableFuture<Void> eventDelivery = new CompletableFuture<>();
        final AtomicInteger cancelled = new AtomicInteger();
        Consumer<ChatRunEvent> observer;
        RuntimeException cancellationFailure;
        long seq;

        void start(Consumer<ChatRunEvent> listener) {
            observer = listener;
            emit("run.queued", Map.of("phase", "queued"));
        }

        void emit(String event, Map<String, Object> data) {
            observer.accept(new ChatRunEvent(event, runId(), "chat", ++seq, Instant.now(), data));
        }

        void complete(String body) {
            emit("run.status", Map.of("phase", "finalizing"));
            emit(
                    "run.completed",
                    Map.of(
                            "response",
                            dev.langchain4j.model.chat.response.ChatResponse.builder()
                                    .aiMessage(dev.langchain4j.data.message.AiMessage.from(body))
                                    .build(),
                            "completed",
                            true,
                            "partial",
                            false));
        }

        void fail(String errorCode, String safeMessage, boolean partial) {
            assertFalse(safeMessage.contains(PAYLOAD), "Only service-approved safe text belongs in run.failed");
            Map<String, Object> data = new HashMap<>(
                    Map.of("errorCode", errorCode, "message", safeMessage, "completed", false, "partial", partial));
            if ("CHAT_MEMORY_PREPARING".equals(errorCode)) {
                data.put("retryAfter", 1);
            }
            emit("run.failed", data);
        }

        public String runId() {
            return "run";
        }

        public CompletableFuture<Void> settled() {
            return settlement;
        }

        public CompletableFuture<Void> eventsDelivered() {
            return eventDelivery;
        }

        public void cancel() {
            cancelled.incrementAndGet();
            if (cancellationFailure != null) {
                throw cancellationFailure;
            }
        }
    }

    private static final class TelegramDispatchFixture {
        final TelegramTurn turn;
        final TgChatBindingService bindings = subclassMock(TgChatBindingService.class);
        final TgMessageService messages = subclassMock(TgMessageService.class);
        final ChatService chats = subclassMock(ChatService.class);
        final ChatSessionService sessions = subclassMock(ChatSessionService.class);
        final TelegramUpdateDispatcher dispatcher;

        TelegramDispatchFixture() throws TelegramApiException {
            turn = new TelegramTurn();
            when(bindings.getOrCreate(
                            eq("backend"), eq(7L), eq("private"), isNull(), isNull(), isNull(), isNull(), isNull()))
                    .thenReturn("chat");
            when(bindings.findChatId("backend", 7L)).thenReturn("chat");
            dispatcher = new TelegramUpdateDispatcher(
                    List.of(new StartCommand(bindings, sessions), new ResetCommand(bindings, chats), new HelpCommand()),
                    new ChatBindingTelegramMessageHandler(bindings, messages, chats));
        }
    }

    /** Controlled public SPI: no access to emitter, manager or scheduler private state. */
    private static final class TelegramTurn implements ChannelTurnContext, ChannelOutbound {
        final TelegramClient client = subclassMock(TelegramClient.class);
        final DefaultTelegramChannel transport;
        final Message textMessage = new Message();
        final ScheduledFuture<?> timer = subclassMock(ScheduledFuture.class);
        final AtomicInteger typingClosed = new AtomicInteger();
        final List<Runnable> cancellations = new CopyOnWriteArrayList<>();
        RuntimeException cancelRegistrationFailure;
        int failCancelRegistrationAt;
        int cancelRegistrations;
        Runnable scheduled;
        boolean cancelled;

        TelegramTurn() throws TelegramApiException {
            var manager = subclassMock(TelegramChannelManager.class);
            when(manager.getClient("backend")).thenReturn(client);
            transport = new DefaultTelegramChannel(manager);
            textMessage.setMessageId(42);
            Message photo = new Message();
            photo.setMessageId(43);
            when(client.execute(any(SendMessage.class))).thenReturn(textMessage);
            when(client.execute(any(SendPhoto.class))).thenReturn(photo);
            when(client.execute(any(EditMessageText.class))).thenReturn(Boolean.TRUE);
            when(client.execute(any(SendChatAction.class))).thenReturn(Boolean.TRUE);
        }

        public ChannelAddress address() {
            return new ChannelAddress("telegram", "backend", "7");
        }

        public ChannelOutbound outbound() {
            return this;
        }

        public Instant deadline() {
            return Instant.now().plusSeconds(60);
        }

        public boolean isCancelled() {
            return cancelled;
        }

        public void onCancel(Runnable action) {
            if (++cancelRegistrations == failCancelRegistrationAt) {
                throw cancelRegistrationFailure;
            }
            cancellations.add(action);
        }

        public ScheduledFuture<?> schedule(Runnable action, Duration delay) {
            assertEquals(Duration.ofMillis(500), delay);
            scheduled = action;
            return timer;
        }

        public AutoCloseable typing(Duration interval) {
            assertEquals(Duration.ofSeconds(4), interval);
            sendTyping(() -> true);
            return () -> typingClosed.incrementAndGet();
        }

        public boolean supports(Class<?> capability) {
            return capability.isInstance(transport);
        }

        public CompletableFuture<ChannelReceipt> sendText(ChannelText text) {
            return attempt(() -> transport.sendText(address(), text));
        }

        public CompletableFuture<ChannelReceipt> sendMedia(ChannelMedia media) {
            return attempt(() -> transport.sendMedia(address(), media));
        }

        public CompletableFuture<Void> editText(String id, ChannelText text) {
            return attempt(() -> {
                transport.editText(address(), id, text);
                return null;
            });
        }

        public CompletableFuture<Void> sendTyping(BooleanSupplier needed) {
            return attempt(() -> {
                if (needed.getAsBoolean()) transport.sendTyping(address());
                return null;
            });
        }

        void flush() {
            assertNotNull(scheduled);
            Runnable action = scheduled;
            scheduled = null;
            action.run();
        }

        void cancel() {
            cancelled = true;
            List.copyOf(cancellations).forEach(Runnable::run);
        }

        private <T> CompletableFuture<T> attempt(Supplier<T> call) {
            try {
                return CompletableFuture.completedFuture(call.get());
            } catch (RuntimeException failure) {
                return CompletableFuture.failedFuture(failure);
            }
        }
    }

    private ChannelFailure assertSafeChannelFailure(CompletableFuture<?> result) {
        var failure =
                assertThrows(java.util.concurrent.ExecutionException.class, () -> result.get(5, TimeUnit.SECONDS));
        ChannelFailure safe = assertInstanceOf(ChannelFailure.class, failure.getCause());
        assertNull(safe.getCause());
        assertEquals(0, safe.getSuppressed().length);
        assertFalse(safe.getMessage().contains(PAYLOAD));
        return safe;
    }

    private void assertTelegramDiagnosticsSafe() {
        assertNoPayload();
        for (ILoggingEvent event : events.list) {
            if (event.getLoggerName().startsWith("fun.freechat.channels.")
                    || event.getLoggerName().startsWith("fun.freechat.service.channel.")) {
                assertNull(event.getThrowableProxy(), "Channel diagnostics must not attach exceptions");
                if (event.getArgumentArray() != null) {
                    for (Object argument : event.getArgumentArray()) {
                        assertFalse(argument instanceof Throwable);
                    }
                }
            }
        }
    }

    @SuppressWarnings("unchecked")
    private void exercise(Sink sink) throws Exception {
        switch (sink) {
            case SQL_TRANSLATION -> {
                var codes = new SQLErrorCodes();
                codes.setBadSqlGrammarCodes("1064");
                var translator =
                        new MyBatisExceptionTranslator(() -> new SQLErrorCodeSQLExceptionTranslator(codes), false);
                assertTrue(translator.translateExceptionIfPossible(
                                new PersistenceException(PAYLOAD, new SQLException(PAYLOAD, "42000", 1064)))
                        != null);
            }
            case DATASOURCE_CLEANUP, JDBC_CLEANUP -> {
                Connection connection = mock(Connection.class, withSettings().mockMaker(MockMakers.SUBCLASS));
                DataSource source = mock(DataSource.class, withSettings().mockMaker(MockMakers.SUBCLASS));
                when(source.getConnection()).thenReturn(connection);
                when(connection.getAutoCommit()).thenReturn(true);
                doThrow(new SQLException(PAYLOAD)).when(connection).setAutoCommit(true);
                PlatformTransactionManager manager = sink == Sink.JDBC_CLEANUP
                        ? new JdbcTransactionManager(source)
                        : new DataSourceTransactionManager(source);
                assertEquals("safe", new TransactionTemplate(manager).execute(status -> "safe"));
                verify(connection).commit();
                verify(connection).setAutoCommit(true);
                verify(connection).close();
            }
            case CONNECTION_RESET -> {
                Connection connection = mock(Connection.class, withSettings().mockMaker(MockMakers.SUBCLASS));
                doThrow(new SQLException(PAYLOAD))
                        .when(connection)
                        .setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
                DataSourceUtils.resetConnectionAfterTransaction(
                        connection, Connection.TRANSACTION_READ_COMMITTED, false);
                verify(connection).setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            }
            case CONNECTION_RELEASE -> {
                Connection connection = mock(Connection.class, withSettings().mockMaker(MockMakers.SUBCLASS));
                doThrow(new SQLException(PAYLOAD)).when(connection).close();
                DataSourceUtils.releaseConnection(connection, null);
                verify(connection).close();
            }
            case RETRY -> {
                var attempts = new AtomicInteger();
                String result = RetryUtils.retryPolicyBuilder()
                        .maxRetries(2)
                        .delayMillis(0)
                        .jitterScale(0)
                        .build()
                        .withRetry(() -> {
                            if (attempts.incrementAndGet() == 1) {
                                throw new IOException(PAYLOAD);
                            }
                            return "safe";
                        });
                assertEquals("safe", result);
                assertEquals(2, attempts.get());
            }
            case SSE_DECODER ->
                ServerSentEventListenerUtils.ignoringExceptions(() -> {
                    try {
                        InfoUtils.defaultMapper().readTree("{\"content\": " + PAYLOAD + "}");
                    } catch (IOException failure) {
                        sneaky(failure);
                    }
                });
            case AZURE_DECODER -> {
                InputStream brokenBody = new InputStream() {
                    @Override
                    public int read() throws IOException {
                        throw new IOException(PAYLOAD);
                    }
                };
                Throwable failure = caught(() ->
                        new DefaultJsonSerializer().deserialize(brokenBody, TypeReference.createInstance(Map.class)));
                assertTrue(failure instanceof java.io.UncheckedIOException, "Decoder must still report failure");
            }
            case DASHSCOPE_WEBSOCKET -> {
                var client = new OkHttpWebSocketClient(new OkHttpClient(), false);
                client.onMessage(
                        null, "{\"header\":{\"event\":\"task-started\"},\"payload\":{},\"extra\":\"" + PAYLOAD + "\"}");
                try (Response response = new Response.Builder()
                        .request(new Request.Builder()
                                .url("https://unused.invalid")
                                .build())
                        .protocol(okhttp3.Protocol.HTTP_1_1)
                        .code(500)
                        .message("synthetic failure")
                        .body(ResponseBody.create(MediaType.parse("application/json"), errorEvent()))
                        .build()) {
                    client.onFailure(null, new IOException(PAYLOAD), response);
                }
            }
        }
    }

    private static String errorEvent() {
        return "{\"code\":\"SyntheticError\",\"message\":\"" + PAYLOAD + "\",\"request_id\":\"safe-id\"}";
    }

    private void applyProductionLoggerRules() throws Exception {
        var builder = DocumentBuilderFactory.newInstance().newDocumentBuilder();
        var rules = builder.newDocument();
        Element configuration = rules.createElement("configuration");
        rules.appendChild(configuration);
        // Load the shipped logger elements through Logback, not hand-coded levels. Never load its file appenders.
        try (InputStream stream = getClass().getResourceAsStream("/logback-spring.xml")) {
            assertNotNull(stream);
            var production = builder.parse(stream);
            var loggers = production.getElementsByTagName("logger");
            for (int i = 0; i < loggers.getLength(); ++i) {
                configuration.appendChild(rules.importNode(loggers.item(i), false));
            }
        }
        var bytes = new ByteArrayOutputStream();
        TransformerFactory.newInstance().newTransformer().transform(new DOMSource(rules), new StreamResult(bytes));
        var configurator = new JoranConfigurator();
        configurator.setContext(context);
        configurator.doConfigure(new ByteArrayInputStream(bytes.toByteArray()));
    }

    private void assertNoPayload() {
        assertFalse(
                events.list.stream().anyMatch(MemoryPrivacyLoggingTest::containsPayload),
                "Payload found in a log event; deliberately omitted from diagnostics");
    }

    private static boolean containsPayload(ILoggingEvent event) {
        if (contains(event.getMessage())
                || contains(event.getFormattedMessage())
                || containsPayload(event.getThrowableProxy())) {
            return true;
        }
        if (event.getArgumentArray() != null) {
            for (Object argument : event.getArgumentArray()) {
                if (contains(String.valueOf(argument))
                        || argument instanceof Throwable failure && throwableContainsPayload(failure)) {
                    return true;
                }
            }
        }
        return event.getMDCPropertyMap().values().stream().anyMatch(MemoryPrivacyLoggingTest::contains);
    }

    private static boolean containsPayload(IThrowableProxy failure) {
        if (failure == null) {
            return false;
        }
        if (contains(failure.getMessage()) || containsPayload(failure.getCause())) {
            return true;
        }
        if (failure.getSuppressed() != null) {
            for (IThrowableProxy suppressed : failure.getSuppressed()) {
                if (containsPayload(suppressed)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean throwableContainsPayload(Throwable failure) {
        if (contains(failure.getMessage())
                || failure.getCause() != null && throwableContainsPayload(failure.getCause())) {
            return true;
        }
        for (Throwable suppressed : failure.getSuppressed()) {
            if (throwableContainsPayload(suppressed)) {
                return true;
            }
        }
        return false;
    }

    private static boolean contains(String value) {
        return value != null && value.contains(PAYLOAD);
    }

    private static void assertSanitized(Throwable failure, String message, boolean fatal) {
        assertNotNull(failure, "Failure must propagate");
        assertTrue(message.equals(failure.getMessage()), "Failure text must be fixed, not payload-bearing");
        assertTrue(failure.getCause() == null, "Original cause must not escape");
        assertEquals(0, failure.getSuppressed().length);
        assertEquals(fatal, failure instanceof Error);
        assertTrue(fatal || failure instanceof IllegalStateException);
    }

    private static Throwable caught(ThrowingAction action) {
        try {
            action.run();
            return null;
        } catch (Throwable failure) {
            return failure;
        }
    }

    @SuppressWarnings("unchecked")
    private static <T, E extends Throwable> T sneaky(Throwable failure) throws E {
        throw (E) failure;
    }

    @FunctionalInterface
    private interface ThrowingAction {
        void run() throws Throwable;
    }

    private record SavedLogger(Level level, boolean additive, List<Appender<ILoggingEvent>> appenders) {}

    private static final class TestTransactions implements PlatformTransactionManager {
        Throwable beginFailure;
        Throwable commitFailure;
        Throwable rollbackFailure;
        int commits;
        int rollbacks;
        int propagation;
        int isolation;

        @Override
        public TransactionStatus getTransaction(TransactionDefinition definition) {
            propagation = definition.getPropagationBehavior();
            isolation = definition.getIsolationLevel();
            if (beginFailure != null) {
                return sneaky(beginFailure);
            }
            return new SimpleTransactionStatus();
        }

        @Override
        public void commit(TransactionStatus status) {
            ++commits;
            if (commitFailure != null) {
                sneaky(commitFailure);
            }
        }

        @Override
        public void rollback(TransactionStatus status) {
            ++rollbacks;
            if (rollbackFailure != null) {
                sneaky(rollbackFailure);
            }
        }
    }
}
