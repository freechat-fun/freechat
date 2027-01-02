package fun.freechat.service.chat.emotion;

public enum EncodeStatus {
    OK,
    FALLBACK_TIMEOUT,
    FALLBACK_ERROR,
    FALLBACK_INVALID,
    SKIPPED;

    public boolean isDegraded() {
        return this == FALLBACK_TIMEOUT || this == FALLBACK_ERROR || this == FALLBACK_INVALID;
    }

    public static EncodeStatus fromCode(String code) {
        if (code == null) {
            return OK;
        }
        try {
            return EncodeStatus.valueOf(code.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return OK;
        }
    }
}
