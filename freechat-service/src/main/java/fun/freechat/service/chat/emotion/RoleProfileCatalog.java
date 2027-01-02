package fun.freechat.service.chat.emotion;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;

/**
 * Built-in personality presets ported 1:1 from {@code configs/roles/*.yaml} in
 * {@code freechat-homeostatic-emotion}.
 */
public final class RoleProfileCatalog {

    public static final String DIRECT_SENSITIVE_ID = "direct_sensitive";
    public static final String UPBEAT_EXTROVERT_ID = "upbeat_extrovert";

    private static final RoleProfileConfig DIRECT_SENSITIVE = buildDirectSensitive();
    private static final RoleProfileConfig UPBEAT_EXTROVERT = buildUpbeatExtrovert();
    private static final Map<String, RoleProfileConfig> PROFILES;

    static {
        Map<String, RoleProfileConfig> map = new LinkedHashMap<>();
        map.put(DIRECT_SENSITIVE_ID, DIRECT_SENSITIVE);
        map.put(UPBEAT_EXTROVERT_ID, UPBEAT_EXTROVERT);
        PROFILES = Map.copyOf(map);
    }

    private RoleProfileCatalog() {}

    public static RoleProfileConfig defaultProfile() {
        return DIRECT_SENSITIVE;
    }

    public static RoleProfileConfig resolve(String roleProfileId) {
        if (StringUtils.isBlank(roleProfileId)) {
            return DIRECT_SENSITIVE;
        }
        return PROFILES.getOrDefault(roleProfileId.trim().toLowerCase(), DIRECT_SENSITIVE);
    }

    public static boolean isSupported(String roleProfileId) {
        return StringUtils.isNotBlank(roleProfileId)
                && PROFILES.containsKey(roleProfileId.trim().toLowerCase());
    }

    public static Map<String, RoleProfileConfig> all() {
        return PROFILES;
    }

    private static RoleProfileConfig buildDirectSensitive() {
        EnumMap<HormoneKey, Double> halfLife = new EnumMap<>(HormoneKey.class);
        halfLife.put(HormoneKey.DOPAMINE, 6.0);
        halfLife.put(HormoneKey.CORTISOL, 10.0);
        halfLife.put(HormoneKey.OXYTOCIN, 18.0);
        halfLife.put(HormoneKey.AROUSAL, 4.0);
        halfLife.put(HormoneKey.ATTACHMENT_GAP, 12.0);
        halfLife.put(HormoneKey.SELF_WORTH, 16.0);

        EnumMap<HormoneKey, Double> boundsLow = uniformBounds(0.05);
        EnumMap<HormoneKey, Double> boundsHigh = new EnumMap<>(HormoneKey.class);
        boundsHigh.put(HormoneKey.DOPAMINE, 0.95);
        boundsHigh.put(HormoneKey.CORTISOL, 0.88);
        boundsHigh.put(HormoneKey.OXYTOCIN, 0.95);
        boundsHigh.put(HormoneKey.AROUSAL, 0.95);
        boundsHigh.put(HormoneKey.ATTACHMENT_GAP, 0.90);
        boundsHigh.put(HormoneKey.SELF_WORTH, 0.95);

        return new RoleProfileConfig(
                DIRECT_SENSITIVE_ID,
                "Direct & Sensitive",
                new EmotionVector(0.50, 0.24, 0.60, 0.46, 0.30, 0.68),
                new SensitivityVector(1.10, 1.25, 1.15, 1.00, 1.35, 1.20),
                new RelationalLedgerVector(0.15, 0.16, 0.04),
                new RelationalSensitivityConfig(0.032, 0.030, 0.090, 0.025, 0.035, 0.065, 0.22, 0.12, 0.40, 0.15, 0.85),
                new EmotionVector(0.20, 0.00, 0.25, 0.05, 0.00, 0.15),
                halfLife,
                6.0,
                0.025,
                1.25,
                0.45,
                0.10,
                boundsLow,
                boundsHigh);
    }

    private static RoleProfileConfig buildUpbeatExtrovert() {
        EnumMap<HormoneKey, Double> halfLife = new EnumMap<>(HormoneKey.class);
        halfLife.put(HormoneKey.DOPAMINE, 5.0);
        halfLife.put(HormoneKey.CORTISOL, 6.0);
        halfLife.put(HormoneKey.OXYTOCIN, 20.0);
        halfLife.put(HormoneKey.AROUSAL, 3.5);
        halfLife.put(HormoneKey.ATTACHMENT_GAP, 10.0);
        halfLife.put(HormoneKey.SELF_WORTH, 14.0);

        EnumMap<HormoneKey, Double> boundsLow = uniformBounds(0.05);
        EnumMap<HormoneKey, Double> boundsHigh = new EnumMap<>(HormoneKey.class);
        boundsHigh.put(HormoneKey.DOPAMINE, 0.95);
        boundsHigh.put(HormoneKey.CORTISOL, 0.85);
        boundsHigh.put(HormoneKey.OXYTOCIN, 0.95);
        boundsHigh.put(HormoneKey.AROUSAL, 0.95);
        boundsHigh.put(HormoneKey.ATTACHMENT_GAP, 0.88);
        boundsHigh.put(HormoneKey.SELF_WORTH, 0.95);

        return new RoleProfileConfig(
                UPBEAT_EXTROVERT_ID,
                "Upbeat & Spontaneous",
                new EmotionVector(0.64, 0.18, 0.66, 0.62, 0.26, 0.72),
                new SensitivityVector(1.40, 0.95, 1.25, 1.30, 1.15, 1.00),
                new RelationalLedgerVector(0.22, 0.08, 0.08),
                new RelationalSensitivityConfig(0.075, 0.045, 0.085, 0.075, 0.065, 0.055, 0.25, 0.14, 0.40, 0.15, 0.85),
                new EmotionVector(0.32, 0.00, 0.22, 0.10, 0.00, 0.12),
                halfLife,
                4.0,
                0.030,
                1.35,
                0.45,
                0.12,
                boundsLow,
                boundsHigh);
    }

    private static EnumMap<HormoneKey, Double> uniformBounds(double value) {
        EnumMap<HormoneKey, Double> map = new EnumMap<>(HormoneKey.class);
        for (HormoneKey key : HormoneKey.values()) {
            map.put(key, value);
        }
        return map;
    }
}
