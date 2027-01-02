package fun.freechat.service.chat.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.decision.DecisionModel;
import dev.langchain4j.model.decision.request.DecisionRequest;
import dev.langchain4j.model.decision.response.DecisionAnswer;
import dev.langchain4j.model.decision.response.DecisionResponse;
import dev.langchain4j.model.decision.response.ScaleAnswer;
import dev.langchain4j.model.decision.response.YesNoAnswer;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

class EmotionEncodersAndBandTest {

    @Test
    void neutralConfidenceBandFiltersNoiseAndPreservesGenuineSignal() {
        NeutralConfidenceBand band = NeutralConfidenceBand.defaults();
        // Below deadzones -> zeroed
        assertEquals(0.0, band.apply(HormoneKey.DOPAMINE, 0.13, 0.20), 1e-9);
        assertEquals(0.0, band.apply(HormoneKey.AROUSAL, 0.23, 0.20), 1e-9);
        // Above valence deadzone but high neutral prob and below neutral_prob_cap -> zeroed
        assertEquals(0.0, band.apply(HormoneKey.DOPAMINE, 0.18, 0.65), 1e-9);
        // Genuine signal passes
        assertEquals(0.32, band.apply(HormoneKey.DOPAMINE, 0.32, 0.10), 1e-9);
        assertEquals(-0.30, band.apply(HormoneKey.AROUSAL, -0.30, 0.15), 1e-9);
    }

    @Test
    void decisionModelEncoderDistinguishesNeutralOkFromInvalidFallback() {
        DecisionModel neutralModel = new DecisionModel() {
            @Override
            public DecisionResponse doDecide(DecisionRequest request) {
                Map<String, DecisionAnswer> answers = new LinkedHashMap<>();
                for (HormoneKey k : HormoneKey.values()) {
                    answers.put(
                            k.deltaCode(),
                            ScaleAnswer.builder()
                                    .mean(2.0)
                                    .probabilities(List.of(0.0, 0.05, 0.90, 0.05, 0.0))
                                    .confidence(0.95)
                                    .build());
                }
                for (String sig : StimulusDelta.ALLOWED_SIGNALS) {
                    answers.put(sig, YesNoAnswer.from(0.05));
                }
                return DecisionResponse.builder().answers(answers).build();
            }

            @Override
            public String modelName() {
                return "decision-model";
            }
        };

        DecisionModelEmotionEncoder encoder = new DecisionModelEmotionEncoder(neutralModel);
        StimulusDelta okNeutral = encoder.encode("ok", EmotionGuidanceLang.EN, 1.0, List.of());
        assertEquals(EncodeStatus.OK, okNeutral.encodeStatus());
        assertEquals(0.0, okNeutral.dopamineDelta(), 1e-9);
        assertEquals(0.95, okNeutral.confidence(), 1e-6);

        // Missing required answer -> FALLBACK_INVALID
        DecisionModel brokenModel = new DecisionModel() {
            @Override
            public DecisionResponse doDecide(DecisionRequest request) {
                return DecisionResponse.builder()
                        .answers(Map.of(
                                "dopamine_delta",
                                ScaleAnswer.builder().mean(2.0).build()))
                        .build();
            }
        };
        StimulusDelta invalid =
                new DecisionModelEmotionEncoder(brokenModel).encode("hello", EmotionGuidanceLang.EN, 1.0, List.of());
        assertEquals(EncodeStatus.FALLBACK_INVALID, invalid.encodeStatus());
    }

    @Test
    void chatModelEncoderEnforcesSignalAllowlistAndRejectsMalformedJson() {
        ObjectMapper mapper = new ObjectMapper();
        ChatModel validChatModel = new ChatModel() {
            @Override
            public ChatResponse doChat(ChatRequest request) {
                String json = """
                        ```json
                        {
                          "dopamine_delta": 0.45,
                          "cortisol_delta": -0.20,
                          "oxytocin_delta": 0.35,
                          "arousal_delta": 0.10,
                          "attachment_gap_delta": -0.25,
                          "self_worth_delta": 0.30,
                          "observed_signals": ["warm_positive_cue", "injected_evil_signal"],
                          "confidence": 0.85
                        }
                        ```""";
                return ChatResponse.builder().aiMessage(AiMessage.from(json)).build();
            }
        };

        ChatModelEmotionEncoder encoder = new ChatModelEmotionEncoder(validChatModel, "gpt-5", mapper);
        StimulusDelta delta = encoder.encode("Thanks so much!", EmotionGuidanceLang.EN, 0.5, List.of());
        assertEquals(EncodeStatus.OK, delta.encodeStatus());
        assertEquals(0.45, delta.dopamineDelta(), 1e-6);
        // arousal_delta 0.10 < 0.24 deadzone -> zeroed
        assertEquals(0.0, delta.arousalDelta(), 1e-9);
        assertEquals(List.of("warm_positive_cue"), delta.observedSignals());
        assertTrue(!delta.observedSignals().contains("injected_evil_signal"));

        ChatModel malformedModel = new ChatModel() {
            @Override
            public ChatResponse doChat(ChatRequest request) {
                return ChatResponse.builder()
                        .aiMessage(AiMessage.from("not json"))
                        .build();
            }
        };
        StimulusDelta bad = new ChatModelEmotionEncoder(malformedModel, "gpt-5", mapper)
                .encode("hi", EmotionGuidanceLang.EN, 0.5, List.of());
        assertEquals(EncodeStatus.FALLBACK_INVALID, bad.encodeStatus());
    }
}
