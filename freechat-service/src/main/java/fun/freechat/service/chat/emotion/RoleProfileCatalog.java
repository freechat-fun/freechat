package fun.freechat.service.chat.emotion;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;

/**
 * Built-in personality presets defined by the 4 distinct relational conversion archetypes:
 * <ul>
 *   <li>{@code upbeat_extrovert}: Expressive &amp; Upbeat (0.08 / 0.05 / 0.10 / 0.08)</li>
 *   <li>{@code slow_burn}: Slow-Burn &amp; Devoted (0.02 / 0.01 / 0.04 / 0.04)</li>
 *   <li>{@code calm_restrained}: Calm &amp; Restrained (0.025 / 0.02 / 0.025 / 0.05, default)</li>
 *   <li>{@code sensitive_guarded}: Sensitive &amp; Guarded (0.04 / 0.04 / 0.12 / 0.015)</li>
 * </ul>
 */
public final class RoleProfileCatalog {

    public static final String UPBEAT_EXTROVERT_ID = "upbeat_extrovert";
    public static final String SLOW_BURN_ID = "slow_burn";
    public static final String CALM_RESTRAINED_ID = "calm_restrained";
    public static final String SENSITIVE_GUARDED_ID = "sensitive_guarded";
    public static final String DEFAULT_ID = CALM_RESTRAINED_ID;

    private static final RoleProfileConfig UPBEAT_EXTROVERT = buildUpbeatExtrovert();
    private static final RoleProfileConfig SLOW_BURN = buildSlowBurn();
    private static final RoleProfileConfig CALM_RESTRAINED = buildCalmRestrained();
    private static final RoleProfileConfig SENSITIVE_GUARDED = buildSensitiveGuarded();
    private static final Map<String, RoleProfileConfig> PROFILES;
    private static final Map<String, String> LEGACY_ALIASES = Map.of(
            "direct_sensitive", SENSITIVE_GUARDED_ID,
            "sensitive", SENSITIVE_GUARDED_ID,
            "direct", CALM_RESTRAINED_ID,
            "balanced", CALM_RESTRAINED_ID,
            "warm", UPBEAT_EXTROVERT_ID);

    static {
        Map<String, RoleProfileConfig> map = new LinkedHashMap<>();
        map.put(UPBEAT_EXTROVERT_ID, UPBEAT_EXTROVERT);
        map.put(SLOW_BURN_ID, SLOW_BURN);
        map.put(CALM_RESTRAINED_ID, CALM_RESTRAINED);
        map.put(SENSITIVE_GUARDED_ID, SENSITIVE_GUARDED);
        PROFILES = Map.copyOf(map);
    }

    private RoleProfileCatalog() {}

    public static RoleProfileConfig defaultProfile() {
        return CALM_RESTRAINED;
    }

    public static String canonicalId(String roleProfileId) {
        if (StringUtils.isBlank(roleProfileId)) {
            return DEFAULT_ID;
        }
        String norm = roleProfileId.trim().toLowerCase(Locale.ROOT);
        if (PROFILES.containsKey(norm)) {
            return norm;
        }
        return LEGACY_ALIASES.get(norm);
    }

    public static RoleProfileConfig resolve(String roleProfileId) {
        String canonical = canonicalId(roleProfileId);
        return canonical != null ? PROFILES.getOrDefault(canonical, CALM_RESTRAINED) : CALM_RESTRAINED;
    }

    public static boolean isSupported(String roleProfileId) {
        return StringUtils.isNotBlank(roleProfileId) && canonicalId(roleProfileId) != null;
    }

    public static Map<String, RoleProfileConfig> all() {
        return PROFILES;
    }

    private static RoleProfileConfig buildUpbeatExtrovert() {
        EnumMap<HormoneKey, Double> halfLife = halfLifeMap(5.0, 6.0, 20.0, 3.5, 10.0, 14.0);
        EnumMap<HormoneKey, Double> boundsLow = uniformBounds(0.05);
        EnumMap<HormoneKey, Double> boundsHigh = highBounds(0.95, 0.85, 0.95, 0.95, 0.88, 0.95);

        return new RoleProfileConfig(
                UPBEAT_EXTROVERT_ID,
                "Expressive & Upbeat",
                new EmotionVector(0.64, 0.18, 0.66, 0.62, 0.26, 0.72),
                new SensitivityVector(1.40, 1.05, 1.25, 1.30, 1.15, 1.00),
                new RelationalLedgerVector(0.22, 0.08, 0.08),
                new RelationalSensitivityConfig(0.080, 0.050, 0.100, 0.080, 0.065, 0.055, 0.25, 0.14, 0.40, 0.15, 0.85),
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

    private static RoleProfileConfig buildSlowBurn() {
        EnumMap<HormoneKey, Double> halfLife = halfLifeMap(8.0, 10.0, 24.0, 5.0, 16.0, 20.0);
        EnumMap<HormoneKey, Double> boundsLow = uniformBounds(0.05);
        EnumMap<HormoneKey, Double> boundsHigh = highBounds(0.95, 0.88, 0.95, 0.92, 0.88, 0.95);

        return new RoleProfileConfig(
                SLOW_BURN_ID,
                "Slow-Burn & Devoted",
                new EmotionVector(0.48, 0.22, 0.52, 0.40, 0.20, 0.70),
                new SensitivityVector(0.90, 0.95, 1.05, 0.85, 1.00, 1.05),
                new RelationalLedgerVector(0.10, 0.12, 0.03),
                new RelationalSensitivityConfig(0.020, 0.010, 0.040, 0.040, 0.020, 0.015, 0.24, 0.14, 0.45, 0.18, 0.85),
                new EmotionVector(0.18, 0.00, 0.24, 0.04, 0.00, 0.15),
                halfLife,
                10.0,
                0.018,
                1.25,
                0.40,
                0.10,
                boundsLow,
                boundsHigh);
    }

    private static RoleProfileConfig buildCalmRestrained() {
        EnumMap<HormoneKey, Double> halfLife = halfLifeMap(5.0, 7.0, 16.0, 3.5, 18.0, 22.0);
        EnumMap<HormoneKey, Double> boundsLow = uniformBounds(0.05);
        EnumMap<HormoneKey, Double> boundsHigh = highBounds(0.92, 0.85, 0.92, 0.90, 0.85, 0.95);

        return new RoleProfileConfig(
                CALM_RESTRAINED_ID,
                "Calm & Restrained",
                new EmotionVector(0.48, 0.18, 0.46, 0.36, 0.15, 0.76),
                new SensitivityVector(0.85, 0.90, 0.85, 0.80, 0.75, 0.90),
                new RelationalLedgerVector(0.12, 0.12, 0.03),
                new RelationalSensitivityConfig(0.025, 0.020, 0.025, 0.050, 0.025, 0.055, 0.18, 0.10, 0.45, 0.20, 0.90),
                new EmotionVector(0.16, 0.00, 0.18, 0.04, 0.00, 0.12),
                halfLife,
                12.0,
                0.014,
                1.30,
                0.40,
                0.12,
                boundsLow,
                boundsHigh);
    }

    private static RoleProfileConfig buildSensitiveGuarded() {
        EnumMap<HormoneKey, Double> halfLife = halfLifeMap(6.0, 12.0, 18.0, 5.0, 12.0, 14.0);
        EnumMap<HormoneKey, Double> boundsLow = uniformBounds(0.05);
        EnumMap<HormoneKey, Double> boundsHigh = highBounds(0.95, 0.90, 0.95, 0.95, 0.92, 0.95);

        return new RoleProfileConfig(
                SENSITIVE_GUARDED_ID,
                "Sensitive & Guarded",
                new EmotionVector(0.48, 0.26, 0.56, 0.48, 0.32, 0.60),
                new SensitivityVector(1.15, 1.35, 1.20, 1.15, 1.40, 1.30),
                new RelationalLedgerVector(0.15, 0.18, 0.05),
                new RelationalSensitivityConfig(0.040, 0.040, 0.120, 0.015, 0.050, 0.070, 0.24, 0.14, 0.35, 0.15, 0.90),
                new EmotionVector(0.22, 0.00, 0.24, 0.06, 0.00, 0.14),
                halfLife,
                5.0,
                0.028,
                1.20,
                0.48,
                0.08,
                boundsLow,
                boundsHigh);
    }

    private static EnumMap<HormoneKey, Double> halfLifeMap(
            double dopamine, double cortisol, double oxytocin, double arousal, double attachmentGap, double selfWorth) {
        EnumMap<HormoneKey, Double> halfLife = new EnumMap<>(HormoneKey.class);
        halfLife.put(HormoneKey.DOPAMINE, dopamine);
        halfLife.put(HormoneKey.CORTISOL, cortisol);
        halfLife.put(HormoneKey.OXYTOCIN, oxytocin);
        halfLife.put(HormoneKey.AROUSAL, arousal);
        halfLife.put(HormoneKey.ATTACHMENT_GAP, attachmentGap);
        halfLife.put(HormoneKey.SELF_WORTH, selfWorth);
        return halfLife;
    }

    private static EnumMap<HormoneKey, Double> highBounds(
            double dopamine, double cortisol, double oxytocin, double arousal, double attachmentGap, double selfWorth) {
        EnumMap<HormoneKey, Double> boundsHigh = new EnumMap<>(HormoneKey.class);
        boundsHigh.put(HormoneKey.DOPAMINE, dopamine);
        boundsHigh.put(HormoneKey.CORTISOL, cortisol);
        boundsHigh.put(HormoneKey.OXYTOCIN, oxytocin);
        boundsHigh.put(HormoneKey.AROUSAL, arousal);
        boundsHigh.put(HormoneKey.ATTACHMENT_GAP, attachmentGap);
        boundsHigh.put(HormoneKey.SELF_WORTH, selfWorth);
        return boundsHigh;
    }

    private static EnumMap<HormoneKey, Double> uniformBounds(double value) {
        EnumMap<HormoneKey, Double> map = new EnumMap<>(HormoneKey.class);
        for (HormoneKey key : HormoneKey.values()) {
            map.put(key, value);
        }
        return map;
    }
}
