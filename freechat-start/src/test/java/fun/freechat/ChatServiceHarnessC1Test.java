package fun.freechat;

import static fun.freechat.service.enums.ChatVar.CHARACTER_NICKNAME;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ImageContent;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.TextContent;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.chat.response.CompleteToolCall;
import dev.langchain4j.model.chat.response.PartialResponse;
import dev.langchain4j.model.chat.response.PartialResponseContext;
import dev.langchain4j.model.chat.response.StreamingChatResponseHandler;
import dev.langchain4j.model.chat.response.StreamingHandle;
import dev.langchain4j.model.moderation.Moderation;
import dev.langchain4j.model.moderation.ModerationModel;
import dev.langchain4j.model.output.FinishReason;
import dev.langchain4j.model.output.TokenUsage;
import dev.langchain4j.rag.AugmentationResult;
import dev.langchain4j.rag.RetrievalAugmentor;
import dev.langchain4j.rag.content.Content;
import dev.langchain4j.service.TokenStream;
import dev.langchain4j.store.memory.chat.InMemoryChatMemoryStore;
import fun.freechat.model.ChatContext;
import fun.freechat.service.character.CharacterService;
import fun.freechat.service.chat.ChatContextService;
import fun.freechat.service.chat.ChatExecution;
import fun.freechat.service.chat.ChatMemoryService;
import fun.freechat.service.chat.ChatSession;
import fun.freechat.service.chat.ChatSessionService;
import fun.freechat.service.chat.LongTermChatMemoryStore;
import fun.freechat.service.chat.MemoryUsage;
import fun.freechat.service.chat.impl.ChatServiceImpl;
import fun.freechat.service.chat.impl.ChatTaskQueueManager;
import fun.freechat.service.chat.prompt.PromptCompiler;
import fun.freechat.service.enums.PromptFormat;
import fun.freechat.service.prompt.ChatPromptContent;
import fun.freechat.service.prompt.PromptService;
import fun.freechat.service.rag.RagTaskService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.ReentrantLock;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.test.util.ReflectionTestUtils;

/** Slice C1 verification tests for single-render PromptCompiler wiring, RAG handling, and concurrent streaming moderation. */
@Timeout(10)
class ChatServiceHarnessC1Test {

    private static ChatTaskQueueManager localQueueManager() {
        RedissonClient redisson = mock(RedissonClient.class);
        when(redisson.getLock(anyString())).thenAnswer(inv -> {
            ReentrantLock delegate = new ReentrantLock();
            RLock lock = mock(RLock.class);
            doAnswer(a -> {
                        delegate.lock();
                        return null;
                    })
                    .when(lock)
                    .lock();
            doAnswer(a -> {
                        delegate.unlock();
                        return null;
                    })
                    .when(lock)
                    .unlock();
            when(lock.isHeldByCurrentThread()).thenAnswer(a -> delegate.isHeldByCurrentThread());
            return lock;
        });
        return new ChatTaskQueueManager(redisson);
    }

    private static ChatPromptContent promptOf(String system) {
        ChatPromptContent content = new ChatPromptContent();
        content.setSystem(system);
        return content;
    }

    private static ChatMemory memoryOf(String id, InMemoryChatMemoryStore store) {
        return MessageWindowChatMemory.builder()
                .id(id)
                .maxMessages(20)
                .chatMemoryStore(store)
                .build();
    }

    private static MemoryUsage zeroUsage() {
        return new MemoryUsage(0L, new TokenUsage(0, 0));
    }

    @Test
    void noRagRendersSystemPromptOnlyOnceAndPreservesMultimodalInputWithoutMutatingSessionVars() {
        PromptService promptService = mock(PromptService.class);
        when(promptService.apply(any(String.class), anyMap(), eq(PromptFormat.MUSTACHE)))
                .thenAnswer(inv -> {
                    String tpl = inv.getArgument(0);
                    Map<String, Object> vars = inv.getArgument(1);
                    return tpl.replace("{{CHARACTER_NICKNAME}}", String.valueOf(vars.get(CHARACTER_NICKNAME.text())));
                });
        PromptCompiler compiler = new PromptCompiler(promptService, null);

        ChatContextService chatContextService = mock(ChatContextService.class);
        when(chatContextService.get("chat-1")).thenReturn(new ChatContext().withChatId("chat-1"));
        when(chatContextService.getCharacterUid("chat-1")).thenReturn("char-uid-1");
        RagTaskService ragTaskService = mock(RagTaskService.class);
        when(ragTaskService.hasAnyTask("char-uid-1")).thenReturn(false);
        ChatMemoryService chatMemoryService = mock(ChatMemoryService.class);
        when(chatMemoryService.getLang("chat-1")).thenReturn("zh-CN");

        InMemoryChatMemoryStore store = new InMemoryChatMemoryStore();
        List<ChatMessage> observedRequest = new ArrayList<>();
        ChatModel chatModel = new ChatModel() {
            @Override
            public ChatResponse doChat(ChatRequest request) {
                observedRequest.clear();
                observedRequest.addAll(request.messages());
                return ChatResponse.builder()
                        .aiMessage(AiMessage.from("收到"))
                        .tokenUsage(new TokenUsage(10, 5))
                        .finishReason(FinishReason.STOP)
                        .build();
            }
        };

        Map<String, Object> sessionVars = new HashMap<>();
        sessionVars.put(CHARACTER_NICKNAME.text(), "小晴");
        Map<String, Object> originalVars = new HashMap<>(sessionVars);

        RetrievalAugmentor unusedRetriever = mock(RetrievalAugmentor.class);
        ChatSession session = ChatSession.builder()
                .chatModel(chatModel)
                .chatMemory(memoryOf("chat-1", store))
                .prompt(promptOf("你是{{CHARACTER_NICKNAME}}。"))
                .promptFormat(PromptFormat.MUSTACHE)
                .variables(sessionVars)
                .retriever(unusedRetriever)
                .memoryUsage(zeroUsage())
                .build();

        ChatSessionService sessionService = mock(ChatSessionService.class);
        when(sessionService.get(any(ChatContext.class))).thenReturn(session);
        LongTermChatMemoryStore longTermStore = mock(LongTermChatMemoryStore.class);
        when(longTermStore.open(eq("chat-1"), any())).thenReturn(Optional.empty());

        ChatServiceImpl service = new ChatServiceImpl();
        ReflectionTestUtils.setField(service, "promptService", promptService);
        ReflectionTestUtils.setField(service, "promptCompiler", compiler);
        ReflectionTestUtils.setField(service, "chatSessionService", sessionService);
        ReflectionTestUtils.setField(service, "chatContextService", chatContextService);
        ReflectionTestUtils.setField(service, "chatMemoryService", chatMemoryService);
        ReflectionTestUtils.setField(service, "ragTaskService", ragTaskService);
        ReflectionTestUtils.setField(service, "longTermChatMemoryStore", longTermStore);
        ReflectionTestUtils.setField(service, "queueManager", localQueueManager());

        UserMessage multimodal =
                UserMessage.from(TextContent.from("看看这张图"), ImageContent.from("https://example.com/a.png"));
        var reply = service.send("chat-1", multimodal, "客厅");

        assertNotNull(reply);
        assertEquals("收到", reply.getLeft().aiMessage().text());
        // No RAG tasks => system template rendered exactly once; retriever never invoked.
        verify(promptService, times(1)).apply(any(String.class), anyMap(), eq(PromptFormat.MUSTACHE));
        verifyNoInteractions(unusedRetriever);
        // Cached session variables were never mutated.
        assertEquals(originalVars, sessionVars);
        // Multimodal content was preserved intact.
        UserMessage sentUser = observedRequest.stream()
                .filter(UserMessage.class::isInstance)
                .map(UserMessage.class::cast)
                .findFirst()
                .orElseThrow();
        assertEquals(2, sentUser.contents().size());
        assertInstanceOf(TextContent.class, sentUser.contents().get(0));
        assertInstanceOf(ImageContent.class, sentUser.contents().get(1));
        // Compiled system prompt includes Chinese platform rules and dynamic context.
        SystemMessage sentSystem = observedRequest.stream()
                .filter(SystemMessage.class::isInstance)
                .map(SystemMessage.class::cast)
                .findFirst()
                .orElseThrow();
        assertTrue(sentSystem.text().contains("[FreeChat 平台基础规则 | version=fc-platform-v1]"));
        assertTrue(sentSystem.text().contains("你是小晴。"));
        assertTrue(sentSystem.text().contains("[source=message_context trust=data]\n客厅"));
    }

    @Test
    void ragHitAndFailureShareStaticPrefixAndContinueBestEffort() {
        PromptService promptService = mock(PromptService.class);
        when(promptService.apply(any(String.class), anyMap(), eq(PromptFormat.MUSTACHE)))
                .thenAnswer(inv -> inv.getArgument(0));
        PromptCompiler compiler = new PromptCompiler(promptService, null);

        ChatContextService chatContextService = mock(ChatContextService.class);
        when(chatContextService.get("chat-rag")).thenReturn(new ChatContext().withChatId("chat-rag"));
        when(chatContextService.getCharacterUid("chat-rag")).thenReturn("char-rag");
        RagTaskService ragTaskService = mock(RagTaskService.class);
        when(ragTaskService.hasAnyTask("char-rag")).thenReturn(true);
        CharacterService characterService = mock(CharacterService.class);
        when(characterService.getNameByUid("char-rag")).thenReturn("Archivist");
        ChatMemoryService chatMemoryService = mock(ChatMemoryService.class);
        when(chatMemoryService.getLang("chat-rag")).thenReturn("en");

        AtomicInteger retrieverCalls = new AtomicInteger();
        RetrievalAugmentor retriever = request -> {
            if (retrieverCalls.incrementAndGet() == 1) {
                return AugmentationResult.builder()
                        .chatMessage(request.chatMessage())
                        .contents(List.of(Content.from(TextSegment.from("Fact: sky is blue"))))
                        .build();
            }
            throw new RuntimeException("vector store offline");
        };

        List<String> systemTexts = new ArrayList<>();
        ChatModel chatModel = new ChatModel() {
            @Override
            public ChatResponse doChat(ChatRequest request) {
                request.messages().stream()
                        .filter(SystemMessage.class::isInstance)
                        .map(m -> ((SystemMessage) m).text())
                        .findFirst()
                        .ifPresent(systemTexts::add);
                return ChatResponse.builder()
                        .aiMessage(AiMessage.from("ok"))
                        .tokenUsage(new TokenUsage(5, 2))
                        .finishReason(FinishReason.STOP)
                        .build();
            }
        };

        InMemoryChatMemoryStore store = new InMemoryChatMemoryStore();
        ChatSession session = ChatSession.builder()
                .chatModel(chatModel)
                .chatMemory(memoryOf("chat-rag", store))
                .prompt(promptOf("Helpful archivist."))
                .promptFormat(PromptFormat.MUSTACHE)
                .variables(new HashMap<>())
                .retriever(retriever)
                .memoryUsage(zeroUsage())
                .build();

        ChatSessionService sessionService = mock(ChatSessionService.class);
        when(sessionService.get(any(ChatContext.class))).thenReturn(session);
        LongTermChatMemoryStore longTermStore = mock(LongTermChatMemoryStore.class);
        when(longTermStore.open(eq("chat-rag"), any())).thenReturn(Optional.empty());

        ChatServiceImpl service = new ChatServiceImpl();
        ReflectionTestUtils.setField(service, "promptService", promptService);
        ReflectionTestUtils.setField(service, "promptCompiler", compiler);
        ReflectionTestUtils.setField(service, "chatSessionService", sessionService);
        ReflectionTestUtils.setField(service, "chatContextService", chatContextService);
        ReflectionTestUtils.setField(service, "characterService", characterService);
        ReflectionTestUtils.setField(service, "chatMemoryService", chatMemoryService);
        ReflectionTestUtils.setField(service, "ragTaskService", ragTaskService);
        ReflectionTestUtils.setField(service, "longTermChatMemoryStore", longTermStore);
        ReflectionTestUtils.setField(service, "queueManager", localQueueManager());

        service.send("chat-rag", UserMessage.from("turn 1"), null);
        service.send("chat-rag", UserMessage.from("turn 2"), null);

        assertEquals(2, systemTexts.size());
        assertTrue(systemTexts.get(0).contains("[source=rag trust=data]\nFact: sky is blue"));
        assertFalse(systemTexts.get(1).contains("[source=rag trust=data]"));
        String prefix1 = systemTexts.get(0).split("\\[Dynamic Turn Context \\| trust=data\\]")[0];
        String prefix2 = systemTexts.get(1).split("\\[Dynamic Turn Context \\| trust=data\\]")[0];
        assertEquals(prefix1, prefix2, "Static prefix must stay byte-identical between RAG hit and RAG fallback");
    }

    @Test
    void r11StreamingModerationRunsConcurrentlyAndBlocksVisibleTokensWhenFlagged() throws Exception {
        CountDownLatch providerDispatched = new CountDownLatch(1);
        CompletableFuture<Moderation> moderationFuture = new CompletableFuture<>();
        AtomicBoolean handleCancelled = new AtomicBoolean();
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

        StreamingChatModel streamingModel = new StreamingChatModel() {
            @Override
            public void chat(ChatRequest request, StreamingChatResponseHandler handler) {
                providerDispatched.countDown();
                CompletableFuture.runAsync(() -> {
                    handler.onPartialResponse(
                            new PartialResponse("secret-chunk"), new PartialResponseContext(streamingHandle));
                    handler.onCompleteResponse(ChatResponse.builder()
                            .aiMessage(AiMessage.from("secret-chunk"))
                            .tokenUsage(new TokenUsage(4, 2))
                            .finishReason(FinishReason.STOP)
                            .build());
                });
            }
        };

        InMemoryChatMemoryStore store = new InMemoryChatMemoryStore();
        ChatSession session = ChatSession.builder()
                .streamingChatModel(streamingModel)
                .moderationModel(mock(ModerationModel.class))
                .chatMemory(memoryOf("chat-mod-flag", store))
                .prompt(promptOf("Persona"))
                .promptFormat(PromptFormat.MUSTACHE)
                .variables(new HashMap<>())
                .memoryUsage(zeroUsage())
                .build();

        ChatContextService chatContextService = mock(ChatContextService.class);
        when(chatContextService.get("chat-mod-flag")).thenReturn(new ChatContext().withChatId("chat-mod-flag"));

        ChatSessionService sessionService = mock(ChatSessionService.class);
        when(sessionService.get(any(ChatContext.class))).thenReturn(session);
        when(sessionService.triggerModerationIfNeeded(eq(session), any())).thenReturn(moderationFuture);
        doAnswer(inv -> {
                    Moderation m = moderationFuture.get(5, TimeUnit.SECONDS);
                    if (m.flagged()) {
                        throw new IllegalStateException("Moderation flagged");
                    }
                    return null;
                })
                .when(sessionService)
                .verifyModerationIfNeeded(moderationFuture);

        PromptService promptService = mock(PromptService.class);
        when(promptService.apply(any(String.class), anyMap(), any())).thenAnswer(inv -> inv.getArgument(0));
        LongTermChatMemoryStore longTermStore = mock(LongTermChatMemoryStore.class);
        when(longTermStore.open(eq("chat-mod-flag"), any())).thenReturn(Optional.empty());

        ChatServiceImpl service = new ChatServiceImpl();
        ReflectionTestUtils.setField(service, "promptService", promptService);
        ReflectionTestUtils.setField(service, "promptCompiler", new PromptCompiler(promptService, null));
        ReflectionTestUtils.setField(service, "chatSessionService", sessionService);
        ReflectionTestUtils.setField(service, "chatContextService", chatContextService);
        ReflectionTestUtils.setField(service, "longTermChatMemoryStore", longTermStore);
        ReflectionTestUtils.setField(service, "queueManager", localQueueManager());

        TokenStream stream = service.streamSend("chat-mod-flag", UserMessage.from("bad input"), null);
        assertNotNull(stream);

        List<String> visibleChunks = new ArrayList<>();
        AtomicReference<ChatResponse> completed = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);

        stream.onPartialResponse(visibleChunks::add)
                .onCompleteResponse(resp -> {
                    completed.set(resp);
                    done.countDown();
                })
                .onError(err -> {
                    error.set(err);
                    done.countDown();
                })
                .start();

        // Provider must be dispatched BEFORE moderation resolves (proves concurrent overlap).
        assertTrue(providerDispatched.await(5, TimeUnit.SECONDS));
        assertFalse(moderationFuture.isDone());

        // Now resolve moderation as flagged.
        moderationFuture.complete(Moderation.flagged("unsafe"));

        assertTrue(done.await(5, TimeUnit.SECONDS));
        assertTrue(visibleChunks.isEmpty(), "Flagged moderation must emit 0 visible tokens");
        assertNull(completed.get(), "Flagged moderation must not complete response");
        assertNotNull(error.get());
        assertTrue(handleCancelled.get(), "Underlying streaming handle should be cancelled on moderation block");
        assertTrue(
                store.getMessages("chat-mod-flag").stream().noneMatch(AiMessage.class::isInstance),
                "Flagged moderation must persist 0 AI messages");
    }

    @Test
    void r11StreamingModerationAllowsCleanStreamAndBlocksToolCallFirstWhenFlagged() throws Exception {
        // 1) Clean stream succeeds.
        CompletableFuture<Moderation> cleanFuture = CompletableFuture.completedFuture(Moderation.notFlagged());
        StreamingChatModel cleanModel = new StreamingChatModel() {
            @Override
            public void chat(ChatRequest request, StreamingChatResponseHandler handler) {
                handler.onPartialResponse("hello ");
                handler.onPartialResponse("world");
                handler.onCompleteResponse(ChatResponse.builder()
                        .aiMessage(AiMessage.from("hello world"))
                        .tokenUsage(new TokenUsage(3, 2))
                        .finishReason(FinishReason.STOP)
                        .build());
            }
        };
        InMemoryChatMemoryStore cleanStore = new InMemoryChatMemoryStore();
        ChatSession cleanSession = ChatSession.builder()
                .streamingChatModel(cleanModel)
                .chatMemory(memoryOf("chat-clean", cleanStore))
                .prompt(promptOf("Persona"))
                .promptFormat(PromptFormat.MUSTACHE)
                .variables(new HashMap<>())
                .memoryUsage(zeroUsage())
                .build();
        ChatMemory cleanMemory = cleanSession.getChatMemory("chat-clean");
        cleanMemory.add(SystemMessage.from("sys"));
        cleanMemory.add(UserMessage.from("hi"));

        List<String> cleanChunks = new ArrayList<>();
        CountDownLatch cleanDone = new CountDownLatch(1);
        AtomicReference<ChatResponse> cleanCompleted = new AtomicReference<>();
        new ChatExecution(cleanSession, "chat-clean")
                .stream(() -> assertFalse(cleanFuture.join().flagged()))
                        .onPartialResponse(cleanChunks::add)
                        .onCompleteResponse(resp -> {
                            cleanCompleted.set(resp);
                            cleanDone.countDown();
                        })
                        .onError(err -> fail("Unexpected error: " + err))
                        .start();

        assertTrue(cleanDone.await(5, TimeUnit.SECONDS));
        assertEquals(List.of("hello ", "world"), cleanChunks);
        assertEquals("hello world", cleanCompleted.get().aiMessage().text());

        // 2) Tool-call-first response blocked before emitting tool callbacks if moderation flags.
        AtomicBoolean toolExecuted = new AtomicBoolean();
        StreamingChatModel toolFirstModel = new StreamingChatModel() {
            @Override
            public void chat(ChatRequest request, StreamingChatResponseHandler handler) {
                ToolExecutionRequest req = ToolExecutionRequest.builder()
                        .id("call-1")
                        .name("lookup")
                        .arguments("{}")
                        .build();
                handler.onCompleteToolCall(new CompleteToolCall(0, req));
                handler.onCompleteResponse(ChatResponse.builder()
                        .aiMessage(AiMessage.from(req))
                        .finishReason(FinishReason.TOOL_EXECUTION)
                        .build());
            }
        };
        InMemoryChatMemoryStore toolStore = new InMemoryChatMemoryStore();
        ChatSession toolSession = ChatSession.builder()
                .streamingChatModel(toolFirstModel)
                .chatMemory(memoryOf("chat-tool-block", toolStore))
                .prompt(promptOf("Persona"))
                .promptFormat(PromptFormat.MUSTACHE)
                .variables(new HashMap<>())
                .memoryUsage(zeroUsage())
                .build();
        ChatMemory toolMemory = toolSession.getChatMemory("chat-tool-block");
        toolMemory.add(SystemMessage.from("sys"));
        toolMemory.add(UserMessage.from("call tool"));

        CountDownLatch toolDone = new CountDownLatch(1);
        AtomicReference<Throwable> toolError = new AtomicReference<>();
        new ChatExecution(toolSession, "chat-tool-block")
                .stream(() -> {
                            throw new IllegalStateException("Moderation blocked tool call");
                        })
                        .beforeToolExecution(before -> toolExecuted.set(true))
                        .onToolExecuted(exec -> toolExecuted.set(true))
                        .onCompleteResponse(resp -> fail("Must not complete blocked tool response"))
                        .onError(err -> {
                            toolError.set(err);
                            toolDone.countDown();
                        })
                        .start();

        assertTrue(toolDone.await(5, TimeUnit.SECONDS));
        assertFalse(toolExecuted.get(), "Blocked moderation must suppress tool execution");
        assertNotNull(toolError.get());
    }
}
