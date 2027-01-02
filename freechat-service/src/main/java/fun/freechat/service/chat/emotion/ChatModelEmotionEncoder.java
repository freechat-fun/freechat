package fun.freechat.service.chat.emotion;

import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.response.ChatResponse;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Fallback stimulus encoder using any OpenAI-compatible {@link ChatModel} in JSON mode.
 * Enforces strict finite range checking and allowlist filtering on {@code observed_signals}.
 */
public class ChatModelEmotionEncoder implements EmotionStimulusEncoder {

    private static final Pattern CODE_FENCE_PATTERN =
            Pattern.compile("```(?:json)?\\s*(\\{.*?\\})\\s*```", Pattern.DOTALL);

    private static final String SYSTEM_PROMPT = """
            You are an objective interpersonal emotion stimulus encoder for a close-friend dialogue companion.
            Given the recent dialogue context and the user's latest message, estimate how this message immediately impacts 6 emotional dimensions of the companion (each strictly in [-1.0, +1.0], where 0.0 means neutral/no shift):
            - dopamine_delta: delight/reward (+ positive news/fun, - hostile/dampening)
            - cortisol_delta: emotional stress/tension (+ conflict/brush-off/sarcasm, - apology/reassurance)
            - oxytocin_delta: closeness/trust (+ warmth/sharing/repair, - rejection/coldness)
            - arousal_delta: emotional activation/intensity (+ excitement/anger/urgency, - calm/low-energy)
            - attachment_gap_delta: felt distance/neglect (+ brush-off/push-away, - warm reconnection)
            - self_worth_delta: feeling respected/valued (+ gratitude/trust, - insult/afterthought)

            Consider subtext, sarcasm, tone, and context (not just surface keywords).
            Do NOT include time-decay math for long silence alone; judge the message itself in context.
            observed_signals may only use items from: ["warm_positive_cue", "apology_repair_cue", "harsh_friction_cue", "casual_brush_off", "sarcasm_or_passive_aggression"].
            Return ONLY valid JSON with exact keys:
            {
              "dopamine_delta": float,
              "cortisol_delta": float,
              "oxytocin_delta": float,
              "arousal_delta": float,
              "attachment_gap_delta": float,
              "self_worth_delta": float,
              "observed_signals": [string, ...],
              "confidence": float
            }""";

    private final ChatModel chatModel;
    private final String modelName;
    private final ObjectMapper objectMapper;
    private final NeutralConfidenceBand neutralBand;
    private final int maxHistoryMessages;
    private final int maxContextMessageChars;
    private final int maxUserInputChars;

    public ChatModelEmotionEncoder(ChatModel chatModel, String modelName, ObjectMapper objectMapper) {
        this(chatModel, modelName, objectMapper, NeutralConfidenceBand.defaults(), 4, 600, 1500);
    }

    public ChatModelEmotionEncoder(
            ChatModel chatModel,
            String modelName,
            ObjectMapper objectMapper,
            NeutralConfidenceBand neutralBand,
            int maxHistoryMessages,
            int maxContextMessageChars,
            int maxUserInputChars) {
        this.chatModel = Objects.requireNonNull(chatModel, "chatModel");
        this.modelName = StringUtils.defaultIfBlank(modelName, "chat_json");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper");
        this.neutralBand = neutralBand != null ? neutralBand : NeutralConfidenceBand.defaults();
        this.maxHistoryMessages = Math.max(0, maxHistoryMessages);
        this.maxContextMessageChars = Math.max(64, maxContextMessageChars);
        this.maxUserInputChars = Math.max(64, maxUserInputChars);
    }

    @Override
    public String modelName() {
        return modelName;
    }

    @Override
    public StimulusDelta encode(
            String latestUserText,
            EmotionGuidanceLang guidanceLang,
            double hoursSinceLastTurn,
            List<RecentTurn> recentHistory) {
        String userPrompt = DecisionModelEmotionEncoder.formatStateContext(
                latestUserText,
                guidanceLang,
                hoursSinceLastTurn,
                recentHistory,
                maxHistoryMessages,
                maxContextMessageChars,
                maxUserInputChars);

        ChatResponse response = chatModel.chat(SystemMessage.from(SYSTEM_PROMPT), UserMessage.from(userPrompt));
        String content = response != null && response.aiMessage() != null
                ? response.aiMessage().text()
                : null;
        return parseJsonOutput(content);
    }

    StimulusDelta parseJsonOutput(String rawContent) {
        if (StringUtils.isBlank(rawContent)) {
            return StimulusDelta.neutral(EncodeStatus.FALLBACK_INVALID);
        }
        String jsonText = extractJsonObject(rawContent);
        if (StringUtils.isBlank(jsonText)) {
            return StimulusDelta.neutral(EncodeStatus.FALLBACK_INVALID);
        }
        JsonNode root;
        try {
            root = objectMapper.readTree(jsonText);
        } catch (Exception e) {
            return StimulusDelta.neutral(EncodeStatus.FALLBACK_INVALID);
        }
        if (root == null || !root.isObject()) {
            return StimulusDelta.neutral(EncodeStatus.FALLBACK_INVALID);
        }

        EnumMap<HormoneKey, Double> deltas = new EnumMap<>(HormoneKey.class);
        for (HormoneKey key : HormoneKey.values()) {
            JsonNode node = root.get(key.deltaCode());
            if (node == null || !node.isNumber()) {
                return StimulusDelta.neutral(EncodeStatus.FALLBACK_INVALID);
            }
            double val = node.asDouble();
            if (!Double.isFinite(val)) {
                return StimulusDelta.neutral(EncodeStatus.FALLBACK_INVALID);
            }
            double clamped = Math.max(-1.0, Math.min(1.0, val));
            deltas.put(key, neutralBand.apply(key, clamped, null));
        }

        double confidence = 1.0;
        JsonNode confNode = root.get("confidence");
        if (confNode != null && !confNode.isNull()) {
            if (!confNode.isNumber()) {
                return StimulusDelta.neutral(EncodeStatus.FALLBACK_INVALID);
            }
            double c = confNode.asDouble();
            if (!Double.isFinite(c)) {
                return StimulusDelta.neutral(EncodeStatus.FALLBACK_INVALID);
            }
            confidence = Math.max(0.0, Math.min(1.0, c));
        }

        List<String> signals = new ArrayList<>();
        JsonNode sigNode = root.get("observed_signals");
        if (sigNode != null && sigNode.isArray()) {
            for (JsonNode item : sigNode) {
                if (item.isString()) {
                    String sig = item.asString().trim();
                    if (StimulusDelta.ALLOWED_SIGNALS.contains(sig) && !signals.contains(sig)) {
                        signals.add(sig);
                    }
                }
            }
        }

        return new StimulusDelta(
                deltas.get(HormoneKey.DOPAMINE),
                deltas.get(HormoneKey.CORTISOL),
                deltas.get(HormoneKey.OXYTOCIN),
                deltas.get(HormoneKey.AROUSAL),
                deltas.get(HormoneKey.ATTACHMENT_GAP),
                deltas.get(HormoneKey.SELF_WORTH),
                signals,
                confidence,
                EncodeStatus.OK);
    }

    private static String extractJsonObject(String rawContent) {
        String raw = rawContent.trim();
        Matcher fence = CODE_FENCE_PATTERN.matcher(raw);
        if (fence.find()) {
            return fence.group(1);
        }
        int start = raw.indexOf('{');
        int end = raw.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return raw.substring(start, end + 1);
        }
        return raw;
    }
}
