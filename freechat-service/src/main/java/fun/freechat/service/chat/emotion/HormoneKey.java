package fun.freechat.service.chat.emotion;

public enum HormoneKey {
    DOPAMINE("dopamine"),
    CORTISOL("cortisol"),
    OXYTOCIN("oxytocin"),
    AROUSAL("arousal"),
    ATTACHMENT_GAP("attachment_gap"),
    SELF_WORTH("self_worth");

    private final String code;

    HormoneKey(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    public String deltaCode() {
        return code + "_delta";
    }

    public static HormoneKey fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (HormoneKey key : values()) {
            if (key.code.equalsIgnoreCase(code) || key.name().equalsIgnoreCase(code)) {
                return key;
            }
        }
        return null;
    }
}
