package fun.freechat.service.chat.emotion;

/**
 * Immutable per-session emotion runtime configuration built by {@code ChatSessionServiceImpl}
 * and attached to {@code ChatSession}.
 */
public record EmotionRuntime(
        String backendId,
        boolean enabled,
        boolean isPublic,
        boolean ready,
        String modelId,
        RoleProfileConfig roleProfile,
        EmotionGuidanceLang guidanceLang,
        EmotionStimulusEncoder encoder,
        int timeoutMs,
        int deadlineMs) {

    public boolean active() {
        return enabled && ready && encoder != null;
    }

    public static EmotionRuntime disabled(String backendId) {
        return new EmotionRuntime(
                backendId,
                false,
                false,
                false,
                null,
                RoleProfileCatalog.defaultProfile(),
                EmotionGuidanceLang.EN,
                null,
                8000,
                9500);
    }

    public static EmotionRuntime notReady(
            String backendId,
            boolean isPublic,
            String modelId,
            RoleProfileConfig roleProfile,
            EmotionGuidanceLang guidanceLang) {
        return new EmotionRuntime(
                backendId,
                true,
                isPublic,
                false,
                modelId,
                roleProfile != null ? roleProfile : RoleProfileCatalog.defaultProfile(),
                guidanceLang != null ? guidanceLang : EmotionGuidanceLang.EN,
                null,
                8000,
                9500);
    }
}
