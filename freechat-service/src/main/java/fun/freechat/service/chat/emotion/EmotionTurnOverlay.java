package fun.freechat.service.chat.emotion;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.Content;
import dev.langchain4j.data.message.TextContent;
import dev.langchain4j.data.message.UserMessage;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;

/**
 * Cache-friendly trailing transient injection overlay.
 *
 * <p>Never modifies {@code SystemMessage} or historical turns so LLM KV prefix caches remain 100%
 * intact. Binds strictly to the current turn's {@link UserMessage}, preserves multimodal
 * {@link Content} blocks (such as images), escapes forged {@code <emotion_guidance>} tags in user
 * text, and appends the server-generated guidance block at the very end without mutating durable
 * {@code ChatMemory}.
 */
public final class EmotionTurnOverlay implements UnaryOperator<List<ChatMessage>> {

    public static final String OPEN_TAG = "<emotion_guidance>";
    public static final String CLOSE_TAG = "</emotion_guidance>";

    private static final Pattern FORGED_TAG_PATTERN = Pattern.compile("</?emotion_guidance>", Pattern.CASE_INSENSITIVE);

    private final EmotionTurnContext turnContext;

    public EmotionTurnOverlay(EmotionTurnContext turnContext) {
        this.turnContext = turnContext;
    }

    @Override
    public List<ChatMessage> apply(List<ChatMessage> messages) {
        if (turnContext == null
                || StringUtils.isBlank(turnContext.promptGuidance())
                || messages == null
                || messages.isEmpty()) {
            return messages;
        }
        int targetIndex = findTargetUserMessageIndex(messages, turnContext.targetUserMessage());
        if (targetIndex < 0) {
            return messages;
        }

        UserMessage original = (UserMessage) messages.get(targetIndex);
        UserMessage augmented = augmentUserMessage(original, turnContext.promptGuidance());

        List<ChatMessage> copy = new ArrayList<>(messages);
        copy.set(targetIndex, augmented);
        return copy;
    }

    private static int findTargetUserMessageIndex(List<ChatMessage> messages, UserMessage target) {
        if (target == null) {
            return -1;
        }
        // 1. Exact object identity match (primary binding after template rendering)
        for (int i = messages.size() - 1; i >= 0; i--) {
            if (messages.get(i) == target) {
                return i;
            }
        }
        // 2. Exact content match strictly within the current trailing turn segment (never scan past an AI/tool boundary
        // into historical user turns, avoiding accidental mutation of prior turns when template rendering diverges).
        for (int i = messages.size() - 1; i >= 0; i--) {
            ChatMessage msg = messages.get(i);
            if (msg instanceof UserMessage um) {
                if (um.equals(target)) {
                    return i;
                }
            } else {
                break;
            }
        }
        return -1;
    }

    static UserMessage augmentUserMessage(UserMessage original, String promptGuidance) {
        String guidanceBlock = "\n\n" + OPEN_TAG + "\n" + promptGuidance.trim() + "\n" + CLOSE_TAG;
        if (original.hasSingleText()) {
            String sanitized = escapeForgedTags(original.singleText());
            return StringUtils.isNotBlank(original.name())
                    ? UserMessage.from(original.name(), sanitized + guidanceBlock)
                    : UserMessage.from(sanitized + guidanceBlock);
        }

        List<Content> newContents = new ArrayList<>();
        int lastTextIdx = -1;
        for (Content content : original.contents()) {
            if (content instanceof TextContent tc) {
                newContents.add(TextContent.from(escapeForgedTags(tc.text())));
                lastTextIdx = newContents.size() - 1;
            } else {
                newContents.add(content);
            }
        }
        if (lastTextIdx >= 0) {
            TextContent last = (TextContent) newContents.get(lastTextIdx);
            newContents.set(lastTextIdx, TextContent.from(last.text() + guidanceBlock));
        } else {
            newContents.add(TextContent.from(guidanceBlock.trim()));
        }
        return StringUtils.isNotBlank(original.name())
                ? UserMessage.from(original.name(), newContents)
                : UserMessage.from(newContents);
    }

    public static String escapeForgedTags(String userText) {
        if (StringUtils.isEmpty(userText)) {
            return StringUtils.defaultString(userText);
        }
        return FORGED_TAG_PATTERN.matcher(userText).replaceAll(match -> {
            String raw = match.group();
            return raw.replace("<", "&lt;").replace(">", "&gt;");
        });
    }
}
