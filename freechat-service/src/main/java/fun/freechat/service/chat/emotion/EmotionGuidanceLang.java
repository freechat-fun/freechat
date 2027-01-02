package fun.freechat.service.chat.emotion;

import java.util.Locale;

public enum EmotionGuidanceLang {
    EN("en"),
    ZH("zh"),
    JA("ja"),
    TA("ta");

    private final String code;

    EmotionGuidanceLang(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    /**
     * Resolve guidance language strictly from {@code CharacterInfo.lang}, never overridden by a
     * single user message. Unsupported or blank values fall back to {@link #EN}.
     */
    public static EmotionGuidanceLang resolveFromCharacterLang(String characterLang) {
        if (characterLang == null || characterLang.isBlank()) {
            return EN;
        }
        String normalized = characterLang.trim().toLowerCase(Locale.ROOT).replace('_', '-');
        if (normalized.equals("zh") || normalized.startsWith("zh-")) {
            return ZH;
        }
        if (normalized.equals("ja") || normalized.startsWith("ja-") || normalized.equals("jp")) {
            return JA;
        }
        if (normalized.equals("ta") || normalized.startsWith("ta-")) {
            return TA;
        }
        if (normalized.equals("en") || normalized.startsWith("en-")) {
            return EN;
        }
        return EN;
    }
}
