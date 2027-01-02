package fun.freechat.service.chat.emotion;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.Content;
import dev.langchain4j.data.message.TextContent;
import dev.langchain4j.data.message.UserMessage;
import fun.freechat.model.ChatEmotionState;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

/**
 * Coordinates per-turn emotion preparation (before {@code prepareInput}) and post-reply commit
 * (after persistence and {@code accepted == true}).
 */
@Component
@Slf4j
public class EmotionTurnCoordinator {

    private static final Set<String> EXCLUDED_PROACTIVE_PROMPTS =
            Set.of("<think>What should we talk about?</think>", "<think>聊点什么呢？</think>");

    private final EmotionStateEngine stateEngine;
    private final EmotionGuidanceRenderer renderer;
    private final ChatEmotionService chatEmotionService;
    private final EmotionProperties properties;
    private final ExecutorService encoderExecutor = Executors.newVirtualThreadPerTaskExecutor();
    private final Semaphore concurrencyLimiter;

    public EmotionTurnCoordinator(
            EmotionStateEngine stateEngine,
            EmotionGuidanceRenderer renderer,
            ChatEmotionService chatEmotionService,
            EmotionProperties properties) {
        this.stateEngine = stateEngine;
        this.renderer = renderer;
        this.chatEmotionService = chatEmotionService;
        this.properties = properties;
        int maxConcurrent = properties != null ? Math.max(1, properties.getMaxConcurrentEncodes()) : 32;
        this.concurrencyLimiter = new Semaphore(maxConcurrent);
    }

    public boolean isExcludedPrompt(ChatMessage incomingMessage) {
        if (!(incomingMessage instanceof UserMessage userMessage)) {
            return true;
        }
        String text = extractUserText(userMessage);
        if (StringUtils.isBlank(text)) {
            return true;
        }
        String trimmed = text.trim();
        return EXCLUDED_PROACTIVE_PROMPTS.contains(trimmed);
    }

    /**
     * Prepare emotion state transition for the current user turn. Must be called BEFORE
     * {@code prepareInput} adds the current user message to {@code ChatMemory} so the sampled
     * recent history contains only previously committed turns.
     */
    public EmotionTurnContext prepareTurn(
            String chatId,
            EmotionRuntime runtime,
            ChatMessage incomingMessage,
            List<ChatMessage> committedHistory,
            Runnable cancellationCheck) {
        if (properties != null && !properties.isEnabled()) {
            return null;
        }
        if (runtime == null || !runtime.active()) {
            return null;
        }
        if (isExcludedPrompt(incomingMessage)) {
            return null;
        }
        UserMessage userMessage = (UserMessage) incomingMessage;
        String latestText = extractUserText(userMessage);

        ChatEmotionState persisted = chatEmotionService.getState(chatId);
        RoleProfileConfig role = runtime.roleProfile();
        EmotionGuidanceLang guidanceLang = runtime.guidanceLang();

        long expectedGen = persisted != null && persisted.getGeneration() != null ? persisted.getGeneration() : 0L;
        long expectedVer = persisted != null && persisted.getVersion() != null ? persisted.getVersion() : 0L;
        int nextTurnIndex = (persisted != null && persisted.getTurnIndex() != null ? persisted.getTurnIndex() : 0) + 1;

        EmotionVector prevFast = ChatEmotionServiceImpl.postVectorFromState(persisted, role);
        RelationalLedgerVector prevRel = ChatEmotionServiceImpl.relationalFromState(persisted, role);
        Instant now = Instant.now();
        Instant lastTurnAt = ChatEmotionServiceImpl.lastTurnInstant(persisted);
        double hoursSinceLast = lastTurnAt == null
                ? 0.0
                : Math.max(0.0, Duration.between(lastTurnAt, now).toMillis() / 3_600_000.0);

        List<EmotionStimulusEncoder.RecentTurn> recentTurns = extractRecentTurns(
                committedHistory, properties != null ? properties.getMaxHistoryContextMessages() : 4);

        long startMs = System.currentTimeMillis();
        StimulusDelta stimulus =
                encodeWithDeadline(runtime, latestText, guidanceLang, hoursSinceLast, recentTurns, cancellationCheck);
        int latencyMs = (int) Math.max(0L, System.currentTimeMillis() - startMs);

        StateTransitionSnapshot snapshot =
                stateEngine.step(chatId, nextTurnIndex, role, prevFast, stimulus, hoursSinceLast, now, prevRel);

        String promptGuidance = renderer.renderPromptGuidance(snapshot, guidanceLang);
        String displayExplanation = renderer.renderDisplayExplanation(snapshot, guidanceLang);
        String stimulusInterpretation = renderer.summarizeOverallStimulus(stimulus, guidanceLang);

        return new EmotionTurnContext(
                chatId,
                runtime.backendId(),
                userMessage,
                role,
                guidanceLang,
                snapshot,
                promptGuidance,
                displayExplanation,
                stimulusInterpretation,
                expectedGen,
                expectedVer,
                runtime.modelId(),
                latencyMs);
    }

    public boolean commitTurn(EmotionTurnContext turnContext, Long chatHistoryId, String requestId) {
        if (turnContext == null || !turnContext.markCommitted()) {
            return false;
        }
        try {
            EmotionStateEngine.SelfRegulationResult selfReg = stateEngine.applySelfRegulation(
                    turnContext.roleProfile(), turnContext.snapshot(), turnContext.isSafetyIntercepted());
            return chatEmotionService.commitTurn(
                    turnContext.chatId(),
                    turnContext.backendId(),
                    turnContext,
                    selfReg.postReplyState(),
                    selfReg.catharsisRelief(),
                    chatHistoryId,
                    requestId);
        } catch (Exception e) {
            log.warn("Failed to commit emotion turn for chat {}", turnContext.chatId(), e);
            return false;
        }
    }

    private StimulusDelta encodeWithDeadline(
            EmotionRuntime runtime,
            String latestText,
            EmotionGuidanceLang guidanceLang,
            double hoursSinceLast,
            List<EmotionStimulusEncoder.RecentTurn> recentTurns,
            Runnable cancellationCheck) {
        if (cancellationCheck != null) {
            cancellationCheck.run();
        }
        int deadlineMs = Math.max(1000, runtime.deadlineMs());
        long deadlineNanos = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(deadlineMs);
        boolean acquired;
        try {
            acquired = concurrencyLimiter.tryAcquire(Math.min(500L, deadlineMs), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("Emotion encoder interrupted waiting for concurrency slot");
            return StimulusDelta.neutral(EncodeStatus.FALLBACK_TIMEOUT);
        }
        if (!acquired) {
            log.warn("Emotion encoder concurrency limit reached; failing open to neutral time-decay");
            return StimulusDelta.neutral(EncodeStatus.FALLBACK_TIMEOUT);
        }
        Future<StimulusDelta> future = null;
        try {
            if (cancellationCheck != null) {
                cancellationCheck.run();
            }
            long remainingMs = Math.max(50L, TimeUnit.NANOSECONDS.toMillis(deadlineNanos - System.nanoTime()));
            // Use ExecutorService.submit so Future.cancel(true) actually interrupts the blocking HTTP call thread.
            future = encoderExecutor.submit(() -> {
                try {
                    return runtime.encoder().encode(latestText, guidanceLang, hoursSinceLast, recentTurns);
                } finally {
                    concurrencyLimiter.release();
                }
            });
            StimulusDelta result = future.get(remainingMs, TimeUnit.MILLISECONDS);
            if (cancellationCheck != null) {
                cancellationCheck.run();
            }
            return result != null ? result : StimulusDelta.neutral(EncodeStatus.FALLBACK_INVALID);
        } catch (TimeoutException e) {
            if (future != null) {
                future.cancel(true);
            }
            log.warn(
                    "Emotion encoder timed out after {}ms for model {}; failing open to neutral time-decay",
                    deadlineMs,
                    runtime.modelId());
            if (cancellationCheck != null) {
                cancellationCheck.run();
            }
            return StimulusDelta.neutral(EncodeStatus.FALLBACK_TIMEOUT);
        } catch (InterruptedException e) {
            if (future != null) {
                future.cancel(true);
            }
            Thread.currentThread().interrupt();
            log.warn("Emotion encoder interrupted for model {}", runtime.modelId());
            return StimulusDelta.neutral(EncodeStatus.FALLBACK_TIMEOUT);
        } catch (RuntimeException e) {
            if (future == null) {
                concurrencyLimiter.release();
                throw e;
            }
            future.cancel(true);
            throw e;
        } catch (Exception e) {
            if (future != null) {
                future.cancel(true);
            } else {
                concurrencyLimiter.release();
            }
            log.warn(
                    "Emotion encoder failed for model {}: {}; failing open to neutral time-decay",
                    runtime.modelId(),
                    e.getMessage());
            if (cancellationCheck != null) {
                cancellationCheck.run();
            }
            return StimulusDelta.neutral(EncodeStatus.FALLBACK_ERROR);
        }
    }

    static String extractUserText(UserMessage userMessage) {
        if (userMessage == null) {
            return "";
        }
        if (userMessage.hasSingleText()) {
            return StringUtils.defaultString(userMessage.singleText());
        }
        List<Content> contents = userMessage.contents();
        if (contents == null || contents.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (Content content : contents) {
            if (content instanceof TextContent textContent && StringUtils.isNotBlank(textContent.text())) {
                if (!sb.isEmpty()) {
                    sb.append('\n');
                }
                sb.append(textContent.text());
            }
        }
        return sb.toString();
    }

    private static List<EmotionStimulusEncoder.RecentTurn> extractRecentTurns(
            List<ChatMessage> committedHistory, int maxMessages) {
        if (committedHistory == null || committedHistory.isEmpty() || maxMessages <= 0) {
            return List.of();
        }
        List<EmotionStimulusEncoder.RecentTurn> turns = new ArrayList<>();
        for (ChatMessage msg : committedHistory) {
            if (msg instanceof UserMessage um) {
                String text = extractUserText(um);
                if (StringUtils.isNotBlank(text)) {
                    turns.add(new EmotionStimulusEncoder.RecentTurn("user", text));
                }
            } else if (msg instanceof AiMessage am && StringUtils.isNotBlank(am.text())) {
                turns.add(new EmotionStimulusEncoder.RecentTurn("assistant", am.text()));
            }
        }
        if (turns.size() <= maxMessages) {
            return turns;
        }
        return turns.subList(turns.size() - maxMessages, turns.size());
    }
}
