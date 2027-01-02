package fun.freechat.service.chat.emotion;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

public record EmotionVector(
        double dopamine, double cortisol, double oxytocin, double arousal, double attachmentGap, double selfWorth) {

    public EmotionVector {
        validate01("dopamine", dopamine);
        validate01("cortisol", cortisol);
        validate01("oxytocin", oxytocin);
        validate01("arousal", arousal);
        validate01("attachmentGap", attachmentGap);
        validate01("selfWorth", selfWorth);
    }

    public double get(HormoneKey key) {
        return switch (key) {
            case DOPAMINE -> dopamine;
            case CORTISOL -> cortisol;
            case OXYTOCIN -> oxytocin;
            case AROUSAL -> arousal;
            case ATTACHMENT_GAP -> attachmentGap;
            case SELF_WORTH -> selfWorth;
        };
    }

    public Map<HormoneKey, Double> asEnumMap() {
        EnumMap<HormoneKey, Double> map = new EnumMap<>(HormoneKey.class);
        map.put(HormoneKey.DOPAMINE, dopamine);
        map.put(HormoneKey.CORTISOL, cortisol);
        map.put(HormoneKey.OXYTOCIN, oxytocin);
        map.put(HormoneKey.AROUSAL, arousal);
        map.put(HormoneKey.ATTACHMENT_GAP, attachmentGap);
        map.put(HormoneKey.SELF_WORTH, selfWorth);
        return map;
    }

    public Map<String, Double> asSnakeCaseMap() {
        Map<String, Double> map = new LinkedHashMap<>();
        for (HormoneKey key : HormoneKey.values()) {
            map.put(key.code(), get(key));
        }
        return map;
    }

    public static EmotionVector fromEnumMap(Map<HormoneKey, Double> values) {
        return new EmotionVector(
                values.get(HormoneKey.DOPAMINE),
                values.get(HormoneKey.CORTISOL),
                values.get(HormoneKey.OXYTOCIN),
                values.get(HormoneKey.AROUSAL),
                values.get(HormoneKey.ATTACHMENT_GAP),
                values.get(HormoneKey.SELF_WORTH));
    }

    public static EmotionVector fromSnakeCaseMap(Map<String, Double> values) {
        return new EmotionVector(
                values.get("dopamine"),
                values.get("cortisol"),
                values.get("oxytocin"),
                values.get("arousal"),
                values.get("attachment_gap"),
                values.get("self_worth"));
    }

    private static void validate01(String field, double v) {
        if (!Double.isFinite(v) || v < 0.0 || v > 1.0) {
            throw new IllegalArgumentException(field + " must be finite in [0.0, 1.0], got " + v);
        }
    }
}
