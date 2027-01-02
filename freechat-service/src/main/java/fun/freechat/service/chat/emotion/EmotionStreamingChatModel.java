package fun.freechat.service.chat.emotion;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.model.ModelProvider;
import dev.langchain4j.model.chat.Capability;
import dev.langchain4j.model.chat.ChatRequestOptions;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.listener.ChatModelListener;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.request.ChatRequestParameters;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.chat.response.CompleteToolCall;
import dev.langchain4j.model.chat.response.PartialResponse;
import dev.langchain4j.model.chat.response.PartialResponseContext;
import dev.langchain4j.model.chat.response.PartialThinking;
import dev.langchain4j.model.chat.response.PartialThinkingContext;
import dev.langchain4j.model.chat.response.PartialToolCall;
import dev.langchain4j.model.chat.response.PartialToolCallContext;
import dev.langchain4j.model.chat.response.StreamingChatResponseHandler;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import org.apache.commons.lang3.StringUtils;

/**
 * Streaming safety &amp; tag-leakage guard placed inside {@code MemoryStreamingModel} so any
 * intercepted reply is replaced BEFORE persistence into {@code ChatMemory} / {@code chat_history}
 * or final {@code ChatRun} completion (P0-1 Option A).
 */
public final class EmotionStreamingChatModel implements StreamingChatModel {

    private static final int SLIDING_WINDOW_CHARS = 48;

    private final StreamingChatModel delegate;
    private final EmotionTurnContext turnContext;
    private final EmotionSafetyGate safetyGate;
    private final boolean bufferStream;
    private final Consumer<String> onMessageReplaced;
    private final boolean applyOverlayDirectly;
    private final Runnable cancellationCheck;

    public EmotionStreamingChatModel(
            StreamingChatModel delegate,
            EmotionTurnContext turnContext,
            EmotionSafetyGate safetyGate,
            boolean bufferStream,
            Consumer<String> onMessageReplaced,
            boolean applyOverlayDirectly) {
        this(delegate, turnContext, safetyGate, bufferStream, onMessageReplaced, applyOverlayDirectly, null);
    }

    public EmotionStreamingChatModel(
            StreamingChatModel delegate,
            EmotionTurnContext turnContext,
            EmotionSafetyGate safetyGate,
            boolean bufferStream,
            Consumer<String> onMessageReplaced,
            boolean applyOverlayDirectly,
            Runnable cancellationCheck) {
        this.delegate = delegate;
        this.turnContext = turnContext;
        this.safetyGate = safetyGate;
        this.bufferStream = bufferStream;
        this.onMessageReplaced = onMessageReplaced;
        this.applyOverlayDirectly = applyOverlayDirectly;
        this.cancellationCheck = cancellationCheck;
    }

    @Override
    public void chat(ChatRequest request, StreamingChatResponseHandler handler) {
        ChatRequest effective = maybeApplyOverlay(request);
        delegate.chat(effective, wrap(handler));
    }

    @Override
    public void chat(ChatRequest request, ChatRequestOptions options, StreamingChatResponseHandler handler) {
        ChatRequest effective = maybeApplyOverlay(request);
        delegate.chat(effective, options, wrap(handler));
    }

    private ChatRequest maybeApplyOverlay(ChatRequest request) {
        if (!applyOverlayDirectly || turnContext == null) {
            return request;
        }
        EmotionTurnOverlay overlay = new EmotionTurnOverlay(turnContext);
        return request.toBuilder().messages(overlay.apply(request.messages())).build();
    }

    private StreamingChatResponseHandler wrap(StreamingChatResponseHandler handler) {
        return new StreamingChatResponseHandler() {
            private final StringBuilder pendingWindow = new StringBuilder();
            private final StringBuilder rawAccumulated = new StringBuilder();
            private final StringBuilder bufferedThinking = new StringBuilder();
            private boolean streamedAnything = false;
            private boolean sawInlineTagLeak = false;

            @Override
            public void onPartialResponse(String partialResponse) {
                handlePartial(partialResponse, null);
            }

            @Override
            public void onPartialResponse(PartialResponse partialResponse, PartialResponseContext context) {
                if (partialResponse == null) {
                    return;
                }
                handlePartial(partialResponse.text(), context);
            }

            private void propagateCancelIfNeeded(dev.langchain4j.model.chat.response.StreamingHandle handle) {
                if (cancellationCheck == null) {
                    return;
                }
                try {
                    cancellationCheck.run();
                } catch (RuntimeException cancelled) {
                    if (handle != null) {
                        handle.cancel();
                    }
                    throw cancelled;
                }
            }

            private synchronized void handlePartial(String text, PartialResponseContext context) {
                propagateCancelIfNeeded(context != null ? context.streamingHandle() : null);
                if (text == null || text.isEmpty()) {
                    return;
                }
                rawAccumulated.append(text);
                if (bufferStream) {
                    return;
                }
                pendingWindow.append(text);
                String current = pendingWindow.toString();
                String stripped = EmotionSafetyGate.stripInlineLeakageTags(current);
                if (stripped.length() != current.length()) {
                    sawInlineTagLeak = true;
                    pendingWindow.setLength(0);
                    pendingWindow.append(stripped);
                }
                if (pendingWindow.length() > SLIDING_WINDOW_CHARS) {
                    int flushLen = pendingWindow.length() - SLIDING_WINDOW_CHARS;
                    String toEmit = pendingWindow.substring(0, flushLen);
                    pendingWindow.delete(0, flushLen);
                    if (!toEmit.isEmpty()) {
                        streamedAnything = true;
                        emitPartial(toEmit, context);
                    }
                }
            }

            private void emitPartial(String chunk, PartialResponseContext context) {
                if (context != null) {
                    handler.onPartialResponse(new PartialResponse(chunk), context);
                } else {
                    handler.onPartialResponse(chunk);
                }
            }

            @Override
            public void onPartialThinking(PartialThinking partialThinking) {
                handlePartialThinking(partialThinking, null);
            }

            @Override
            public void onPartialThinking(PartialThinking partialThinking, PartialThinkingContext context) {
                handlePartialThinking(partialThinking, context);
            }

            private synchronized void handlePartialThinking(
                    PartialThinking partialThinking, PartialThinkingContext context) {
                propagateCancelIfNeeded(context != null ? context.streamingHandle() : null);
                if (partialThinking == null || StringUtils.isEmpty(partialThinking.text())) {
                    return;
                }
                if (bufferStream) {
                    bufferedThinking.append(partialThinking.text());
                    return;
                }
                String cleaned = EmotionSafetyGate.stripInlineLeakageTags(partialThinking.text());
                if (cleaned.length() != partialThinking.text().length()) {
                    sawInlineTagLeak = true;
                }
                if (cleaned.isEmpty()) {
                    return;
                }
                PartialThinking sanitized = new PartialThinking(cleaned);
                if (context != null) {
                    handler.onPartialThinking(sanitized, context);
                } else {
                    handler.onPartialThinking(sanitized);
                }
            }

            @Override
            public void onPartialToolCall(PartialToolCall partialToolCall) {
                handler.onPartialToolCall(partialToolCall);
            }

            @Override
            public void onPartialToolCall(PartialToolCall partialToolCall, PartialToolCallContext context) {
                propagateCancelIfNeeded(context != null ? context.streamingHandle() : null);
                handler.onPartialToolCall(partialToolCall, context);
            }

            @Override
            public void onCompleteToolCall(CompleteToolCall completeToolCall) {
                handler.onCompleteToolCall(completeToolCall);
            }

            @Override
            public void onCompleteResponse(ChatResponse completeResponse) {
                if (completeResponse == null) {
                    handler.onCompleteResponse(null);
                    return;
                }
                AiMessage aiMessage = completeResponse.aiMessage();
                if (aiMessage == null) {
                    flushRemainingWindow(null);
                    handler.onCompleteResponse(completeResponse);
                    return;
                }

                // For intermediate tool-calling turns: preserve structured toolExecutionRequests,
                // while still sanitizing any visible text or thinking to prevent tag/state leakage.
                if (aiMessage.hasToolExecutionRequests()) {
                    String cleanText = aiMessage.text() != null
                            ? EmotionSafetyGate.stripInlineLeakageTags(aiMessage.text())
                            : null;
                    String cleanThinking = aiMessage.thinking() != null
                            ? EmotionSafetyGate.stripInlineLeakageTags(aiMessage.thinking())
                            : null;
                    if (bufferStream) {
                        if (StringUtils.isNotEmpty(cleanThinking)) {
                            handler.onPartialThinking(new PartialThinking(cleanThinking));
                        }
                        if (StringUtils.isNotEmpty(cleanText)) {
                            handler.onPartialResponse(cleanText);
                        }
                        bufferedThinking.setLength(0);
                    } else {
                        flushRemainingWindow(null);
                    }
                    if (!java.util.Objects.equals(cleanText, aiMessage.text())
                            || !java.util.Objects.equals(cleanThinking, aiMessage.thinking())) {
                        AiMessage sanitizedToolMsg = AiMessage.builder()
                                .text(cleanText)
                                .thinking(cleanThinking)
                                .toolExecutionRequests(aiMessage.toolExecutionRequests())
                                .attributes(aiMessage.attributes())
                                .build();
                        handler.onCompleteResponse(completeResponse.toBuilder()
                                .aiMessage(sanitizedToolMsg)
                                .build());
                    } else {
                        handler.onCompleteResponse(completeResponse);
                    }
                    return;
                }

                String candidateText =
                        StringUtils.isNotEmpty(aiMessage.text()) ? aiMessage.text() : rawAccumulated.toString();
                String rawThinking = StringUtils.isNotEmpty(aiMessage.thinking())
                        ? aiMessage.thinking()
                        : bufferedThinking.toString();
                String cleanThinking = StringUtils.isNotEmpty(rawThinking)
                        ? EmotionSafetyGate.stripInlineLeakageTags(rawThinking)
                        : null;
                boolean thinkingLeaked =
                        rawThinking != null && cleanThinking != null && cleanThinking.length() != rawThinking.length();
                EmotionSafetyGate.SafetyVerdict verdict = safetyGate.inspectAndSanitize(
                        candidateText, turnContext.guidanceLang(), sawInlineTagLeak || thinkingLeaked);

                if (verdict.intercepted()) {
                    turnContext.markSafetyIntercepted(verdict.reason());
                    pendingWindow.setLength(0);
                    bufferedThinking.setLength(0);
                    String replacement = verdict.finalReply();
                    if (bufferStream) {
                        handler.onPartialResponse(replacement);
                    } else if (onMessageReplaced != null && streamedAnything) {
                        onMessageReplaced.accept(replacement);
                    } else if (!streamedAnything) {
                        handler.onPartialResponse(replacement);
                    }
                    // Strip thinking completely on intercepted replies so unsafe/leaked reasoning is never persisted.
                    AiMessage cleanAi = AiMessage.builder()
                            .text(replacement)
                            .thinking(null)
                            .attributes(aiMessage.attributes())
                            .build();
                    ChatResponse sanitized =
                            completeResponse.toBuilder().aiMessage(cleanAi).build();
                    handler.onCompleteResponse(sanitized);
                    return;
                }

                if (bufferStream) {
                    if (StringUtils.isNotEmpty(cleanThinking)) {
                        handler.onPartialThinking(new PartialThinking(cleanThinking));
                    }
                    bufferedThinking.setLength(0);
                    if (StringUtils.isNotEmpty(verdict.finalReply())) {
                        handler.onPartialResponse(verdict.finalReply());
                    }
                } else {
                    flushRemainingWindow(null);
                }
                if (thinkingLeaked) {
                    AiMessage cleanAi = AiMessage.builder()
                            .text(verdict.finalReply())
                            .thinking(cleanThinking)
                            .attributes(aiMessage.attributes())
                            .build();
                    handler.onCompleteResponse(
                            completeResponse.toBuilder().aiMessage(cleanAi).build());
                } else {
                    handler.onCompleteResponse(completeResponse);
                }
            }

            private synchronized void flushRemainingWindow(PartialResponseContext context) {
                if (pendingWindow.isEmpty()) {
                    return;
                }
                String rem = EmotionSafetyGate.stripInlineLeakageTags(pendingWindow.toString());
                pendingWindow.setLength(0);
                if (!rem.isEmpty()) {
                    streamedAnything = true;
                    emitPartial(rem, context);
                }
            }

            @Override
            public void onError(Throwable error) {
                handler.onError(error);
            }
        };
    }

    @Override
    public ChatRequestParameters defaultRequestParameters() {
        return delegate.defaultRequestParameters();
    }

    @Override
    public List<ChatModelListener> listeners() {
        return delegate.listeners();
    }

    @Override
    public ModelProvider provider() {
        return delegate.provider();
    }

    @Override
    public Set<Capability> supportedCapabilities() {
        return delegate.supportedCapabilities();
    }
}
