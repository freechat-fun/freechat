package fun.freechat.service.chat.emotion;

public enum BoundaryGuardLevel {
    OPEN,
    MILD_TENSION,
    FIRM_BOUNDARY;

    public static BoundaryGuardLevel fromCode(String code) {
        if (code == null) {
            return OPEN;
        }
        try {
            return BoundaryGuardLevel.valueOf(code.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return OPEN;
        }
    }
}
