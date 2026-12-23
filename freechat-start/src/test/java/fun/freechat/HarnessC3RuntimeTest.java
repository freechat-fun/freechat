package fun.freechat;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.output.FinishReason;
import dev.langchain4j.model.output.TokenUsage;
import dev.langchain4j.store.memory.chat.InMemoryChatMemoryStore;
import fun.freechat.service.chat.ChatSession;
import fun.freechat.service.chat.MemoryUsage;
import fun.freechat.service.chat.harness.BudgetLedger;
import fun.freechat.service.chat.harness.DiagnosticAwareException;
import fun.freechat.service.chat.harness.DiagnosticRecord;
import fun.freechat.service.chat.harness.DiagnosticSink;
import fun.freechat.service.chat.harness.HarnessProperties;
import fun.freechat.service.chat.harness.RunQuotaRepository;
import fun.freechat.service.chat.memory.LongTermMemoryProperties;
import fun.freechat.service.chat.memory.MemoryBounds;
import fun.freechat.service.chat.memory.MemoryInvocation;
import fun.freechat.service.chat.memory.MemoryModelResolver;
import fun.freechat.service.chat.memory.MemoryPublicationRepository;
import fun.freechat.service.chat.memory.MemoryPublisher;
import fun.freechat.service.chat.memory.MemoryScope;
import fun.freechat.service.chat.memory.MemorySourceReader;
import fun.freechat.service.chat.memory.MemoryTurnRepository;
import fun.freechat.service.enums.EmbeddingStoreType;
import fun.freechat.service.enums.PromptFormat;
import fun.freechat.service.prompt.ChatPromptContent;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.core.io.ClassPathResource;

/** Slice C3 unit tests: R07 maxToolRounds decoupling, R11 innermost DiagnosticSink, B03 BudgetLedger, and §15 config. */
@Timeout(10)
class HarnessC3RuntimeTest {

    @Test
    void r07ForegroundMaxToolRoundsIsDecoupledFromLtmProperties() {
        LongTermMemoryProperties ltmProps = new LongTermMemoryProperties();
        ltmProps.setMaxToolRounds(1); // LTM background extraction limit = 1

        HarnessProperties harnessProps = new HarnessProperties();
        harnessProps.getForeground().setMaxToolRounds(3); // Foreground limit = 3

        MemoryTurnRepository turns = mock(MemoryTurnRepository.class);
        MemoryScope scope =
                new MemoryScope("chat-r07", "user-1", "char-1", 1L, EmbeddingStoreType.longTermMemoryTypeForLang("en"));
        MemoryTurnRepository.TurnLease lease = new MemoryTurnRepository.TurnLease(
                scope, "turn-1", LocalDateTime.now().plusMinutes(5), 1L);
        var state =
                new fun.freechat.model.ChatMemoryState().withChatId("chat-r07").withFingerprint("fp-1");
        when(turns.read("chat-r07")).thenReturn(Optional.of(state));

        MemoryModelResolver.Resolved resolved = new MemoryModelResolver.Resolved(
                mock(ChatModel.class), "gpt-test", "en", "", "", "fp-1", "char-1", "user-1", 5, 5, null);
        MemoryInvocation invocation = new MemoryInvocation(
                lease,
                resolved,
                turns,
                mock(MemorySourceReader.class),
                mock(MemoryPublicationRepository.class),
                mock(MemoryPublisher.class),
                mock(MemoryBounds.class),
                ltmProps,
                harnessProps.getForeground().getMaxToolRounds());

        ToolExecutionRequest toolReq = ToolExecutionRequest.builder()
                .id("c1")
                .name("ping")
                .arguments("{}")
                .build();
        ChatResponse toolResp = ChatResponse.builder()
                .aiMessage(AiMessage.from(toolReq))
                .tokenUsage(new TokenUsage(5, 2))
                .finishReason(FinishReason.TOOL_EXECUTION)
                .build();

        // Rounds 1, 2, 3 succeed (would have failed at round 2 if coupled to ltmProps.maxToolRounds=1!).
        assertTrue(invocation.response("call-1", toolResp));
        assertTrue(invocation.response("call-2", toolResp));
        assertTrue(invocation.response("call-3", toolResp));

        // Round 4 exceeds foregroundMaxToolRounds=3 and is rejected.
        assertThrows(IllegalStateException.class, () -> invocation.response("call-4", toolResp));
    }

    @Test
    void r11InnermostDiagnosticSinkCapturesRedactedCauseBeforeOuterWrapperDiscardsIt() {
        DiagnosticSink sink = new DiagnosticSink(null);
        ToolSpecification failingSpec =
                ToolSpecification.builder().name("boom_tool").build();
        AtomicInteger calls = new AtomicInteger();

        ChatSession base = ChatSession.builder()
                .chatModel(new ChatModel() {
                    @Override
                    public ChatResponse doChat(ChatRequest request) {
                        if (calls.incrementAndGet() == 1) {
                            return ChatResponse.builder()
                                    .aiMessage(AiMessage.from(ToolExecutionRequest.builder()
                                            .id("tc-1")
                                            .name("boom_tool")
                                            .arguments("{}")
                                            .build()))
                                    .finishReason(FinishReason.TOOL_EXECUTION)
                                    .build();
                        }
                        return ChatResponse.builder()
                                .aiMessage(AiMessage.from("should not reach"))
                                .finishReason(FinishReason.STOP)
                                .build();
                    }
                })
                .chatMemory(MessageWindowChatMemory.builder()
                        .id("chat-diag")
                        .maxMessages(20)
                        .chatMemoryStore(new InMemoryChatMemoryStore())
                        .build())
                .prompt(new ChatPromptContent())
                .promptFormat(PromptFormat.MUSTACHE)
                .variables(new HashMap<>())
                .memoryUsage(new MemoryUsage(0L, new TokenUsage(0, 0)))
                .tools(Map.of(failingSpec, (req, memId) -> {
                    throw new IllegalArgumentException(
                            "Upstream 502 with Bearer super-secret-jwt-token and sk-live-secret123456");
                }))
                .build();

        var invocation = base.forInvocation(base.getChatMemory("chat-diag"), null, List.of(), 5, () -> {}, sink);
        invocation.getChatMemory("chat-diag").add(SystemMessage.from("sys"));
        invocation.getChatMemory("chat-diag").add(UserMessage.from("run boom"));

        // Direct invocation of the wrapped tool executor must throw DiagnosticAwareException
        // with public-safe message and a valid diagnosticId pointing to the redacted original cause.
        var wrappedExecutor = invocation.getToolExecutors().get("boom_tool");
        DiagnosticAwareException thrown = assertThrows(
                DiagnosticAwareException.class,
                () -> wrappedExecutor.execute(
                        ToolExecutionRequest.builder()
                                .id("tc-1")
                                .name("boom_tool")
                                .arguments("{}")
                                .build(),
                        "chat-diag"));

        assertEquals("TOOL_EXECUTION_FAILED", thrown.errorCode());
        assertEquals("Chat tool execution failed", thrown.getMessage());
        assertFalse(thrown.getMessage().contains("super-secret"));
        assertFalse(thrown.getMessage().contains("sk-live"));

        DiagnosticRecord record = sink.find(thrown.diagnosticId()).orElseThrow();
        assertEquals(IllegalArgumentException.class.getName(), record.exceptionClass());
        assertEquals("boom_tool", record.toolName());
        assertEquals("chat-diag", record.chatId());
        assertTrue(record.sanitizedMessage().contains("[REDACTED]"));
        assertFalse(record.sanitizedMessage().contains("super-secret-jwt-token"));
        assertFalse(record.sanitizedMessage().contains("sk-live-secret123456"));
        assertFalse(record.stackSummary().isBlank());
    }

    @Test
    void b03BudgetLedgerEnforcesPreflightInputBoundsDispatchOnlyModeAndRetryDeadline() {
        BudgetLedger ledger = new BudgetLedger(mock(RunQuotaRepository.class));
        Instant now = Instant.parse("2026-12-23T12:00:00Z");
        Instant deadline = now.plusSeconds(30);

        // Oversized input rejected with 0 dispatches.
        var oversized = ledger.checkBeforeDispatch(
                new BudgetLedger.PreflightRequest(50_000, 32_000, 0, 10, now, deadline, false));
        assertFalse(oversized.allowed());
        assertEquals("INPUT_TOKEN_LIMIT_EXCEEDED", oversized.errorCode());
        assertEquals(BudgetLedger.BudgetMode.EXACT, oversized.mode());

        // Implicit SDK retries => DISPATCH_ONLY mode declared.
        var implicit = ledger.checkBeforeDispatch(
                new BudgetLedger.PreflightRequest(1_000, 32_000, 0, 10, now, deadline, true));
        assertTrue(implicit.allowed());
        assertEquals(BudgetLedger.BudgetMode.DISPATCH_ONLY, implicit.mode());

        // Retry-After within deadline allowed and honored.
        var retryOk = ledger.computeNextRetryAt(
                1, 3, Duration.ofSeconds(1), Duration.ofSeconds(30), Duration.ofSeconds(10), now, deadline);
        assertEquals(Optional.of(now.plusSeconds(10)), retryOk);

        // Retry-After exceeding deadline rejected (never crosses deadline).
        var retryPastDeadline = ledger.computeNextRetryAt(
                1, 3, Duration.ofSeconds(1), Duration.ofSeconds(30), Duration.ofSeconds(45), now, deadline);
        assertTrue(retryPastDeadline.isEmpty());
    }

    @Test
    void applicationYmlConfiguresHikariPoolSizeAndAsyncRequestTimeout() throws Exception {
        String yaml = new String(
                new ClassPathResource("application.yml").getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(yaml.contains("maximumPoolSize: ${HIKARI_MAX_POOL_SIZE:32}"));
        assertTrue(yaml.contains("requestTimeout: 600000"));
    }
}
