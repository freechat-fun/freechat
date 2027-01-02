package fun.freechat.service.chat;

import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.model.ModelProvider;
import dev.langchain4j.model.chat.Capability;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.request.ChatRequestParameters;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.Result;
import dev.langchain4j.service.TokenStream;
import dev.langchain4j.service.tool.HallucinatedToolNameStrategy;
import dev.langchain4j.service.tool.ToolArgumentsErrorHandler;
import dev.langchain4j.service.tool.ToolExecutionErrorHandler;
import dev.langchain4j.service.tool.ToolExecutor;
import fun.freechat.langchain4j.memory.chat.SystemAlwaysOnTopMessageWindowChatMemory;
import fun.freechat.service.chat.emotion.EmotionSafetyGate;
import fun.freechat.service.chat.emotion.EmotionStreamingChatModel;
import fun.freechat.service.chat.emotion.EmotionTurnContext;
import fun.freechat.service.chat.emotion.EmotionTurnOverlay;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;
import org.apache.commons.lang3.tuple.Pair;

public final class ChatExecution {
    private final ChatSession session;
    private final ChatRun run;
    private final Object memoryId;
    private final ChatMemory memory;
    private final Map<ToolSpecification, ToolExecutor> tools;
    private final fun.freechat.service.skills.SkillInvocation skills;
    private final ChatSession.InvocationTools invocation;
    private final EmotionTurnContext emotionTurnContext;
    private final EmotionSafetyGate emotionSafetyGate;
    private final boolean bufferStreamForSafetyGate;
    private final AtomicBoolean toolRoundFailed = new AtomicBoolean();
    private ChatResponse pending;
    private Long messageId;

    public ChatExecution(ChatSession session, Object memoryId) {
        this(session, memoryId, null, null, null, false);
    }

    public ChatExecution(ChatSession session, Object memoryId, ChatRun run) {
        this(session, memoryId, run, null, null, false);
    }

    public ChatExecution(
            ChatSession session,
            Object memoryId,
            ChatRun run,
            EmotionTurnContext emotionTurnContext,
            EmotionSafetyGate emotionSafetyGate,
            boolean bufferStreamForSafetyGate) {
        this.run = run;
        this.session = session;
        this.memoryId = memoryId;
        this.memory = session.getChatMemory(memoryId);
        this.emotionTurnContext = emotionTurnContext;
        this.emotionSafetyGate = emotionSafetyGate;
        this.bufferStreamForSafetyGate = bufferStreamForSafetyGate;
        this.invocation = session.bindInvocation();
        var connectors = invocation.connectors();
        this.tools = new LinkedHashMap<>(invocation.tools());
        this.tools.replaceAll((specification, executor) -> (request, id) -> {
            if (run != null) run.toolStarted(request);
            boolean error = true;
            try {
                String result = connectors == null
                        ? executor.execute(request, id)
                        : connectors.guard(() -> {
                            connectors.check();
                            String value = executor.execute(request, id);
                            connectors.check();
                            return value;
                        });
                error = false;
                return result;
            } catch (Error failure) {
                toolRoundFailed.set(true);
                throw failure;
            } finally {
                if (run != null) run.toolCompleted(request, error);
            }
        });
        this.skills = invocation.skills();
    }

    private <T> T guard(Supplier<T> action) {
        return invocation.connectors() == null
                ? action.get()
                : invocation.connectors().guard(action);
    }

    public Pair<ChatResponse, Long> send(LongTermChatMemoryStore.Binding binding, Runnable verifyModeration) {
        try (invocation) {
            ChatModel delegate = session.getChatModel();
            ChatModel model = new ChatModel() {
                private boolean first = true;

                @Override
                public ChatResponse chat(ChatRequest request) {
                    if (binding != null) {
                        binding.lifetime().check();
                    }
                    if (invocation.connectors() != null) invocation.connectors().check();
                    ChatRequest prepared = skills == null ? request : skills.request(request);
                    if (memory instanceof fun.freechat.service.chat.memory.MemoryInvocation memoryInvocation) {
                        // Unify sync and streaming request assembly so chained overlays (including emotion guidance)
                        // and preflight checks apply identically under long-term memory!
                        prepared = memoryInvocation.modelRequest(prepared);
                    } else if (emotionTurnContext != null) {
                        EmotionTurnOverlay overlay = new EmotionTurnOverlay(emotionTurnContext);
                        prepared = prepared.toBuilder()
                                .messages(overlay.apply(prepared.messages()))
                                .build();
                    }
                    if (run != null) run.waitingModel();
                    ChatResponse rawResponse = delegate.chat(prepared);
                    ChatResponse response = sanitizeSyncResponse(rawResponse);
                    return guard(() -> {
                        if (binding != null
                                && !binding.memory().response(UUID.randomUUID().toString(), response)) {
                            throw new IllegalStateException("Chat memory invocation is no longer valid");
                        }
                        if (first) {
                            verifyModeration.run();
                            first = false;
                        }
                        pending = response;
                        return response;
                    });
                }

                @Override
                public ChatRequestParameters defaultRequestParameters() {
                    return delegate.defaultRequestParameters();
                }

                @Override
                public Set<Capability> supportedCapabilities() {
                    return delegate.supportedCapabilities();
                }

                @Override
                public ModelProvider provider() {
                    return delegate.provider();
                }
            };
            Result<AiMessage> result = builder(Synchronous.class)
                    .chatModel(model)
                    // The synchronous 1.20 loop counts the final non-tool response against this limit too.
                    .maxToolCallingRoundTrips(session.getMaxToolRounds() + 1)
                    .build()
                    .send(memoryId);
            if (binding != null) {
                messageId = binding.memory().finalMessageId();
                binding.lifetime().finish();
            }
            return Pair.of(
                    ChatResponse.builder()
                            .aiMessage(result.content())
                            .metadata(result.finalResponse().metadata().toBuilder()
                                    .tokenUsage(result.tokenUsage())
                                    .build())
                            .build(),
                    messageId);
        }
    }

    private ChatResponse sanitizeSyncResponse(ChatResponse response) {
        if (response == null
                || emotionTurnContext == null
                || emotionSafetyGate == null
                || response.aiMessage() == null) {
            return response;
        }
        AiMessage ai = response.aiMessage();
        if (ai.hasToolExecutionRequests()) {
            String cleanText = ai.text() != null ? EmotionSafetyGate.stripInlineLeakageTags(ai.text()) : null;
            String cleanThinking =
                    ai.thinking() != null ? EmotionSafetyGate.stripInlineLeakageTags(ai.thinking()) : null;
            if (!java.util.Objects.equals(cleanText, ai.text())
                    || !java.util.Objects.equals(cleanThinking, ai.thinking())) {
                AiMessage clean = AiMessage.builder()
                        .text(cleanText)
                        .thinking(cleanThinking)
                        .toolExecutionRequests(ai.toolExecutionRequests())
                        .attributes(ai.attributes())
                        .build();
                return response.toBuilder().aiMessage(clean).build();
            }
            return response;
        }
        String cleanThinking = ai.thinking() != null ? EmotionSafetyGate.stripInlineLeakageTags(ai.thinking()) : null;
        boolean thinkingLeaked = ai.thinking() != null && !java.util.Objects.equals(cleanThinking, ai.thinking());
        EmotionSafetyGate.SafetyVerdict verdict =
                emotionSafetyGate.inspectAndSanitize(ai.text(), emotionTurnContext.guidanceLang(), thinkingLeaked);
        if (!verdict.intercepted()) {
            if (thinkingLeaked) {
                AiMessage clean = AiMessage.builder()
                        .text(verdict.finalReply())
                        .thinking(cleanThinking)
                        .attributes(ai.attributes())
                        .build();
                return response.toBuilder().aiMessage(clean).build();
            }
            return response;
        }
        emotionTurnContext.markSafetyIntercepted(verdict.reason());
        AiMessage clean = AiMessage.builder()
                .text(verdict.finalReply())
                .thinking(null)
                .attributes(ai.attributes())
                .build();
        return response.toBuilder().aiMessage(clean).build();
    }

    public TokenStream stream() {
        return stream(() -> {});
    }

    public TokenStream stream(Runnable verifyModeration) {
        try {
            var model = session.getStreamingChatModel();
            if (emotionTurnContext != null && emotionSafetyGate != null) {
                java.util.function.Consumer<String> onReplaced = run != null ? run::messageReplaced : null;
                Runnable cancelCheck = run != null ? run::checkActive : null;
                boolean applyOverlayDirectly = !(memory instanceof fun.freechat.service.chat.memory.MemoryInvocation);
                model = model instanceof fun.freechat.service.chat.memory.MemoryStreamingModel memoryModel
                        ? memoryModel.observeModel(delegate -> new EmotionStreamingChatModel(
                                delegate,
                                emotionTurnContext,
                                emotionSafetyGate,
                                bufferStreamForSafetyGate,
                                onReplaced,
                                false,
                                cancelCheck))
                        : new EmotionStreamingChatModel(
                                model,
                                emotionTurnContext,
                                emotionSafetyGate,
                                bufferStreamForSafetyGate,
                                onReplaced,
                                applyOverlayDirectly,
                                cancelCheck);
            }
            if (run != null) {
                model = model instanceof fun.freechat.service.chat.memory.MemoryStreamingModel memoryModel
                        ? memoryModel.observeModel(delegate -> new RunStreamingModel(delegate, run))
                        : new RunStreamingModel(model, run);
            }
            if (verifyModeration != null) {
                model = new ModeratingStreamingChatModel(model, verifyModeration);
            }
            if (skills != null && !(memory instanceof fun.freechat.service.chat.memory.MemoryInvocation)) {
                model = new fun.freechat.service.skills.SkillStreamingModel(model, skills);
            }
            TokenStream stream =
                    builder(Streaming.class).streamingChatModel(model).build().send(memoryId);
            return invocation.connectors() == null
                    ? stream
                    : new fun.freechat.service.connectors.ConnectorTokenStream(stream, invocation.connectors());
        } catch (RuntimeException | Error failure) {
            invocation.close();
            throw failure;
        }
    }

    /**
     * Verifies concurrent moderation once before forwarding the first visible streaming token or final response,
     * allowing moderation to overlap with provider prefill while guaranteeing zero visible/persisted output if flagged.
     */
    private static final class ModeratingStreamingChatModel implements dev.langchain4j.model.chat.StreamingChatModel {
        private final dev.langchain4j.model.chat.StreamingChatModel delegate;
        private final Runnable verifyModeration;
        private final AtomicBoolean verified = new AtomicBoolean();
        private final AtomicBoolean blocked = new AtomicBoolean();

        private ModeratingStreamingChatModel(
                dev.langchain4j.model.chat.StreamingChatModel delegate, Runnable verifyModeration) {
            this.delegate = delegate;
            this.verifyModeration = verifyModeration;
        }

        @Override
        public void chat(
                ChatRequest request, dev.langchain4j.model.chat.response.StreamingChatResponseHandler handler) {
            delegate.chat(request, wrap(handler));
        }

        @Override
        public void chat(
                ChatRequest request,
                dev.langchain4j.model.chat.ChatRequestOptions options,
                dev.langchain4j.model.chat.response.StreamingChatResponseHandler handler) {
            delegate.chat(request, options, wrap(handler));
        }

        private dev.langchain4j.model.chat.response.StreamingChatResponseHandler wrap(
                dev.langchain4j.model.chat.response.StreamingChatResponseHandler handler) {
            return new dev.langchain4j.model.chat.response.StreamingChatResponseHandler() {
                private synchronized boolean ensureAllowed(dev.langchain4j.model.chat.response.StreamingHandle handle) {
                    if (blocked.get()) {
                        if (handle != null) {
                            handle.cancel();
                        }
                        return false;
                    }
                    if (verified.compareAndSet(false, true)) {
                        try {
                            verifyModeration.run();
                        } catch (Throwable failure) {
                            blocked.set(true);
                            if (handle != null) {
                                handle.cancel();
                            }
                            handler.onError(failure);
                            return false;
                        }
                    }
                    return !blocked.get();
                }

                @Override
                public void onPartialResponse(String partialResponse) {
                    if (ensureAllowed(null)) {
                        handler.onPartialResponse(partialResponse);
                    }
                }

                @Override
                public void onPartialResponse(
                        dev.langchain4j.model.chat.response.PartialResponse partialResponse,
                        dev.langchain4j.model.chat.response.PartialResponseContext context) {
                    if (ensureAllowed(context == null ? null : context.streamingHandle())) {
                        handler.onPartialResponse(partialResponse, context);
                    }
                }

                @Override
                public void onPartialThinking(dev.langchain4j.model.chat.response.PartialThinking partialThinking) {
                    if (ensureAllowed(null)) {
                        handler.onPartialThinking(partialThinking);
                    }
                }

                @Override
                public void onPartialThinking(
                        dev.langchain4j.model.chat.response.PartialThinking partialThinking,
                        dev.langchain4j.model.chat.response.PartialThinkingContext context) {
                    if (ensureAllowed(context == null ? null : context.streamingHandle())) {
                        handler.onPartialThinking(partialThinking, context);
                    }
                }

                @Override
                public void onPartialToolCall(dev.langchain4j.model.chat.response.PartialToolCall partialToolCall) {
                    if (ensureAllowed(null)) {
                        handler.onPartialToolCall(partialToolCall);
                    }
                }

                @Override
                public void onPartialToolCall(
                        dev.langchain4j.model.chat.response.PartialToolCall partialToolCall,
                        dev.langchain4j.model.chat.response.PartialToolCallContext context) {
                    if (ensureAllowed(context == null ? null : context.streamingHandle())) {
                        handler.onPartialToolCall(partialToolCall, context);
                    }
                }

                @Override
                public void onCompleteToolCall(dev.langchain4j.model.chat.response.CompleteToolCall completeToolCall) {
                    if (ensureAllowed(null)) {
                        handler.onCompleteToolCall(completeToolCall);
                    }
                }

                @Override
                public void onUnmappedRawEvent(Object event) {
                    if (ensureAllowed(null)) {
                        handler.onUnmappedRawEvent(event);
                    }
                }

                @Override
                public void onCompleteResponse(ChatResponse completeResponse) {
                    if (ensureAllowed(null)) {
                        handler.onCompleteResponse(completeResponse);
                    }
                }

                @Override
                public void onError(Throwable error) {
                    if (!blocked.get()) {
                        handler.onError(error);
                    }
                }
            };
        }

        @Override
        public ChatRequestParameters defaultRequestParameters() {
            return delegate.defaultRequestParameters();
        }

        @Override
        public Set<Capability> supportedCapabilities() {
            return delegate.supportedCapabilities();
        }

        @Override
        public java.util.List<dev.langchain4j.model.chat.listener.ChatModelListener> listeners() {
            return delegate.listeners();
        }

        @Override
        public ModelProvider provider() {
            return delegate.provider();
        }
    }

    private <T> AiServices<T> builder(Class<T> type) {
        ChatMemory executionMemory = new ChatMemory() {
            private int toolRounds;

            @Override
            public Object id() {
                return memoryId;
            }

            @Override
            public void add(ChatMessage message) {
                // LangChain4j 1.25+ appends synthetic/partial tool results when aborting a failed round;
                // FreeChat aborts failed tool rounds without persisting any tool results.
                if (toolRoundFailed.get() && message instanceof ToolExecutionResultMessage) {
                    return;
                }
                guard(() -> {
                    // Input is already persisted; AiServices' required invocation message is execution-only.
                    if (message instanceof UserMessage) {
                        return null;
                    }
                    if (message instanceof AiMessage ai
                            && ai.hasToolExecutionRequests()
                            && ++toolRounds > session.getMaxToolRounds()) {
                        throw new IllegalStateException("Chat tool round limit exceeded");
                    }
                    if (message instanceof AiMessage ai && pending != null) {
                        if (memory instanceof SystemAlwaysOnTopMessageWindowChatMemory window) {
                            messageId = window.addAiMessage(ai, pending.tokenUsage());
                        } else {
                            memory.add(ai);
                        }
                        session.addMemoryUsage(1L, pending.tokenUsage());
                        pending = null;
                    } else {
                        memory.add(message);
                    }
                    return null;
                });
            }

            @Override
            public List<ChatMessage> messages() {
                return guard(memory::messages);
            }

            @Override
            public void clear() {
                throw new UnsupportedOperationException("Execution cannot clear chat history");
            }
        };
        ToolArgumentsErrorHandler argumentsErrorHandler = session.getToolArgumentsErrorHandler();
        ToolExecutionErrorHandler executionErrorHandler = session.getToolExecutionErrorHandler();
        return AiServices.builder(type)
                .chatMemoryProvider(ignored -> executionMemory)
                .userMessageProvider(ignored -> "Continue the prepared conversation")
                .chatRequestTransformer(request -> {
                    if (invocation.connectors() != null) invocation.connectors().check();
                    return request.toBuilder()
                            .messages(executionMemory.messages())
                            .build();
                })
                .tools(tools)
                .maxToolCallingRoundTrips(session.getMaxToolRounds())
                .hallucinatedToolNameStrategy(request -> {
                    try {
                        return HallucinatedToolNameStrategy.THROW_EXCEPTION.apply(request);
                    } catch (RuntimeException | Error failure) {
                        toolRoundFailed.set(true);
                        throw failure;
                    }
                })
                .toolArgumentsErrorHandler((error, context) -> {
                    try {
                        return argumentsErrorHandler.handle(error, context);
                    } catch (RuntimeException | Error failure) {
                        toolRoundFailed.set(true);
                        throw failure;
                    }
                })
                .toolExecutionErrorHandler((error, context) -> {
                    try {
                        return executionErrorHandler.handle(error, context);
                    } catch (RuntimeException | Error failure) {
                        toolRoundFailed.set(true);
                        throw failure;
                    }
                });
    }

    interface Synchronous {
        Result<AiMessage> send(@MemoryId Object memoryId);
    }

    interface Streaming {
        TokenStream send(@MemoryId Object memoryId);
    }
}
