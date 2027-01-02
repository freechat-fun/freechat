package fun.freechat.api.util;

import static fun.freechat.util.ByteUtils.isTrue;

import fun.freechat.api.dto.ChatEmotionStateDTO;
import fun.freechat.model.CharacterBackend;
import fun.freechat.model.CharacterInfo;
import fun.freechat.model.ChatEmotionState;
import fun.freechat.model.PromptTask;
import fun.freechat.service.ai.AiModelInfo;
import fun.freechat.service.chat.emotion.ChatEmotionService;
import fun.freechat.service.chat.emotion.EmotionEndpointValidator;
import fun.freechat.service.chat.emotion.EmotionGuidanceLang;
import fun.freechat.service.chat.emotion.EmotionGuidanceRenderer;
import fun.freechat.service.chat.emotion.EmotionParams;
import fun.freechat.service.chat.emotion.EmotionProperties;
import fun.freechat.service.chat.emotion.EmotionRouteResolver;
import fun.freechat.service.chat.emotion.RoleProfileCatalog;
import fun.freechat.service.chat.emotion.RoleProfileConfig;
import fun.freechat.service.enums.ModelProvider;
import fun.freechat.service.util.InfoUtils;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.type.TypeReference;

/**
 * Shared validation, readiness check, and DTO projection helper for emotion endpoints across REST
 * APIs (v2/v3) and Telegram commands.
 */
public final class EmotionApiHelper {

    private EmotionApiHelper() {}

    public static void validateEmotionBackendFields(
            CharacterBackend backend,
            CharacterBackend existing,
            EmotionEndpointValidator endpointValidator,
            EmotionProperties properties) {
        if (backend == null) {
            return;
        }
        // Preserve existing encrypted/decrypted secret when client sends back masked placeholder.
        if (existing != null && StringUtils.isNotBlank(existing.getEmotionApiKeyValue())) {
            String masked = InfoUtils.desensitize(existing.getEmotionApiKeyValue());
            if (StringUtils.equals(backend.getEmotionApiKeyValue(), masked)) {
                backend.setEmotionApiKeyValue(existing.getEmotionApiKeyValue());
            }
        }
        // Same safeguard for liveApiKeyValue if sent masked.
        if (existing != null && StringUtils.isNotBlank(existing.getLiveApiKeyValue())) {
            String masked = InfoUtils.desensitize(existing.getLiveApiKeyValue());
            if (StringUtils.equals(backend.getLiveApiKeyValue(), masked)) {
                backend.setLiveApiKeyValue(existing.getLiveApiKeyValue());
            }
        }

        // Merge partial updates with existing persisted fields so validation inspects the effective final state.
        boolean effectiveEnabled = backend.getEnableEmotion() != null
                ? isTrue(backend.getEnableEmotion())
                : (existing != null && isTrue(existing.getEnableEmotion()));
        String effectiveModelId = backend.getEmotionModelId() != null
                ? backend.getEmotionModelId()
                : (existing != null ? existing.getEmotionModelId() : null);
        String effectiveParamsJson = backend.getEmotionParams() != null
                ? backend.getEmotionParams()
                : (existing != null ? existing.getEmotionParams() : null);
        String effectiveKeyName = backend.getEmotionApiKeyName() != null
                ? backend.getEmotionApiKeyName()
                : (existing != null ? existing.getEmotionApiKeyName() : null);
        String effectiveKeyValue = backend.getEmotionApiKeyValue() != null
                ? backend.getEmotionApiKeyValue()
                : (existing != null ? existing.getEmotionApiKeyValue() : null);

        EmotionParams parsed = EmotionParams.empty();
        if (StringUtils.isNotBlank(effectiveParamsJson)) {
            try {
                parsed = EmotionParams.parseStrict(effectiveParamsJson, InfoUtils.defaultMapper());
            } catch (IllegalArgumentException e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
            }
            int minMs = properties != null ? properties.getMinTimeoutMs() : 1000;
            int maxMs = properties != null ? properties.getMaxTimeoutMs() : 15000;
            if (parsed.timeoutMs() != null && (parsed.timeoutMs() < minMs || parsed.timeoutMs() > maxMs)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "emotionParams.timeoutMs must be between " + minMs + " and " + maxMs);
            }
            if (StringUtils.isNotBlank(parsed.baseUrl()) && endpointValidator != null) {
                try {
                    endpointValidator.validateCustomBaseUrl(parsed.baseUrl());
                } catch (IllegalArgumentException e) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
                }
            }
        }

        if (effectiveEnabled) {
            AiModelInfo modelInfo = InfoUtils.toAiModelInfo(effectiveModelId);
            if (modelInfo == null || StringUtils.isBlank(modelInfo.getName())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "emotionModelId is required when enableEmotion is true");
            }
            ModelProvider emotionProvider = ModelProvider.of(modelInfo.getProvider());
            EmotionRouteResolver.RouteResolution route = EmotionRouteResolver.resolve(
                    emotionProvider,
                    modelInfo.getName(),
                    parsed.protocol(),
                    parsed.baseUrl(),
                    null,
                    null,
                    endpointValidator);
            if (!route.supported()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, route.rejectReason());
            }
            if (StringUtils.isNotBlank(parsed.baseUrl())) {
                boolean hasDedicatedKey =
                        StringUtils.isNotBlank(effectiveKeyName) || StringUtils.isNotBlank(effectiveKeyValue);
                if (!hasDedicatedKey) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "A dedicated emotion API key is required when a custom emotion endpoint is configured");
                }
            }
        }
    }

    public static boolean isEmotionReady(
            CharacterBackend backend, PromptTask chatPromptTask, EmotionProperties properties) {
        if (backend == null || !isTrue(backend.getEnableEmotion())) {
            return false;
        }
        if (properties != null && !properties.isEnabled()) {
            return false;
        }
        AiModelInfo emotionModel = InfoUtils.toAiModelInfo(backend.getEmotionModelId());
        if (emotionModel == null || StringUtils.isBlank(emotionModel.getName())) {
            return false;
        }
        EmotionParams params;
        try {
            params = EmotionParams.parseStrict(backend.getEmotionParams(), InfoUtils.defaultMapper());
        } catch (IllegalArgumentException e) {
            return false;
        }
        if (StringUtils.isNotBlank(params.baseUrl()) && properties != null && !properties.isAllowCustomEndpoints()) {
            return false;
        }

        AiModelInfo mainModel = chatPromptTask != null ? InfoUtils.toAiModelInfo(chatPromptTask.getModelId()) : null;
        ModelProvider mainProvider =
                mainModel != null ? ModelProvider.of(mainModel.getProvider()) : ModelProvider.UNKNOWN;
        ModelProvider emotionProvider = ModelProvider.of(emotionModel.getProvider());
        String mainBaseUrl = extractPromptTaskBaseUrl(chatPromptTask);

        EmotionRouteResolver.RouteResolution route = EmotionRouteResolver.resolve(
                emotionProvider,
                emotionModel.getName(),
                params.protocol(),
                params.baseUrl(),
                mainProvider,
                mainBaseUrl,
                null);
        if (!route.supported()) {
            return false;
        }

        boolean hasDedicatedKey = StringUtils.isNotBlank(backend.getEmotionApiKeyName())
                || StringUtils.isNotBlank(backend.getEmotionApiKeyValue());
        if (hasDedicatedKey) {
            return true;
        }
        if (!route.canInheritMainKey() || chatPromptTask == null) {
            return false;
        }
        return StringUtils.isNotBlank(chatPromptTask.getApiKeyName())
                || StringUtils.isNotBlank(chatPromptTask.getApiKeyValue());
    }

    private static String extractPromptTaskBaseUrl(PromptTask promptTask) {
        if (promptTask == null || StringUtils.isBlank(promptTask.getParams())) {
            return null;
        }
        try {
            Map<String, Object> map = InfoUtils.defaultMapper()
                    .readValue(promptTask.getParams(), new TypeReference<Map<String, Object>>() {});
            if (map != null && map.get("baseUrl") instanceof String s && StringUtils.isNotBlank(s)) {
                return s.trim();
            }
        } catch (Exception ignored) {
            return "unknown://unreadable";
        }
        return null;
    }

    public static boolean isEmotionPublicAndReady(
            CharacterBackend backend, PromptTask chatPromptTask, EmotionProperties properties) {
        return backend != null
                && isTrue(backend.getEmotionPublic())
                && isEmotionReady(backend, chatPromptTask, properties);
    }

    public static ChatEmotionStateDTO buildEmotionStateDto(
            String chatId,
            CharacterBackend backend,
            CharacterInfo characterInfo,
            ChatEmotionService chatEmotionService,
            EmotionGuidanceRenderer renderer) {
        EmotionParams params = EmotionParams.fromJson(backend.getEmotionParams(), InfoUtils.defaultMapper());
        RoleProfileConfig role = RoleProfileCatalog.resolve(params.effectiveRoleProfileId());
        EmotionGuidanceLang lang =
                EmotionGuidanceLang.resolveFromCharacterLang(characterInfo != null ? characterInfo.getLang() : null);
        ChatEmotionState state = chatEmotionService != null ? chatEmotionService.getState(chatId) : null;
        if (state == null) {
            return ChatEmotionStateDTO.initial(chatId, role, lang, renderer.renderInitialDisplayExplanation(lang));
        }
        return ChatEmotionStateDTO.from(state, role);
    }
}
