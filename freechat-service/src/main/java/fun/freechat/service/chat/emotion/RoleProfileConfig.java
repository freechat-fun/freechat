package fun.freechat.service.chat.emotion;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

public record RoleProfileConfig(
        String roleId,
        String displayName,
        EmotionVector baseline,
        SensitivityVector sensitivity,
        RelationalLedgerVector initialRelational,
        RelationalSensitivityConfig relationalSensitivity,
        EmotionVector positiveBiasWeights,
        Map<HormoneKey, Double> decayHalfLifeHours,
        double silenceGraceHours,
        double silenceAttachmentRate,
        double dampingK,
        double maxSingleTurnDelta,
        double catharsisMaxRelief,
        Map<HormoneKey, Double> boundsLow,
        Map<HormoneKey, Double> boundsHigh) {

    public RoleProfileConfig {
        Objects.requireNonNull(roleId, "roleId");
        Objects.requireNonNull(baseline, "baseline");
        Objects.requireNonNull(sensitivity, "sensitivity");
        Objects.requireNonNull(initialRelational, "initialRelational");
        Objects.requireNonNull(relationalSensitivity, "relationalSensitivity");
        Objects.requireNonNull(positiveBiasWeights, "positiveBiasWeights");
        decayHalfLifeHours = Collections.unmodifiableMap(new EnumMap<>(decayHalfLifeHours));
        boundsLow = Collections.unmodifiableMap(new EnumMap<>(boundsLow));
        boundsHigh = Collections.unmodifiableMap(new EnumMap<>(boundsHigh));
        for (HormoneKey key : HormoneKey.values()) {
            Double hl = decayHalfLifeHours.get(key);
            if (hl == null || !Double.isFinite(hl) || hl <= 0.0) {
                throw new IllegalArgumentException("Invalid decayHalfLifeHours for " + key);
            }
            Double lo = boundsLow.get(key);
            Double hi = boundsHigh.get(key);
            if (lo == null
                    || hi == null
                    || !Double.isFinite(lo)
                    || !Double.isFinite(hi)
                    || lo < 0.0
                    || hi > 1.0
                    || lo >= hi) {
                throw new IllegalArgumentException("Invalid bounds for " + key);
            }
            double base = baseline.get(key);
            if (base < lo || base > hi) {
                throw new IllegalArgumentException(
                        "baseline[" + key + "]=" + base + " outside [" + lo + ", " + hi + "]");
            }
        }
    }

    public double boundLow(HormoneKey key) {
        return boundsLow.get(key);
    }

    public double boundHigh(HormoneKey key) {
        return boundsHigh.get(key);
    }

    public double decayHalfLife(HormoneKey key) {
        return decayHalfLifeHours.get(key);
    }
}
