package fun.freechat.service.chat.emotion;

public record SensitivityVector(
        double dopamine, double cortisol, double oxytocin, double arousal, double attachmentGap, double selfWorth) {

    public SensitivityVector {
        validate("dopamine", dopamine);
        validate("cortisol", cortisol);
        validate("oxytocin", oxytocin);
        validate("arousal", arousal);
        validate("attachmentGap", attachmentGap);
        validate("selfWorth", selfWorth);
    }

    public static SensitivityVector unit() {
        return new SensitivityVector(1.0, 1.0, 1.0, 1.0, 1.0, 1.0);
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

    private static void validate(String field, double v) {
        if (!Double.isFinite(v) || v < 0.1 || v > 2.5) {
            throw new IllegalArgumentException(field + " sensitivity must be in [0.1, 2.5], got " + v);
        }
    }
}
