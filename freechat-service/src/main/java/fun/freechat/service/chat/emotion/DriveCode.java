package fun.freechat.service.chat.emotion;

public enum DriveCode {
    BASELINE_EASY,
    SEEK_CONNECTION,
    VENT_FATIGUE,
    DEFEND_BOUNDARY,
    AMPLIFY_RESONANCE,
    SOFTEN_RECONCILE,
    QUIET_COOLDOWN;

    public static DriveCode fromCode(String code) {
        if (code == null) {
            return BASELINE_EASY;
        }
        try {
            return DriveCode.valueOf(code.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return BASELINE_EASY;
        }
    }
}
