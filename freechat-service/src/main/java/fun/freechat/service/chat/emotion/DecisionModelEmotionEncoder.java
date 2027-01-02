package fun.freechat.service.chat.emotion;

import dev.langchain4j.exception.InvalidDecisionResponseException;
import dev.langchain4j.model.decision.DecisionModel;
import dev.langchain4j.model.decision.request.DecisionRequest;
import dev.langchain4j.model.decision.request.Question;
import dev.langchain4j.model.decision.request.ScaleQuestion;
import dev.langchain4j.model.decision.request.YesNoQuestion;
import dev.langchain4j.model.decision.response.DecisionAnswer;
import dev.langchain4j.model.decision.response.DecisionResponse;
import dev.langchain4j.model.decision.response.ScaleAnswer;
import dev.langchain4j.model.decision.response.YesNoAnswer;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Native {@link DecisionModel} stimulus encoder supporting DashScope System-One, OpenAI
 * {@code /v1/decisions}, and Google AI {@code /v1beta/decisions} through LangChain4j's unified
 * {@link DecisionModel} abstraction.
 */
public class DecisionModelEmotionEncoder implements EmotionStimulusEncoder {

    private static final double[] SCORE_LEVEL_VALUES = {-0.80, -0.40, 0.0, 0.40, 0.80};

    private static final Map<String, Question> QUESTIONS = buildQuestions();

    private final DecisionModel decisionModel;
    private final NeutralConfidenceBand neutralBand;
    private final int maxHistoryMessages;
    private final int maxContextMessageChars;
    private final int maxUserInputChars;

    public DecisionModelEmotionEncoder(DecisionModel decisionModel) {
        this(decisionModel, NeutralConfidenceBand.defaults(), 4, 600, 1500);
    }

    public DecisionModelEmotionEncoder(
            DecisionModel decisionModel,
            NeutralConfidenceBand neutralBand,
            int maxHistoryMessages,
            int maxContextMessageChars,
            int maxUserInputChars) {
        this.decisionModel = Objects.requireNonNull(decisionModel, "decisionModel");
        this.neutralBand = neutralBand != null ? neutralBand : NeutralConfidenceBand.defaults();
        this.maxHistoryMessages = Math.max(0, maxHistoryMessages);
        this.maxContextMessageChars = Math.max(64, maxContextMessageChars);
        this.maxUserInputChars = Math.max(64, maxUserInputChars);
    }

    @Override
    public String modelName() {
        return decisionModel.modelName();
    }

    @Override
    public StimulusDelta encode(
            String latestUserText,
            EmotionGuidanceLang guidanceLang,
            double hoursSinceLastTurn,
            List<RecentTurn> recentHistory) {
        String stateContext = formatStateContext(
                latestUserText,
                guidanceLang,
                hoursSinceLastTurn,
                recentHistory,
                maxHistoryMessages,
                maxContextMessageChars,
                maxUserInputChars);

        DecisionRequest request = DecisionRequest.builder()
                .input(stateContext)
                .questions(QUESTIONS)
                .build();

        DecisionResponse response;
        try {
            response = decisionModel.decide(request);
        } catch (InvalidDecisionResponseException e) {
            return StimulusDelta.neutral(EncodeStatus.FALLBACK_INVALID);
        }
        return parseResponse(response);
    }

    private StimulusDelta parseResponse(DecisionResponse response) {
        if (response == null || response.answers() == null || response.answers().isEmpty()) {
            return StimulusDelta.neutral(EncodeStatus.FALLBACK_INVALID);
        }

        Map<String, DecisionAnswer> answers = response.answers();
        EnumMap<HormoneKey, Double> deltas = new EnumMap<>(HormoneKey.class);
        List<Double> confidences = new ArrayList<>();

        for (HormoneKey key : HormoneKey.values()) {
            DecisionAnswer raw = answers.get(key.deltaCode());
            if (!(raw instanceof ScaleAnswer scaleAnswer)) {
                return StimulusDelta.neutral(EncodeStatus.FALLBACK_INVALID);
            }
            ParsedScale parsed = parseScale(scaleAnswer);
            if (parsed == null) {
                return StimulusDelta.neutral(EncodeStatus.FALLBACK_INVALID);
            }
            double filtered = neutralBand.apply(key, parsed.rawDelta(), parsed.neutralProb());
            deltas.put(key, clamp(filtered, -1.0, 1.0));
            if (parsed.confidence() != null) {
                confidences.add(parsed.confidence());
            }
        }

        List<String> observedSignals = new ArrayList<>();
        for (String sigKey : List.of(
                "warm_positive_cue",
                "apology_repair_cue",
                "harsh_friction_cue",
                "casual_brush_off",
                "sarcasm_or_passive_aggression")) {
            DecisionAnswer raw = answers.get(sigKey);
            if (raw instanceof YesNoAnswer yesNoAnswer) {
                double prob = yesNoAnswer.probability();
                if (Double.isFinite(prob) && prob >= neutralBand.noulSignalThreshold()) {
                    observedSignals.add(sigKey);
                }
            }
        }

        double confidence = 1.0;
        if (!confidences.isEmpty()) {
            double sum = 0.0;
            for (double c : confidences) {
                sum += c;
            }
            confidence = clamp(sum / confidences.size(), 0.0, 1.0);
        }

        return new StimulusDelta(
                deltas.get(HormoneKey.DOPAMINE),
                deltas.get(HormoneKey.CORTISOL),
                deltas.get(HormoneKey.OXYTOCIN),
                deltas.get(HormoneKey.AROUSAL),
                deltas.get(HormoneKey.ATTACHMENT_GAP),
                deltas.get(HormoneKey.SELF_WORTH),
                observedSignals,
                confidence,
                EncodeStatus.OK);
    }

    private record ParsedScale(double rawDelta, Double confidence, Double neutralProb) {}

    private ParsedScale parseScale(ScaleAnswer answer) {
        Double confidence = answer.confidence();
        if (confidence != null) {
            if (!Double.isFinite(confidence)) {
                return null;
            }
            confidence = clamp(confidence, 0.0, 1.0);
        }

        List<Double> probs = answer.probabilities();
        if (probs != null && probs.size() == SCORE_LEVEL_VALUES.length) {
            double total = 0.0;
            for (Double p : probs) {
                if (p == null || !Double.isFinite(p) || p < 0.0) {
                    return null;
                }
                total += p;
            }
            if (total > 0.0) {
                double expected = 0.0;
                for (int i = 0; i < SCORE_LEVEL_VALUES.length; i++) {
                    expected += (probs.get(i) / total) * SCORE_LEVEL_VALUES[i];
                }
                double neutralProb = probs.get(2) / total;
                return new ParsedScale(clamp(expected, -1.0, 1.0), confidence, neutralProb);
            }
        }

        double mean = answer.mean();
        if (!Double.isFinite(mean)) {
            return null;
        }
        // LangChain4j ScaleAnswer.mean() uses 0..4 for 5 levels (matching System-One score).
        // If a provider returns 1..5, detect safely? OpenAI/Gemini/DashScope 5-level scales
        // in LangChain4j are 0-indexed [0..4] (center 2.0).
        double delta = clamp((mean - 2.0) * 0.4, -1.0, 1.0);
        return new ParsedScale(delta, confidence, null);
    }

    static String formatStateContext(
            String latestUserText,
            EmotionGuidanceLang guidanceLang,
            double hoursSinceLastTurn,
            List<RecentTurn> recentHistory,
            int maxHistoryMessages,
            int maxContextMessageChars,
            int maxUserInputChars) {
        StringBuilder sb = new StringBuilder();
        if (recentHistory != null && !recentHistory.isEmpty() && maxHistoryMessages > 0) {
            int start = Math.max(0, recentHistory.size() - maxHistoryMessages);
            sb.append("Recent dialogue context:\n");
            for (int i = start; i < recentHistory.size(); i++) {
                RecentTurn turn = recentHistory.get(i);
                String role = turn.role() != null ? turn.role() : "user";
                String content = truncate(turn.content(), maxContextMessageChars);
                sb.append("- ").append(role).append(": ").append(content).append('\n');
            }
        }
        String langCode = guidanceLang != null ? guidanceLang.code() : "en";
        sb.append(String.format(
                Locale.ROOT,
                "Elapsed hours since previous turn: %.1fh (lang=%s)\n",
                Math.max(0.0, hoursSinceLastTurn),
                langCode));
        sb.append("Latest user message to evaluate:\n");
        sb.append(truncate(latestUserText, maxUserInputChars));
        return sb.toString();
    }

    private static String truncate(String text, int maxChars) {
        if (text == null) {
            return "";
        }
        String trimmed = text.trim();
        if (trimmed.length() <= maxChars) {
            return trimmed;
        }
        return trimmed.substring(0, maxChars);
    }

    private static double clamp(double val, double lo, double hi) {
        return Math.max(lo, Math.min(hi, val));
    }

    private static Map<String, Question> buildQuestions() {
        Map<String, Question> map = new LinkedHashMap<>();

        map.put(
                "dopamine_delta",
                ScaleQuestion.from(
                        "How does the user's latest message shift the companion's reward/delight (dopamine)?",
                        List.of(
                                "Strong drop: deeply discouraging, hostile, or kills enthusiasm",
                                "Mild drop: slightly disappointing, flat, or dampening",
                                "Neutral: ordinary statement with no reward shift",
                                "Mild boost: pleasant, engaging, or mildly uplifting",
                                "Strong boost: exciting good news, celebration, or joyful sharing")));

        map.put(
                "cortisol_delta",
                ScaleQuestion.from(
                        "How does the user's latest message shift the companion's stress/friction (cortisol)?",
                        List.of(
                                "Strong relief: sincere apology, deep reassurance, or soothing conflict resolution",
                                "Mild relief: calming, appreciative, or easing prior tension",
                                "Neutral: no stress added or removed",
                                "Mild stress: dismissive brush-off, subtle sarcasm, or awkward tension",
                                "Strong stress: harsh criticism, anger, blame, or sharp interpersonal conflict")));

        map.put(
                "oxytocin_delta",
                ScaleQuestion.from(
                        "How does the user's latest message shift warmth, trust, and closeness (oxytocin)?",
                        List.of(
                                "Strong drop: rejection, hostility, or breaking trust",
                                "Mild drop: aloof, dismissive, or emotionally distant",
                                "Neutral: no noticeable shift in closeness",
                                "Mild boost: friendly check-in, gratitude, or gentle repair",
                                "Strong boost: deep affection, heartfelt vulnerability, or warm appreciation")));

        map.put(
                "arousal_delta",
                ScaleQuestion.from(
                        "How does the user's latest message shift emotional intensity/activation (arousal)?",
                        List.of(
                                "Strong calm-down: deeply soothing, exhausted, or winding down to sleep",
                                "Mild calm-down: noticeably drained, solemn, or emotionally subdued",
                                "Neutral: ordinary conversational energy, calm factual question, or routine reply",
                                "Mild activation: lively, curious, surprised, or mildly agitated",
                                "Strong activation: high excitement, urgent distress, or heated confrontation")));

        map.put(
                "attachment_gap_delta",
                ScaleQuestion.from(
                        "How does the user's latest message shift the companion's sense of distance/neglect (attachment_gap)?",
                        List.of(
                                "Strong closure: warm reconnection, reassurance of care, or attentive presence",
                                "Mild closure: friendly engagement or acknowledging absence",
                                "Neutral: normal ongoing contact",
                                "Mild widening: casual brush-off, distracted reply, or brushing past a long silence",
                                "Strong widening: explicit push-away ('leave me alone') or cold indifference")));

        map.put(
                "self_worth_delta",
                ScaleQuestion.from(
                        "How does the user's latest message shift the companion's feeling of being respected/valued (self_worth)?",
                        List.of(
                                "Strong drop: insult, belittling, or telling the companion they are useless/annoying",
                                "Mild drop: treated as an afterthought or casually brushed aside",
                                "Neutral: respectful ordinary exchange",
                                "Mild boost: thanked, acknowledged, or taken seriously",
                                "Strong boost: explicitly praised, trusted first with big news, or deeply appreciated")));

        map.put(
                "warm_positive_cue",
                YesNoQuestion.from(
                        "Does the message express genuine warmth, gratitude, excitement, or positive connection?"));
        map.put(
                "apology_repair_cue",
                YesNoQuestion.from("Does the message apologize, take accountability, or attempt to repair friction?"));
        map.put(
                "harsh_friction_cue",
                YesNoQuestion.from(
                        "Does the message contain hostility, sharp frustration, insults, or pushing the companion away?"));
        map.put(
                "casual_brush_off",
                YesNoQuestion.from("Does the message feel dismissive, distracted, or like a casual brush-off?"));
        map.put(
                "sarcasm_or_passive_aggression",
                YesNoQuestion.from(
                        "Does the message contain subtle sarcasm, passive-aggression, or backhanded annoyance?"));

        return Map.copyOf(map);
    }
}
