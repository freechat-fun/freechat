package fun.freechat.service.chat.emotion;

/**
 * Empirically calibrated neutral confidence band ported 1:1 from Python
 * {@code NeutralConfidenceBand}.
 */
public record NeutralConfidenceBand(
        double valenceDeadzone,
        double arousalDeadzone,
        double neutralProbThreshold,
        double neutralProbCap,
        double noulSignalThreshold) {

    public static NeutralConfidenceBand defaults() {
        return new NeutralConfidenceBand(0.14, 0.24, 0.60, 0.20, 0.65);
    }

    public double deadzoneFor(HormoneKey key) {
        return key == HormoneKey.AROUSAL ? arousalDeadzone : valenceDeadzone;
    }

    public double apply(HormoneKey key, double rawDelta, Double neutralProb) {
        if (Math.abs(rawDelta) < deadzoneFor(key)) {
            return 0.0;
        }
        if (neutralProb != null && neutralProb >= neutralProbThreshold && Math.abs(rawDelta) < neutralProbCap) {
            return 0.0;
        }
        return rawDelta;
    }
}
