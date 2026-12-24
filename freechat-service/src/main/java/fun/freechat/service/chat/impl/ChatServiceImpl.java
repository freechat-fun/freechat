package fun.freechat.service.chat.impl;

import static dev.langchain4j.data.message.ChatMessageType.SYSTEM;
import static dev.langchain4j.data.message.ChatMessageType.USER;
import static fun.freechat.service.chat.ChatService.asMemoryId;
import static fun.freechat.service.enums.ChatVar.*;
import static fun.freechat.service.util.PromptUtils.toSingleText;
import static fun.freechat.util.ByteUtils.isTrue;

import dev.langchain4j.data.message.*;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.moderation.Moderation;
import dev.langchain4j.rag.AugmentationRequest;
import dev.langchain4j.rag.AugmentationResult;
import dev.langchain4j.rag.RetrievalAugmentor;
import dev.langchain4j.rag.content.Content;
import dev.langchain4j.rag.query.Metadata;
import dev.langchain4j.service.TokenStream;
import dev.langchain4j.store.memory.chat.InMemoryChatMemoryStore;
import fun.freechat.model.CharacterBackend;
import fun.freechat.model.CharacterInfo;
import fun.freechat.model.ChatContext;
import fun.freechat.model.User;
import fun.freechat.service.character.CharacterService;
import fun.freechat.service.chat.*;
import fun.freechat.service.chat.harness.DiagnosticAwareException;
import fun.freechat.service.chat.harness.DiagnosticRecord;
import fun.freechat.service.chat.harness.DiagnosticSink;
import fun.freechat.service.chat.memory.MemoryInvocation;
import fun.freechat.service.chat.memory.MemoryTokenStream;
import fun.freechat.service.chat.prompt.CompiledPrompt;
import fun.freechat.service.chat.prompt.PromptCacheMode;
import fun.freechat.service.chat.prompt.PromptChannel;
import fun.freechat.service.chat.prompt.PromptCompilationRequest;
import fun.freechat.service.chat.prompt.PromptCompiler;
import fun.freechat.service.organization.OrgService;
import fun.freechat.service.prompt.ChatPromptContent;
import fun.freechat.service.prompt.PromptService;
import fun.freechat.service.rag.RagTaskService;
import fun.freechat.util.TraceUtils;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.commons.lang3.tuple.Triple;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@SuppressWarnings("unused")
public class ChatServiceImpl implements ChatService {
    @Autowired
    private ChatContextService chatContextService;

    @Autowired
    private ChatSessionService chatSessionService;

    @Autowired
    private ChatTaskQueueManager queueManager;

    @Autowired
    private ChatMemoryService chatMemoryService;

    @Autowired
    private LongTermChatMemoryStore longTermChatMemoryStore;

    @Autowired
    private PromptService promptService;

    @Autowired
    private CharacterService characterService;

    @Autowired
    private OrgService orgService;

    @Autowired
    private RagTaskService ragTaskService;

    @Autowired(required = false)
    private PromptCompiler promptCompiler;

    @Autowired(required = false)
    private SystemPromptSnapshotStore systemPromptSnapshotStore;

    @Autowired(required = false)
    private DiagnosticSink diagnosticSink;

    @Override
    public String start(
            User user,
            String userNickname,
            String userProfile,
            String characterNickname,
            String about,
            String backendId,
            String apiKeyName,
            String apiKeyValue,
            String ext) {
        String chatId = chatContextService.getChatIdByBackend(user.getUserId(), backendId);
        if (StringUtils.isNotBlank(chatId)) {
            return chatId;
        }

        CharacterBackend backend = characterService.getBackend(backendId);
        if (backend == null) {
            return null;
        }

        if (StringUtils.isBlank(about)) {
            about = Optional.ofNullable(backend.getCharacterUid())
                    .map(characterService::getLatestIdByUid)
                    .map(characterService::summary)
                    .map(CharacterInfo::getDefaultScene)
                    .orElse(null);
        }

        ChatContext context = new ChatContext()
                .withApiKeyName(apiKeyName)
                .withApiKeyValue(apiKeyValue)
                .withUserId(user.getUserId())
                .withUserNickname(userNickname)
                .withUserProfile(userProfile)
                .withCharacterNickname(characterNickname)
                .withAbout(about)
                .withBackendId(backendId)
                .withQuota(backend.getInitQuota())
                .withQuotaType(backend.getQuotaType())
                .withLiveQuota(
                        isTrue(backend.getEnableLive())
                                ? (backend.getLiveInitQuota() == null ? 0L : backend.getLiveInitQuota())
                                : 0L)
                .withLiveQuotaType(
                        isTrue(backend.getEnableLive())
                                ? (StringUtils.isBlank(backend.getLiveQuotaType())
                                        ? "seconds"
                                        : backend.getLiveQuotaType())
                                : null)
                .withExt(ext);

        ChatContext persistentContext = chatContextService.create(context);

        if (persistentContext == null) {
            return null;
        }

        ChatSession session = chatSessionService.get(persistentContext);
        if (session == null) {
            chatContextService.delete(persistentContext.getChatId());
            return null;
        }

        return persistentContext.getChatId();
    }

    @Override
    public boolean delete(String chatId) {
        chatSessionService.reset(chatId);
        return chatContextService.delete(chatId);
    }

    @Override
    public List<Triple<ChatContext, CharacterInfo, ChatMessageRecord>> list(User user) {
        String userId = user.getUserId();
        return chatContextService.list(userId).stream()
                .map(chatContext -> Optional.ofNullable(chatContext.getBackendId())
                        .filter(StringUtils::isNotBlank)
                        .map(characterService::getBackendCharacterUid)
                        .filter(StringUtils::isNotBlank)
                        .map(characterService::getLatestIdByUid)
                        .map(characterService::summary)
                        .map(summary -> {
                            String chatId = chatContext.getChatId();
                            ChatMessageRecord latestMessage = chatMemoryService.getLatestChatMessage(chatId);
                            return Triple.of(chatContext, summary, latestMessage);
                        })
                        .orElse(null))
                .filter(Objects::nonNull)
                .toList();
    }

    @Override
    public String getDefaultChatId(User user, String characterUid) {
        CharacterBackend defaultBackend = characterService.getDefaultBackend(characterUid);
        return defaultBackend != null
                ? chatContextService.getChatIdByBackend(user.getUserId(), defaultBackend.getBackendId())
                : null;
    }

    @Override
    // @Trace(ignoreArgs = true, extInfo = "'chat:' + #p0 + ',role:' + #p1.type().name() + ',message:' + #p1.text() +
    // ',context:' + #p2")
    public Pair<ChatResponse, Long> send(String chatId, ChatMessage message, String context) {
        if (message == null) {
            return null;
        }

        ChatTask<Pair<ChatResponse, Long>> task = queueManager
                .getOrCreateQueue(chatId)
                .submit(new ChatTask.Sync<>(() -> {
                    ChatSession base = currentSession(chatId);
                    if (base == null) {
                        return null;
                    }
                    try (LongTermChatMemoryStore.Binding binding =
                            longTermChatMemoryStore.open(chatId, base).orElse(null)) {
                        ChatSession session = binding == null ? base : binding.session();
                        Object memoryId = asMemoryId(chatId);
                        var messages = handleMessages(message, context, memoryId, session);
                        Future<Moderation> moderation = session.getModerationModel() == null
                                ? null
                                : chatSessionService.triggerModerationIfNeeded(session, messages);
                        return new ChatExecution(session, memoryId)
                                .send(binding, () -> chatSessionService.verifyModerationIfNeeded(moderation));
                    } catch (fun.freechat.service.chat.memory.MemoryBounds.CapacityException exhausted) {
                        throw exhausted;
                    } catch (DiagnosticAwareException diagnosed) {
                        throw diagnosed;
                    } catch (Error failure) {
                        log.error("Chat invocation failed for chat {}", chatId, failure);
                        throw new Error("Chat invocation failed");
                    } catch (RuntimeException failure) {
                        log.error("Chat invocation failed for chat {}", chatId, failure);
                        if (diagnosticSink != null) {
                            DiagnosticRecord rec =
                                    diagnosticSink.record("CHAT_INVOCATION_FAILED", chatId, null, null, null, failure);
                            throw new DiagnosticAwareException(
                                    "CHAT_INVOCATION_FAILED", rec.diagnosticId(), "Chat invocation failed");
                        }
                        throw new IllegalStateException("Chat invocation failed");
                    }
                }));

        return awaitQuietly(task.future());
    }

    @Override
    // @Trace(ignoreArgs = true, extInfo = "'chat:' + #p0 + ',role:' + #p1.type().name() + ',message:' + #p1.text() +
    // ',context:' + #p2")
    public TokenStream streamSend(String chatId, ChatMessage message, String context) {
        ChatStreamHandle handle = streamSendManaged(chatId, message, context);
        return awaitQuietly(handle.ready(), handle::cancel);
    }

    @Override
    public ChatStreamHandle streamSendManaged(String chatId, ChatMessage message, String context) {
        if (message == null) {
            return ChatStreamHandle.empty();
        }

        ChatTaskQueue queue = queueManager.getOrCreateQueue(chatId);
        ChatTask.Stream task = new ChatTask.Stream(() -> buildStream(chatId, message, context, null));
        queue.submit(task);
        return task;
    }

    @Override
    public ChatRunHandle startRun(
            String chatId, ChatMessage message, String context, java.util.function.Consumer<ChatRunEvent> observer) {
        return ChatRun.start(
                chatId,
                observer,
                run -> buildStream(chatId, message, context, run),
                task -> queueManager.getOrCreateQueue(chatId).submit(task));
    }

    private TokenStream buildStream(String chatId, ChatMessage message, String context, ChatRun run) {
        if (run != null) run.checkActive();
        ChatSession base = currentSession(chatId);
        if (base == null) {
            return null;
        }
        LongTermChatMemoryStore.Binding binding = null;
        try {
            if (run != null) run.checkActive();
            binding = longTermChatMemoryStore.open(chatId, base).orElse(null);
            if (run != null) run.checkActive();
            ChatSession session = binding == null ? base : binding.session();
            Object memoryId = asMemoryId(chatId);
            var messages = handleMessages(message, context, memoryId, session);
            Future<Moderation> moderation = session.getModerationModel() == null
                    ? null
                    : chatSessionService.triggerModerationIfNeeded(session, messages);
            if (run != null) run.checkActive();
            if (run != null && binding == null) {
                run.onFinalResponse(response -> {
                    session.addMemoryUsage(1L, response.tokenUsage());
                    return chatMemoryService.updateChatMessageTokenUsage(
                            chatId, response.aiMessage(), response.tokenUsage());
                });
            }
            TokenStream stream = new ChatExecution(session, memoryId, run)
                    .stream(() -> chatSessionService.verifyModerationIfNeeded(moderation));
            return binding == null ? stream : new MemoryTokenStream(stream, binding.memory(), binding.lifetime());
        } catch (RuntimeException | Error failure) {
            if (!(failure instanceof fun.freechat.service.chat.memory.MemoryBounds.CapacityException)) {
                log.error("Chat stream initialization failed for chat {}", chatId, failure);
            }
            if (binding != null) {
                binding.close();
            }
            if (failure instanceof Error) {
                throw new Error("Chat stream initialization failed");
            }
            if (failure instanceof fun.freechat.service.chat.memory.MemoryBounds.CapacityException exhausted) {
                throw exhausted;
            }
            if (failure instanceof DiagnosticAwareException diagnosed) {
                throw diagnosed;
            }
            if (diagnosticSink != null) {
                DiagnosticRecord rec =
                        diagnosticSink.record("CHAT_STREAM_INIT_FAILED", chatId, null, null, null, failure);
                throw new DiagnosticAwareException(
                        "CHAT_STREAM_INIT_FAILED", rec.diagnosticId(), "Chat stream initialization failed");
            }
            throw new IllegalStateException("Chat stream initialization failed");
        }
    }

    @Override
    public void clearMemory(String chatId) {
        chatSessionService.reset(chatId);
        var lock = queueManager.coordinationLock(chatId);
        lock.lock();
        try {
            chatMemoryService.deleteMessages(chatId);
            if (systemPromptSnapshotStore != null) {
                systemPromptSnapshotStore.evictChat(chatId);
            }
            if (!longTermChatMemoryStore.enabled(chatId)) {
                currentSession(chatId);
            }
        } finally {
            lock.unlock();
        }
    }

    @Override
    public ChatResponse sendAssistant(String chatId, String assistantUid) {
        if (assistantUid == null) {
            return null;
        }

        ChatTask<ChatResponse> task = queueManager.getOrCreateQueue(chatId).submit(new ChatTask.Sync<>(() -> {
            ChatSession session = chatSessionService.get(chatId);
            if (session == null) {
                return null;
            }

            ChatSession assistantSession = createTemporarySession(session, chatId, assistantUid);
            if (assistantSession == null) {
                return null;
            }

            String assistantChatId = assistantChatId(chatId);
            Object assistantMemoryId = asMemoryId(assistantChatId);

            var messages = handleMessages(null, null, assistantChatId, assistantSession);

            Future<Moderation> moderationFuture = assistantSession.getModerationModel() != null
                    ? chatSessionService.triggerModerationIfNeeded(assistantSession, messages)
                    : null;

            return new ChatExecution(assistantSession, assistantMemoryId)
                    .send(null, () -> chatSessionService.verifyModerationIfNeeded(moderationFuture))
                    .getLeft();
        }));

        return awaitQuietly(task.future());
    }

    @Override
    public TokenStream streamSendAssistant(String chatId, String assistantUid) {
        if (assistantUid == null) {
            return null;
        }

        ChatTask.Stream task = new ChatTask.Stream(() -> buildAssistantStream(chatId, assistantUid, null));
        queueManager.getOrCreateQueue(chatId).submit(task);
        return awaitQuietly(task.ready(), task::cancel);
    }

    @Override
    public ChatRunHandle startAssistantRun(
            String chatId, String assistantUid, java.util.function.Consumer<ChatRunEvent> observer) {
        return ChatRun.start(
                chatId,
                observer,
                run -> buildAssistantStream(chatId, assistantUid, run),
                task -> queueManager.getOrCreateQueue(chatId).submit(task));
    }

    private TokenStream buildAssistantStream(String chatId, String assistantUid, ChatRun run) {
        if (run != null) run.checkActive();
        ChatSession session = chatSessionService.get(chatId);
        if (session == null) {
            return null;
        }

        ChatSession assistantSession = createTemporarySession(session, chatId, assistantUid);
        if (assistantSession == null) {
            return null;
        }

        String assistantChatId = assistantChatId(chatId);
        Object assistantMemoryId = asMemoryId(assistantChatId);
        var messages = handleMessages(null, null, assistantChatId, assistantSession);
        Future<Moderation> moderationFuture = assistantSession.getModerationModel() != null
                ? chatSessionService.triggerModerationIfNeeded(assistantSession, messages)
                : null;
        if (run != null) run.checkActive();
        return new ChatExecution(assistantSession, assistantMemoryId, run)
                .stream(() -> chatSessionService.verifyModerationIfNeeded(moderationFuture));
    }

    private ChatSession createTemporarySession(ChatSession session, String chatId, String assistantUid) {
        Long assistantId = characterService.getLatestIdByUid(assistantUid);
        CharacterInfo assistantSummary = characterService.summary(assistantId);
        CharacterBackend assistantBackend = characterService.getDefaultBackend(assistantUid);
        if (assistantBackend == null) {
            return null;
        }
        String assistantBackendId = assistantBackend.getBackendId();
        Map<String, Object> variables = session.getVariables();
        String assistantChatId = assistantChatId(chatId);
        Object assistantMemoryId = asMemoryId(assistantChatId);
        InMemoryChatMemoryStore assistantMemoryStore = new InMemoryChatMemoryStore();
        assistantMemoryStore.updateMessages(
                assistantMemoryId, reverseMessages(session.getChatMemory(chatId).messages(), (String)
                        variables.get(CHARACTER_GREETING.text())));

        ChatContext assistantChatContext = new ChatContext()
                .withChatId(assistantChatId)
                .withBackendId(assistantBackendId)
                .withAbout((String) variables.get(CHAT_CONTEXT.text()))
                .withCharacterNickname((String) variables.get(USER_NICKNAME.text()))
                .withUserNickname((String) variables.get(CHARACTER_NICKNAME.text()))
                .withUserProfile((String) variables.get(CHARACTER_DESCRIPTION.text()));
        return chatSessionService.createTemporary(assistantChatContext, assistantMemoryStore);
    }

    private static String assistantChatId(String chatId) {
        return chatId + "-assist";
    }

    private List<ChatMessage> handleMessages(
            ChatMessage message, String context, Object memoryId, ChatSession session) {
        ChatMemory chatMemory = session.getChatMemory(memoryId);
        // Copy variables so cached base ChatSession maps are never mutated across invocations.
        Map<String, Object> variables =
                session.getVariables() == null ? new HashMap<>() : new HashMap<>(session.getVariables());
        Instant asOf = Instant.now();
        String messageContext = getOrBlank(context);
        variables.put(MESSAGE_CONTEXT.text(), messageContext);
        variables.put(
                CURRENT_TIME.text(), LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));

        String relevantConcatenated =
                retrieveRelevantKnowledge(message, messageContext, memoryId, session, chatMemory, variables, asOf);
        String relevantValue = getOrBlank(relevantConcatenated);
        variables.put(RELEVANT_INFORMATION.text(), relevantValue);
        if (chatMemory instanceof MemoryInvocation && session.getVariables() != null) {
            // Invocation-scoped sessions created via ChatSession.forInvocation own a private map.
            session.getVariables().put(MESSAGE_CONTEXT.text(), messageContext);
            session.getVariables().put(CURRENT_TIME.text(), variables.get(CURRENT_TIME.text()));
            session.getVariables().put(RELEVANT_INFORMATION.text(), relevantValue);
        }

        SystemMessage systemMessage = preparePrompt(memoryId, session, variables, messageContext, relevantValue, asOf);
        chatMemory.add(systemMessage);
        prepareInput(message, session, chatMemory, variables);
        return chatMemory.messages();
    }

    private String retrieveRelevantKnowledge(
            ChatMessage message,
            String messageContext,
            Object memoryId,
            ChatSession session,
            ChatMemory chatMemory,
            Map<String, Object> variables,
            Instant asOf) {
        RetrievalAugmentor knowledgeRetriever = session.getRetriever();
        if (message == null
                || message.type() != USER
                || knowledgeRetriever == null
                || !(memoryId instanceof String chatId)) {
            return null;
        }
        String characterUid = chatContextService == null ? null : chatContextService.getCharacterUid(chatId);
        if (StringUtils.isBlank(characterUid) || ragTaskService == null || !ragTaskService.hasAnyTask(characterUid)) {
            return null;
        }
        // Only render pre-RAG system prompt when RAG is actually active for this character.
        variables.put(RELEVANT_INFORMATION.text(), "");
        chatMemory.add(preparePrompt(memoryId, session, variables, messageContext, "", asOf));

        List<ChatMessage> messages = chatMemory.messages();
        UserMessage userMessage = (UserMessage) message;
        String traceId = TraceUtils.getTraceId();
        String username = TraceUtils.getTraceAttribute("username");
        String characterName = characterService == null ? null : characterService.getNameByUid(characterUid);
        long startTime = System.currentTimeMillis();
        Throwable throwable = null;
        try {
            return Optional.of(knowledgeRetriever)
                    .map(retriever -> retriever.augment(
                            new AugmentationRequest(userMessage, Metadata.from(userMessage, memoryId, messages))))
                    .map(AugmentationResult::contents)
                    .orElse(Collections.emptyList())
                    .stream()
                    .map(Content::textSegment)
                    .map(TextSegment::text)
                    .collect(Collectors.joining("\n\n"));
        } catch (Exception ex) {
            log.warn("Failed to retrieve chat knowledge for chat {}", memoryId, ex);
            throwable = new IllegalStateException("Chat knowledge retrieval failed");
            return null;
        } finally {
            long endTime = System.currentTimeMillis();
            TraceUtils.TraceStatus status =
                    throwable == null ? TraceUtils.TraceStatus.SUCCESSFUL : TraceUtils.TraceStatus.FAILED;
            String traceInfo = new TraceUtils.TraceInfoBuilder()
                    .args(new String[] {characterName, characterUid})
                    .elapseTime(endTime - startTime)
                    .method("ChatServiceImpl::retrieveKnowledge")
                    .status(status)
                    .throwable(throwable)
                    .traceId(traceId)
                    .username(username)
                    .build();
            TraceUtils.getPerfLogger().trace(traceInfo);
        }
    }

    private SystemMessage preparePrompt(
            Object memoryId,
            ChatSession session,
            Map<String, Object> variables,
            String messageContext,
            String relevantInformation,
            Instant asOf) {
        ChatPromptContent prompt = session.getPrompt();
        if (promptCompiler == null) {
            return SystemMessage.from(promptService.apply(prompt.getSystem(), variables, session.getPromptFormat()));
        }
        String chatId = memoryId instanceof String id ? id : null;
        String characterLang = resolveCharacterLanguage(chatId, variables);
        CompiledPrompt compiled = promptCompiler.compile(PromptCompilationRequest.builder()
                .chatId(chatId)
                .characterLang(characterLang)
                .channel(PromptChannel.TEXT)
                .systemTemplate(prompt.getSystem())
                .promptFormat(session.getPromptFormat())
                .baseVariables(variables)
                .messageContext(messageContext)
                .relevantInformation(relevantInformation)
                .asOf(asOf)
                .configuredMode(PromptCacheMode.AUTO)
                .persistSnapshot(false)
                .build());
        return compiled.systemMessage();
    }

    private String resolveCharacterLanguage(String chatId, Map<String, Object> variables) {
        if (chatId != null && chatMemoryService != null) {
            String lang = chatMemoryService.getLang(chatId);
            if (StringUtils.isNotBlank(lang)) {
                return lang;
            }
        }
        Object varLang = variables.get(CHARACTER_LANG.text());
        if (varLang instanceof String text && StringUtils.isNotBlank(text)) {
            if (text.contains("繁體") || text.contains("繁体") || text.equalsIgnoreCase("zh-TW")) {
                return "zh-TW";
            }
            if (text.contains("中文") || text.toLowerCase(Locale.ROOT).startsWith("zh")) {
                return "zh-CN";
            }
        }
        return "en";
    }

    private void prepareInput(
            ChatMessage message, ChatSession session, ChatMemory chatMemory, Map<String, Object> variables) {
        ChatPromptContent prompt = session.getPrompt();
        ChatMessage messageToSend = message;
        if (message != null && message.type() == USER && prompt.getMessageToSend() != null) {
            variables.put(INPUT.text().toLowerCase(), toSingleText(message));
            messageToSend = promptService.apply(
                    UserMessage.from(prompt.getMessageToSend().contents()), variables, session.getPromptFormat());
        }
        if (messageToSend != null) {
            if (chatMemory instanceof MemoryInvocation invocation) {
                invocation.addInput(message, messageToSend);
            } else {
                chatMemory.add(messageToSend);
            }
        }
    }

    private ChatSession currentSession(String chatId) {
        try {
            ChatContext current = chatContextService.get(chatId);
            return current == null ? null : chatSessionService.get(current);
        } catch (Error failure) {
            log.error("Chat session initialization failed for chat {}", chatId, failure);
            throw new Error("Chat session initialization failed");
        } catch (RuntimeException failure) {
            log.error("Chat session initialization failed for chat {}", chatId, failure);
            throw new IllegalStateException("Chat session initialization failed");
        }
    }

    private static String getOrBlank(String content) {
        return StringUtils.isBlank(content) ? "" : content;
    }

    private static <T> T awaitQuietly(java.util.concurrent.CompletableFuture<T> future) {
        return awaitQuietly(future, () -> {});
    }

    private static <T> T awaitQuietly(java.util.concurrent.CompletableFuture<T> future, Runnable onInterrupted) {
        try {
            return future.get();
        } catch (ExecutionException e) {
            if (e.getCause() instanceof ChatQueueRejectedException) {
                return null;
            }
            if (e.getCause() instanceof RuntimeException re) {
                throw re;
            }
            throw new RuntimeException(e.getCause());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            onInterrupted.run();
            return null;
        }
    }

    private static List<ChatMessage> reverseMessages(List<ChatMessage> messages, String greeting) {
        LinkedList<ChatMessage> reversedMessages = messages.stream()
                .map(message -> switch (message.type()) {
                    case SYSTEM -> message;
                    case AI ->
                        ((AiMessage) message).hasToolExecutionRequests()
                                ? null
                                : UserMessage.from(toSingleText(message));
                    case USER -> AiMessage.from(toSingleText(message));
                    case null, default -> null;
                })
                .filter(Objects::nonNull)
                .collect(LinkedList::new, LinkedList::add, LinkedList::addAll);

        int firstNonSystemMessageIndex = CollectionUtils.isNotEmpty(reversedMessages)
                        && reversedMessages.getFirst().type() == SYSTEM
                ? 1
                : 0;

        if (StringUtils.isNotBlank(greeting)) {
            reversedMessages.add(firstNonSystemMessageIndex, UserMessage.from(greeting));
        } else {
            ChatMessage firstNonSystemMessage = firstNonSystemMessageIndex < reversedMessages.size()
                    ? reversedMessages.get(firstNonSystemMessageIndex)
                    : null;
            while (firstNonSystemMessage != null && firstNonSystemMessage.type() != USER) {
                reversedMessages.remove(firstNonSystemMessageIndex);
                firstNonSystemMessage = firstNonSystemMessageIndex < reversedMessages.size()
                        ? reversedMessages.get(firstNonSystemMessageIndex)
                        : null;
            }
        }

        return reversedMessages;
    }
}
