package fun.freechat.service.chat.emotion;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public record StimulusDelta(
        double dopamineDelta,
        double cortisolDelta,
        double oxytocinDelta,
        double arousalDelta,
        double attachmentGapDelta,
        double selfWorthDelta,
        List<String> observedSignals,
        double confidence,
        EncodeStatus encodeStatus) {

    public static final Set<String> ALLOWED_SIGNALS = Set.of(
            "warm_positive_cue",
            "apology_repair_cue",
            "harsh_friction_cue",
            "casual_brush_off",
            "sarcasm_or_passive_aggression");

    public StimulusDelta {
        validateDelta("dopamineDelta", dopamineDelta);
        validateDelta("cortisolDelta", cortisolDelta);
        validateDelta("oxytocinDelta", oxytocinDelta);
        validateDelta("arousalDelta", arousalDelta);
        validateDelta("attachmentGapDelta", attachmentGapDelta);
        validateDelta("selfWorthDelta", selfWorthDelta);
        if (!Double.isFinite(confidence) || confidence < 0.0 || confidence > 1.0) {
            throw new IllegalArgumentException("confidence must be finite in [0.0, 1.0], got " + confidence);
        }
        observedSignals = observedSignals == null ? List.of() : List.copyOf(observedSignals);
        encodeStatus = encodeStatus == null ? EncodeStatus.OK : encodeStatus;
    }

    public static StimulusDelta neutral(EncodeStatus status) {
        return new StimulusDelta(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, List.of(), 1.0, status);
    }

    public double deltaFor(HormoneKey key) {
        return switch (key) {
            case DOPAMINE -> dopamineDelta;
            case CORTISOL -> cortisolDelta;
            case OXYTOCIN -> oxytocinDelta;
            case AROUSAL -> arousalDelta;
            case ATTACHMENT_GAP -> attachmentGapDelta;
            case SELF_WORTH -> selfWorthDelta;
        };
    }

    public Map<String, Object> asJsonMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("dopamine_delta", dopamineDelta);
        map.put("cortisol_delta", cortisolDelta);
        map.put("oxytocin_delta", oxytocinDelta);
        map.put("arousal_delta", arousalDelta);
        map.put("attachment_gap_delta", attachmentGapDelta);
        map.put("self_worth_delta", selfWorthDelta);
        map.put("observed_signals", observedSignals);
        map.put("confidence", confidence);
        map.put("encode_status", encodeStatus.name());
        return Collections.unmodifiableMap(map);
    }

    private static void validateDelta(String field, double v) {
        if (!Double.isFinite(v) || v < -1.0 || v > 1.0) {
            throw new IllegalArgumentException(field + " must be finite in [-1.0, 1.0], got " + v);
        }
    }
}
