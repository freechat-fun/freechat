package fun.freechat.service.chat.emotion;

import dev.langchain4j.data.message.UserMessage;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Per-turn mutable emotion context created before model invocation and committed after the turn
 * completes and is accepted.
 */
public final class EmotionTurnContext {

    private final String chatId;
    private final String backendId;
    private final AtomicReference<UserMessage> targetUserMessage;
    private final RoleProfileConfig roleProfile;
    private final EmotionGuidanceLang guidanceLang;
    private final StateTransitionSnapshot snapshot;
    private final String promptGuidance;
    private final String displayExplanation;
    private final String stimulusInterpretation;
    private final long expectedGeneration;
    private final long expectedVersion;
    private final String decisionModelId;
    private final int decisionLatencyMs;
    private final AtomicBoolean safetyIntercepted = new AtomicBoolean(false);
    private final AtomicReference<String> interceptReason = new AtomicReference<>();
    private final AtomicBoolean committed = new AtomicBoolean(false);

    public EmotionTurnContext(
            String chatId,
            String backendId,
            UserMessage targetUserMessage,
            RoleProfileConfig roleProfile,
            EmotionGuidanceLang guidanceLang,
            StateTransitionSnapshot snapshot,
            String promptGuidance,
            String displayExplanation,
            String stimulusInterpretation,
            long expectedGeneration,
            long expectedVersion,
            String decisionModelId,
            int decisionLatencyMs) {
        this.chatId = chatId;
        this.backendId = backendId;
        this.targetUserMessage = new AtomicReference<>(targetUserMessage);
        this.roleProfile = roleProfile;
        this.guidanceLang = guidanceLang;
        this.snapshot = snapshot;
        this.promptGuidance = promptGuidance;
        this.displayExplanation = displayExplanation;
        this.stimulusInterpretation = stimulusInterpretation;
        this.expectedGeneration = expectedGeneration;
        this.expectedVersion = expectedVersion;
        this.decisionModelId = decisionModelId;
        this.decisionLatencyMs = decisionLatencyMs;
    }

    public String chatId() {
        return chatId;
    }

    public String backendId() {
        return backendId;
    }

    public UserMessage targetUserMessage() {
        return targetUserMessage.get();
    }

    public void bindTargetUserMessage(UserMessage renderedUserMessage) {
        if (renderedUserMessage != null) {
            this.targetUserMessage.set(renderedUserMessage);
        }
    }

    public RoleProfileConfig roleProfile() {
        return roleProfile;
    }

    public EmotionGuidanceLang guidanceLang() {
        return guidanceLang;
    }

    public StateTransitionSnapshot snapshot() {
        return snapshot;
    }

    public String promptGuidance() {
        return promptGuidance;
    }

    public String displayExplanation() {
        return displayExplanation;
    }

    public String stimulusInterpretation() {
        return stimulusInterpretation;
    }

    public long expectedGeneration() {
        return expectedGeneration;
    }

    public long expectedVersion() {
        return expectedVersion;
    }

    public String decisionModelId() {
        return decisionModelId;
    }

    public int decisionLatencyMs() {
        return decisionLatencyMs;
    }

    public void markSafetyIntercepted(String reason) {
        safetyIntercepted.set(true);
        interceptReason.compareAndSet(null, reason);
    }

    public boolean isSafetyIntercepted() {
        return safetyIntercepted.get();
    }

    public String interceptReason() {
        return interceptReason.get();
    }

    public boolean markCommitted() {
        return committed.compareAndSet(false, true);
    }
}
