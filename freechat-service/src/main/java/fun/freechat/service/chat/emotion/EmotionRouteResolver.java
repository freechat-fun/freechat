package fun.freechat.service.chat.emotion;

import fun.freechat.langchain4j.model.dashscope.DashScopeDecisionModel;
import fun.freechat.service.enums.ModelProvider;
import java.util.Locale;
import org.apache.commons.lang3.StringUtils;

/**
 * Resolves and validates the exact (provider, protocol, destination baseUrl, key-inheritance)
 * tuple BEFORE any API key is looked up or any outbound HTTP client is constructed.
 *
 * <p>Eliminates cross-provider credential leakage (e.g. DashScope or Google AI keys accidentally
 * falling through to OpenAI's default endpoint) and ensures main PromptTask key inheritance only
 * occurs when the main chat model and emotion model target the same provider AND same official
 * origin.
 */
public final class EmotionRouteResolver {

    public static final String DEFAULT_DASHSCOPE_COMPAT_URL = DashScopeDecisionModel.DEFAULT_BASE_URL;
    public static final String DEFAULT_OPENAI_BASE_URL = "https://api.openai.com/v1";
    public static final String DEFAULT_GOOGLE_AI_BASE_URL = "https://generativelanguage.googleapis.com/v1beta";
    public static final String DEFAULT_GOOGLE_AI_OPENAI_COMPAT_URL =
            "https://generativelanguage.googleapis.com/v1beta/openai/";

    private EmotionRouteResolver() {}

    public record RouteResolution(
            boolean supported,
            ModelProvider provider,
            boolean nativeDecision,
            String effectiveBaseUrl,
            boolean customEndpoint,
            boolean canInheritMainKey,
            String rejectReason) {

        public static RouteResolution rejected(ModelProvider provider, String reason) {
            return new RouteResolution(false, provider, false, null, false, false, reason);
        }
    }

    public static RouteResolution resolve(
            ModelProvider emotionProvider,
            String modelName,
            String protocol,
            String customBaseUrl,
            ModelProvider chatProvider,
            String chatPromptTaskBaseUrl,
            EmotionEndpointValidator validator) {
        if (emotionProvider == null || emotionProvider == ModelProvider.UNKNOWN) {
            return RouteResolution.rejected(emotionProvider, "Unsupported emotion model provider");
        }
        if (StringUtils.isBlank(modelName)) {
            return RouteResolution.rejected(emotionProvider, "Emotion model name is blank");
        }

        String normalizedProtocol;
        try {
            normalizedProtocol = EmotionParams.normalizeProtocolStrict(protocol);
        } catch (IllegalArgumentException e) {
            return RouteResolution.rejected(emotionProvider, e.getMessage());
        }

        boolean hasCustomBaseUrl = StringUtils.isNotBlank(customBaseUrl);
        if (hasCustomBaseUrl && validator != null) {
            try {
                validator.validateCustomBaseUrl(customBaseUrl);
            } catch (IllegalArgumentException e) {
                return RouteResolution.rejected(emotionProvider, e.getMessage());
            }
        }

        boolean nativeDecision = resolveNativeDecision(emotionProvider, modelName.trim(), normalizedProtocol);
        if (EmotionParams.PROTOCOL_NATIVE_DECISION.equals(normalizedProtocol) && !nativeDecision) {
            return RouteResolution.rejected(
                    emotionProvider, "Native decision protocol is not supported for provider " + emotionProvider);
        }

        String effectiveBaseUrl;
        if (hasCustomBaseUrl) {
            String trimmed = customBaseUrl.trim();
            effectiveBaseUrl = trimmed.contains("://") ? trimmed : "https://" + trimmed;
        } else {
            effectiveBaseUrl = defaultBaseUrlFor(emotionProvider, nativeDecision);
            if (StringUtils.isBlank(effectiveBaseUrl)) {
                return RouteResolution.rejected(
                        emotionProvider,
                        "No default compatible endpoint for provider "
                                + emotionProvider
                                + " (nativeDecision="
                                + nativeDecision
                                + ")");
            }
        }

        // Main key inheritance is ONLY permitted when:
        // 1. Emotion uses the provider's official default endpoint (not a custom endpoint),
        // 2. Emotion provider matches the main chat provider, AND
        // 3. Main chat PromptTask uses the provider's official default endpoint (blank baseUrl OR exact
        //    raw string match against the provider's canonical official endpoint whitelist — no URL decoding
        //    or path normalization). Any workspace/custom path requires a dedicated emotion API key.
        boolean canInheritMainKey = false;
        if (!hasCustomBaseUrl && chatProvider != null && emotionProvider == chatProvider) {
            if (StringUtils.isBlank(chatPromptTaskBaseUrl)) {
                canInheritMainKey = true;
            } else {
                canInheritMainKey =
                        isCanonicalOfficialEndpoint(emotionProvider, nativeDecision, chatPromptTaskBaseUrl.trim());
            }
        }

        return new RouteResolution(
                true, emotionProvider, nativeDecision, effectiveBaseUrl, hasCustomBaseUrl, canInheritMainKey, null);
    }

    static boolean isCanonicalOfficialEndpoint(ModelProvider provider, boolean nativeDecision, String rawTrimmedUrl) {
        if (provider == null || StringUtils.isBlank(rawTrimmedUrl)) {
            return false;
        }
        return switch (provider) {
            case DASH_SCOPE ->
                rawTrimmedUrl.equals("https://dashscope.aliyuncs.com/compatible-mode/v1")
                        || rawTrimmedUrl.equals("https://dashscope.aliyuncs.com/compatible-mode/v1/");
            case OPEN_AI ->
                rawTrimmedUrl.equals("https://api.openai.com/v1") || rawTrimmedUrl.equals("https://api.openai.com/v1/");
            case GOOGLE_AI ->
                nativeDecision
                        ? (rawTrimmedUrl.equals("https://generativelanguage.googleapis.com/v1beta")
                                || rawTrimmedUrl.equals("https://generativelanguage.googleapis.com/v1beta/"))
                        : (rawTrimmedUrl.equals("https://generativelanguage.googleapis.com/v1beta/openai")
                                || rawTrimmedUrl.equals("https://generativelanguage.googleapis.com/v1beta/openai/"));
            default -> false;
        };
    }

    public static boolean resolveNativeDecision(ModelProvider provider, String modelName, String normalizedProtocol) {
        if (EmotionParams.PROTOCOL_OPENAI_CHAT_JSON.equals(normalizedProtocol)) {
            return false;
        }
        boolean supportsNative = provider == ModelProvider.DASH_SCOPE
                || provider == ModelProvider.OPEN_AI
                || provider == ModelProvider.GOOGLE_AI;
        if (EmotionParams.PROTOCOL_NATIVE_DECISION.equals(normalizedProtocol)) {
            return supportsNative;
        }
        if (!supportsNative) {
            return false;
        }
        String lower = modelName.toLowerCase(Locale.ROOT);
        return switch (provider) {
            case DASH_SCOPE -> lower.contains("decision");
            case OPEN_AI -> lower.contains("luna") || lower.contains("decision");
            case GOOGLE_AI -> lower.contains("decision");
            default -> false;
        };
    }

    public static String defaultBaseUrlFor(ModelProvider provider, boolean nativeDecision) {
        if (provider == null) {
            return null;
        }
        return switch (provider) {
            case DASH_SCOPE -> DEFAULT_DASHSCOPE_COMPAT_URL;
            case OPEN_AI -> DEFAULT_OPENAI_BASE_URL;
            case GOOGLE_AI -> nativeDecision ? DEFAULT_GOOGLE_AI_BASE_URL : DEFAULT_GOOGLE_AI_OPENAI_COMPAT_URL;
            default -> null;
        };
    }
}
