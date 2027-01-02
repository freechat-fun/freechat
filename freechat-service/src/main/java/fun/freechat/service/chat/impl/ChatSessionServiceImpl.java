package fun.freechat.service.chat.impl;

import static dev.langchain4j.internal.Utils.getOrDefault;
import static dev.langchain4j.store.embedding.filter.MetadataFilterBuilder.metadataKey;
import static fun.freechat.service.ai.AiModelFactory.createDashScopeDecisionModel;
import static fun.freechat.service.ai.AiModelFactory.createEmotionOpenAiChatModel;
import static fun.freechat.service.ai.AiModelFactory.createGoogleAiChatModel;
import static fun.freechat.service.ai.AiModelFactory.createGoogleAiDecisionModel;
import static fun.freechat.service.ai.AiModelFactory.createGoogleAiImageChatModel;
import static fun.freechat.service.ai.AiModelFactory.createGoogleAiStreamingChatModel;
import static fun.freechat.service.ai.AiModelFactory.createOllamaChatModel;
import static fun.freechat.service.ai.AiModelFactory.createOllamaStreamingChatModel;
import static fun.freechat.service.ai.AiModelFactory.createOpenAiChatModel;
import static fun.freechat.service.ai.AiModelFactory.createOpenAiDecisionModel;
import static fun.freechat.service.ai.AiModelFactory.createOpenAiImageChatModel;
import static fun.freechat.service.ai.AiModelFactory.createOpenAiModerationModel;
import static fun.freechat.service.ai.AiModelFactory.createOpenAiStreamingChatModel;
import static fun.freechat.service.ai.AiModelFactory.createQwenChatModel;
import static fun.freechat.service.ai.AiModelFactory.createQwenImageModel;
import static fun.freechat.service.ai.AiModelFactory.createQwenStreamingChatModel;
import static fun.freechat.service.enums.ChatVar.CHARACTER_CHAT_EXAMPLE;
import static fun.freechat.service.enums.ChatVar.CHARACTER_CHAT_STYLE;
import static fun.freechat.service.enums.ChatVar.CHARACTER_DESCRIPTION;
import static fun.freechat.service.enums.ChatVar.CHARACTER_GENDER;
import static fun.freechat.service.enums.ChatVar.CHARACTER_GREETING;
import static fun.freechat.service.enums.ChatVar.CHARACTER_LANG;
import static fun.freechat.service.enums.ChatVar.CHARACTER_NICKNAME;
import static fun.freechat.service.enums.ChatVar.CHARACTER_PROFILE;
import static fun.freechat.service.enums.ChatVar.CHAT_CONTEXT;
import static fun.freechat.service.enums.ChatVar.USER_NICKNAME;
import static fun.freechat.service.enums.ChatVar.USER_PROFILE;
import static fun.freechat.service.enums.EmbeddingRecordMeta.MEMORY_ID;
import static fun.freechat.service.enums.EmbeddingStoreType.documentTypeForLang;
import static fun.freechat.service.util.CacheUtils.IN_PROCESS_LONG_CACHE_MANAGER;
import static fun.freechat.service.util.CacheUtils.LONG_PERIOD_CACHE_NAME;
import static fun.freechat.service.util.ChannelUtils.isValidChannelUser;
import static fun.freechat.util.ByteUtils.isTrue;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.input.PromptTemplate;
import dev.langchain4j.model.moderation.Moderation;
import dev.langchain4j.model.moderation.ModerationModel;
import dev.langchain4j.rag.DefaultRetrievalAugmentor;
import dev.langchain4j.rag.RetrievalAugmentor;
import dev.langchain4j.rag.content.injector.ContentInjector;
import dev.langchain4j.rag.content.injector.DefaultContentInjector;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.rag.query.Query;
import dev.langchain4j.rag.query.transformer.QueryTransformer;
import dev.langchain4j.service.ModerationException;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import fun.freechat.langchain4j.memory.chat.SystemAlwaysOnTopMessageWindowChatMemory;
import fun.freechat.langchain4j.rag.query.transformer.DelegatedQueryTransformer;
import fun.freechat.langchain4j.rag.query.transformer.NamedCompressingQueryTransformer;
import fun.freechat.model.CharacterBackend;
import fun.freechat.model.CharacterInfo;
import fun.freechat.model.ChatContext;
import fun.freechat.model.PromptInfo;
import fun.freechat.model.PromptTask;
import fun.freechat.model.User;
import fun.freechat.service.account.SysUserService;
import fun.freechat.service.ai.AiApiKeyService;
import fun.freechat.service.ai.AiModelInfo;
import fun.freechat.service.ai.CloseableAiApiKey;
import fun.freechat.service.character.CharacterService;
import fun.freechat.service.chat.ChatContextExtUtils;
import fun.freechat.service.chat.ChatContextService;
import fun.freechat.service.chat.ChatMemoryService;
import fun.freechat.service.chat.ChatSession;
import fun.freechat.service.chat.ChatSessionService;
import fun.freechat.service.chat.MemoryUsage;
import fun.freechat.service.chat.emotion.ChatModelEmotionEncoder;
import fun.freechat.service.chat.emotion.DecisionModelEmotionEncoder;
import fun.freechat.service.chat.emotion.EmotionEndpointValidator;
import fun.freechat.service.chat.emotion.EmotionGuidanceLang;
import fun.freechat.service.chat.emotion.EmotionParams;
import fun.freechat.service.chat.emotion.EmotionProperties;
import fun.freechat.service.chat.emotion.EmotionRouteResolver;
import fun.freechat.service.chat.emotion.EmotionRuntime;
import fun.freechat.service.chat.emotion.EmotionStimulusEncoder;
import fun.freechat.service.chat.emotion.NeutralConfidenceBand;
import fun.freechat.service.chat.emotion.RoleProfileCatalog;
import fun.freechat.service.chat.emotion.RoleProfileConfig;
import fun.freechat.service.chat.memory.MemoryModelResolver;
import fun.freechat.service.common.ShortLinkService;
import fun.freechat.service.enums.ChatVar;
import fun.freechat.service.enums.ModelProvider;
import fun.freechat.service.enums.PromptFormat;
import fun.freechat.service.prompt.ChatPromptContent;
import fun.freechat.service.prompt.PromptService;
import fun.freechat.service.prompt.PromptTaskService;
import fun.freechat.service.rag.EmbeddingModelService;
import fun.freechat.service.rag.EmbeddingStoreService;
import fun.freechat.service.tools.ToolRuntimeBroker;
import fun.freechat.service.util.CacheUtils;
import fun.freechat.service.util.InfoUtils;
import fun.freechat.service.util.PromptUtils;
import fun.freechat.util.LangUtils;
import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Consumer;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.NotImplementedException;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.Cache;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;

@Service
@Slf4j
@SuppressWarnings("unused")
public class ChatSessionServiceImpl implements ChatSessionService {
    static final String CACHE_KEY_PREFIX = "ChatSessionService_";
    static final String CACHE_KEY_SPEL_PREFIX = "'" + CACHE_KEY_PREFIX + "' + ";

    @Value("${app.homeUrl}")
    private String homeUrl;

    @Value("${chat.rag.maxResults}")
    private Integer maxResults;

    @Value("${chat.rag.minScore}")
    private Double minScore;

    @Autowired
    private CharacterService characterService;

    @Autowired
    private ChatContextService chatContextService;

    @Autowired
    private PromptService promptService;

    @Autowired
    private PromptTaskService promptTaskService;

    @Autowired
    private AiApiKeyService aiApiKeyService;

    @Autowired
    private SysUserService userService;

    @Autowired
    private ChatMemoryService chatMemoryService;

    @Autowired(required = false)
    private EmotionEndpointValidator emotionEndpointValidator;

    @Autowired(required = false)
    private EmotionProperties emotionProperties;

    @Autowired
    private MemoryModelResolver memoryModels;

    @Autowired
    private EmbeddingStoreService<TextSegment> embeddingStoreService;

    @Autowired
    private EmbeddingModelService embeddingModelService;

    @Autowired
    private ShortLinkService shortLinkService;

    @Autowired
    @Qualifier("taskExecutor")
    private ThreadPoolTaskExecutor executor;

    @Autowired
    private ChatTaskQueueManager queueManager;

    @Autowired
    private ToolRuntimeBroker toolRuntimeBroker;

    @Autowired
    private fun.freechat.service.skills.SkillRuntimeBinder skillRuntimeBinder;

    @Autowired
    private fun.freechat.service.connectors.ConnectorRuntimeBinder connectorRuntimeBinder;

    private synchronized Lock getLock(Cache cache, String chatId) {
        if (cache == null) {
            return new ReentrantLock();
        }
        return cache.get(CACHE_KEY_PREFIX + "_lock_" + chatId, ReentrantLock::new);
    }

    private CloseableAiApiKey getCloseableAiApiKey(
            ChatContext context, String userId, PromptTask promptTask, String specialApiKey, String specialApiValue) {
        String apiKeyOwner = context.getUserId();
        String apiKeyName = context.getApiKeyName();
        String apiKeyValue = context.getApiKeyValue();
        if (StringUtils.isBlank(apiKeyName) && StringUtils.isBlank(apiKeyValue)) {
            apiKeyOwner = userId;
            apiKeyName = getOrDefault(specialApiKey, promptTask.getApiKeyName());
            apiKeyValue = getOrDefault(specialApiValue, promptTask.getApiKeyValue());
        }

        return StringUtils.isBlank(apiKeyName)
                ? aiApiKeyService.use(apiKeyValue)
                : aiApiKeyService.use(apiKeyOwner, apiKeyName);
    }

    private CloseableAiApiKey getCloseableAiApiKeyForChatModel(
            ChatContext context, String userId, PromptTask promptTask) {
        return getCloseableAiApiKey(context, userId, promptTask, null, null);
    }

    private CloseableAiApiKey getCloseableAiApiKeyForModerationModel(
            ChatContext context, String userId, PromptTask promptTask, CharacterBackend backend) {
        return getCloseableAiApiKey(
                context, userId, promptTask, backend.getModerationApiKeyName(), backend.getModerationApiKeyValue());
    }

    private CloseableAiApiKey getCloseableAiApiKeyForImageModel(
            ChatContext context,
            String ownerId,
            PromptTask promptTask,
            CharacterBackend backend,
            ModelProvider imageProvider,
            ModelProvider chatProvider) {
        // Tier 1: Chatter dedicated Image BYOK (isolated from text-chat & Live keys)
        if (context != null) {
            String chatterImageKeyName = ChatContextExtUtils.getImageApiKeyName(context.getExt());
            if (StringUtils.isNotBlank(chatterImageKeyName) && StringUtils.isNotBlank(context.getUserId())) {
                return aiApiKeyService.use(context.getUserId(), chatterImageKeyName);
            }
            String chatterImageKeyValue = ChatContextExtUtils.getImageApiKeyValue(context.getExt());
            if (StringUtils.isNotBlank(chatterImageKeyValue)) {
                return aiApiKeyService.use(chatterImageKeyValue);
            }
        }
        // Tier 2: Creator dedicated Image key
        if (StringUtils.isNotBlank(backend.getImageApiKeyName())) {
            return aiApiKeyService.use(ownerId, backend.getImageApiKeyName());
        }
        if (StringUtils.isNotBlank(backend.getImageApiKeyValue())) {
            return aiApiKeyService.use(backend.getImageApiKeyValue());
        }
        // Tier 3: Creator main chat credentials ONLY when imageProvider == chatProvider
        if (imageProvider == chatProvider && promptTask != null) {
            if (StringUtils.isNotBlank(promptTask.getApiKeyName())) {
                return aiApiKeyService.use(ownerId, promptTask.getApiKeyName());
            }
            if (StringUtils.isNotBlank(promptTask.getApiKeyValue())) {
                return aiApiKeyService.use(promptTask.getApiKeyValue());
            }
        }
        return null;
    }

    private CloseableAiApiKey getCloseableAiApiKeyForEmotionModel(
            String ownerId, PromptTask promptTask, CharacterBackend backend, boolean canInheritMainKey) {
        if (StringUtils.isNotBlank(backend.getEmotionApiKeyName())) {
            return aiApiKeyService.use(ownerId, backend.getEmotionApiKeyName());
        }
        if (StringUtils.isNotBlank(backend.getEmotionApiKeyValue())) {
            return aiApiKeyService.use(backend.getEmotionApiKeyValue());
        }
        // P0-01 / P0-3: Only inherit creator's main PromptTask key when route explicitly permits it
        // (same provider, official default endpoint, and main PromptTask not routed to a different custom gateway).
        // Never inherit chatter BYOK key.
        if (canInheritMainKey && promptTask != null) {
            if (StringUtils.isNotBlank(promptTask.getApiKeyName())) {
                return aiApiKeyService.use(ownerId, promptTask.getApiKeyName());
            }
            if (StringUtils.isNotBlank(promptTask.getApiKeyValue())) {
                return aiApiKeyService.use(promptTask.getApiKeyValue());
            }
        }
        return null;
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
            // Treat unreadable promptTask params conservatively as custom to prevent wrong-origin inheritance.
            return "unknown://unreadable";
        }
        return null;
    }

    private EmotionRuntime buildEmotionRuntime(
            String ownerId,
            CharacterInfo characterInfo,
            PromptTask promptTask,
            CharacterBackend backend,
            ModelProvider chatProvider) {
        if (backend == null || !isTrue(backend.getEnableEmotion())) {
            return EmotionRuntime.disabled(backend != null ? backend.getBackendId() : null);
        }
        EmotionProperties props = emotionProperties != null ? emotionProperties : new EmotionProperties();
        if (!props.isEnabled()) {
            return EmotionRuntime.disabled(backend.getBackendId());
        }

        boolean isPublic = isTrue(backend.getEmotionPublic());
        EmotionGuidanceLang guidanceLang =
                EmotionGuidanceLang.resolveFromCharacterLang(characterInfo != null ? characterInfo.getLang() : null);
        EmotionParams params;
        try {
            params = EmotionParams.parseStrict(backend.getEmotionParams(), InfoUtils.defaultMapper());
        } catch (IllegalArgumentException e) {
            log.warn("Invalid emotionParams on backend {}: {}", backend.getBackendId(), e.getMessage());
            return EmotionRuntime.notReady(
                    backend.getBackendId(),
                    isPublic,
                    backend.getEmotionModelId(),
                    RoleProfileCatalog.resolve(null),
                    guidanceLang);
        }
        RoleProfileConfig roleProfile = RoleProfileCatalog.resolve(params.effectiveRoleProfileId());
        AiModelInfo emotionModelInfo = InfoUtils.toAiModelInfo(backend.getEmotionModelId());
        if (emotionModelInfo == null || StringUtils.isBlank(emotionModelInfo.getName())) {
            log.warn("Emotion enabled on backend {} but emotionModelId is missing/invalid", backend.getBackendId());
            return EmotionRuntime.notReady(
                    backend.getBackendId(), isPublic, backend.getEmotionModelId(), roleProfile, guidanceLang);
        }

        ModelProvider emotionProvider = ModelProvider.of(emotionModelInfo.getProvider());
        String modelName = emotionModelInfo.getName().trim();
        String chatPromptTaskBaseUrl = extractPromptTaskBaseUrl(promptTask);

        // P0-01: Resolve and validate complete (provider, protocol, destination baseUrl, key-inheritance)
        // route BEFORE resolving any API key or constructing any outbound HTTP client.
        EmotionRouteResolver.RouteResolution route = EmotionRouteResolver.resolve(
                emotionProvider,
                modelName,
                params.protocol(),
                params.baseUrl(),
                chatProvider,
                chatPromptTaskBaseUrl,
                emotionEndpointValidator);
        if (!route.supported()) {
            log.warn(
                    "Unsupported/invalid emotion route for backend {} (model={}): {}",
                    backend.getBackendId(),
                    backend.getEmotionModelId(),
                    route.rejectReason());
            return EmotionRuntime.notReady(
                    backend.getBackendId(), isPublic, backend.getEmotionModelId(), roleProfile, guidanceLang);
        }

        int requestedTimeout = params.timeoutMs() != null ? params.timeoutMs() : props.getDefaultTimeoutMs();
        int timeoutMs = Math.max(props.getMinTimeoutMs(), Math.min(props.getMaxTimeoutMs(), requestedTimeout));
        int configuredDeadline = Math.max(props.getMinTimeoutMs(), props.getDeadlineMs());
        int deadlineMs = params.timeoutMs() == null
                ? Math.min(timeoutMs + 500, configuredDeadline)
                : Math.min(timeoutMs + 500, props.getMaxTimeoutMs() + 500);
        Duration timeout = Duration.ofMillis(timeoutMs);

        try (var apiKeyClient =
                getCloseableAiApiKeyForEmotionModel(ownerId, promptTask, backend, route.canInheritMainKey())) {
            if (apiKeyClient == null || StringUtils.isBlank(apiKeyClient.token())) {
                log.warn(
                        "No valid API key configured for emotion model {} on backend {} (customEndpoint={}, canInherit={})",
                        backend.getEmotionModelId(),
                        backend.getBackendId(),
                        route.customEndpoint(),
                        route.canInheritMainKey());
                return EmotionRuntime.notReady(
                        backend.getBackendId(), isPublic, backend.getEmotionModelId(), roleProfile, guidanceLang);
            }

            Map<String, Object> modelParams = new LinkedHashMap<>(params.asModelParameters());
            modelParams.put("baseUrl", route.effectiveBaseUrl());
            Consumer<URI> preConnectValidator =
                    emotionEndpointValidator != null ? emotionEndpointValidator::validateOutboundUri : null;

            EmotionStimulusEncoder encoder;
            if (route.nativeDecision()) {
                var decisionModel =
                        switch (route.provider()) {
                            case DASH_SCOPE ->
                                createDashScopeDecisionModel(
                                        apiKeyClient.token(),
                                        modelName,
                                        modelParams,
                                        timeout,
                                        emotionEndpointValidator != null
                                                ? emotionEndpointValidator::validateUri
                                                : null);
                            case OPEN_AI ->
                                createOpenAiDecisionModel(
                                        apiKeyClient.token(), modelName, modelParams, timeout, preConnectValidator);
                            case GOOGLE_AI ->
                                createGoogleAiDecisionModel(
                                        apiKeyClient.token(), modelName, modelParams, timeout, preConnectValidator);
                            default -> null;
                        };
                if (decisionModel == null) {
                    log.warn(
                            "Unsupported native decision provider {} for backend {}",
                            route.provider(),
                            backend.getBackendId());
                    return EmotionRuntime.notReady(
                            backend.getBackendId(), isPublic, backend.getEmotionModelId(), roleProfile, guidanceLang);
                }
                encoder = new DecisionModelEmotionEncoder(
                        decisionModel,
                        NeutralConfidenceBand.defaults(),
                        props.getMaxHistoryContextMessages(),
                        props.getMaxContextMessageChars(),
                        props.getMaxUserInputChars());
            } else {
                ChatModel fallbackChatModel = createEmotionOpenAiChatModel(
                        apiKeyClient.token(), modelName, modelParams, timeout, preConnectValidator);
                encoder = new ChatModelEmotionEncoder(
                        fallbackChatModel,
                        modelName,
                        InfoUtils.defaultMapper(),
                        NeutralConfidenceBand.defaults(),
                        props.getMaxHistoryContextMessages(),
                        props.getMaxContextMessageChars(),
                        props.getMaxUserInputChars());
            }

            return new EmotionRuntime(
                    backend.getBackendId(),
                    true,
                    isPublic,
                    true,
                    backend.getEmotionModelId(),
                    roleProfile,
                    guidanceLang,
                    encoder,
                    timeoutMs,
                    deadlineMs);
        } catch (Exception e) {
            log.warn("Failed to build emotion runtime for backend {}: {}", backend.getBackendId(), e.getMessage());
            return EmotionRuntime.notReady(
                    backend.getBackendId(), isPublic, backend.getEmotionModelId(), roleProfile, guidanceLang);
        }
    }

    private ChatModel buildImageChatModel(
            ChatContext context,
            String ownerId,
            PromptTask promptTask,
            CharacterBackend backend,
            AiModelInfo imageModelInfo,
            ModelProvider chatProvider)
            throws IOException {
        if (imageModelInfo == null || StringUtils.isBlank(imageModelInfo.getName())) {
            return null;
        }
        ModelProvider specialProvider = getOrDefault(ModelProvider.of(imageModelInfo.getProvider()), chatProvider);
        Map<String, Object> specialParameters = StringUtils.isNotBlank(backend.getImageParams())
                ? InfoUtils.defaultMapper().readValue(backend.getImageParams(), new TypeReference<>() {})
                : Collections.emptyMap();
        try (var apiKeyClient = getCloseableAiApiKeyForImageModel(
                context, ownerId, promptTask, backend, specialProvider, chatProvider)) {
            if (apiKeyClient == null || StringUtils.isBlank(apiKeyClient.token())) {
                log.warn(
                        "No valid API key configured for image model {} (provider={}); falling back to local album",
                        imageModelInfo.getModelId(),
                        specialProvider);
                return null;
            }
            return switch (specialProvider) {
                case DASH_SCOPE ->
                    createQwenImageModel(apiKeyClient.token(), imageModelInfo.getName(), specialParameters);
                case OPEN_AI ->
                    createOpenAiImageChatModel(apiKeyClient.token(), imageModelInfo.getName(), specialParameters);
                case GOOGLE_AI ->
                    createGoogleAiImageChatModel(apiKeyClient.token(), imageModelInfo.getName(), specialParameters);
                default -> throw new NotImplementedException("Unsupported image provider: " + specialProvider);
            };
        }
    }

    @Override
    // ChatSession cannot be serialized. Use the in-process cache.
    @Cacheable(
            cacheNames = LONG_PERIOD_CACHE_NAME,
            cacheManager = IN_PROCESS_LONG_CACHE_MANAGER,
            key = CACHE_KEY_SPEL_PREFIX + "#p0",
            unless = "#result == null")
    public ChatSession get(String chatId) {
        ChatContext context = chatContextService.get(chatId);
        if (context == null) {
            return null;
        }
        return get(context);
    }

    @Override
    public ChatSession get(ChatContext context) {
        String chatId = context.getChatId();
        Cache cache = CacheUtils.inProcessLongPeriodCache();
        Lock lock = getLock(cache, chatId);

        lock.lock();
        String stage = "configuration";
        try {
            CharacterBackend backend = characterService.getBackend(context.getBackendId());
            String characterUid = backend.getCharacterUid();
            String ownerId = characterService.getOwnerByUid(characterUid);
            User owner = userService.loadByUserId(ownerId);
            Long characterId = characterService.getLatestIdByUid(characterUid, owner);
            CharacterInfo characterInfo =
                    characterService.details(characterId, owner).getLeft();
            PromptTask promptTask = promptTaskService.get(backend.getChatPromptTaskId());
            Long promptId = promptService.getLatestIdByUid(promptTask.getPromptUid(), owner);
            PromptInfo promptInfo = promptService.details(promptId, owner).getLeft();
            User user = userService.loadByUserId(context.getUserId());
            if (user == null && !isValidChannelUser(context)) {
                throw new IllegalStateException("Chat user unavailable");
            }
            stage = "memory-configuration";
            String memoryFingerprint = memoryModels.sessionFingerprint(
                    context, backend, ownerId, characterInfo, promptTask, promptInfo, user);
            stage = "models";
            AiModelInfo modelInfo = InfoUtils.toAiModelInfo(promptTask.getModelId());
            AiModelInfo imageModelInfo = InfoUtils.toAiModelInfo(backend.getImageModelId());
            AiModelInfo moderationModelInfo = InfoUtils.toAiModelInfo(backend.getModerationModelId());
            ModelProvider provider = ModelProvider.of(modelInfo.getProvider());
            Map<String, Object> parameters = StringUtils.isNotBlank(promptTask.getParams())
                    ? InfoUtils.defaultMapper().readValue(promptTask.getParams(), new TypeReference<>() {})
                    : Collections.emptyMap();

            ChatModel chatModel;
            StreamingChatModel streamingChatModel;
            try (var apiKeyClient = getCloseableAiApiKeyForChatModel(context, ownerId, promptTask)) {
                switch (provider) {
                    case OPEN_AI -> {
                        chatModel = createOpenAiChatModel(apiKeyClient.token(), modelInfo.getName(), parameters);
                        streamingChatModel =
                                createOpenAiStreamingChatModel(apiKeyClient.token(), modelInfo.getName(), parameters);
                    }
                    case GOOGLE_AI -> {
                        chatModel = createGoogleAiChatModel(apiKeyClient.token(), modelInfo.getName(), parameters);
                        streamingChatModel =
                                createGoogleAiStreamingChatModel(apiKeyClient.token(), modelInfo.getName(), parameters);
                    }
                    case DASH_SCOPE -> {
                        chatModel = createQwenChatModel(apiKeyClient.token(), modelInfo.getName(), parameters);
                        streamingChatModel =
                                createQwenStreamingChatModel(apiKeyClient.token(), modelInfo.getName(), parameters);
                    }
                    case OLLAMA -> {
                        chatModel = createOllamaChatModel(modelInfo.getName(), parameters);
                        streamingChatModel = createOllamaStreamingChatModel(modelInfo.getName(), parameters);
                    }
                    default -> throw new NotImplementedException("Not implemented.");
                }
            }

            ChatModel imageChatModel =
                    buildImageChatModel(context, ownerId, promptTask, backend, imageModelInfo, provider);
            EmotionRuntime emotionRuntime = buildEmotionRuntime(ownerId, characterInfo, promptTask, backend, provider);

            ModerationModel moderationModel = null;
            if (moderationModelInfo != null) {
                ModelProvider specialProvider =
                        getOrDefault(ModelProvider.of(moderationModelInfo.getProvider()), provider);
                Map<String, Object> specialParameters = StringUtils.isNotBlank(backend.getModerationParams())
                        ? InfoUtils.defaultMapper().readValue(backend.getModerationParams(), new TypeReference<>() {})
                        : Collections.emptyMap();
                try (var apiKeyClient = getCloseableAiApiKeyForModerationModel(context, ownerId, promptTask, backend)) {
                    switch (specialProvider) {
                        case OPEN_AI ->
                            moderationModel = createOpenAiModerationModel(
                                    apiKeyClient.token(), moderationModelInfo.getName(), specialParameters);
                        default -> throw new NotImplementedException("Not implemented.");
                    }
                }
            }

            stage = "prompt";
            String promptTemplate = isTrue(promptTask.getDraft()) && StringUtils.isNotBlank(promptInfo.getDraft())
                    ? PromptUtils.getDraftTemplate(promptInfo.getDraft())
                    : promptInfo.getTemplate();
            ChatPromptContent prompt = InfoUtils.defaultMapper().readValue(promptTemplate, ChatPromptContent.class);

            String characterNickname = context.getCharacterNickname();
            if (StringUtils.isBlank(characterNickname)) {
                characterNickname = characterInfo.getName();
            }

            String userNickname = StringUtils.defaultIfBlank(context.getUserNickname(), null);
            if (StringUtils.isBlank(userNickname) && user != null) {
                userNickname = user.getNickname();
            }
            if (StringUtils.isBlank(userNickname) && user != null) {
                userNickname = user.getPreferredUsername();
            }
            if (StringUtils.isBlank(userNickname) && user != null) {
                userNickname = user.getUsername();
            }

            String userProfile = context.getUserProfile();
            if (StringUtils.isBlank(userProfile) && user != null) {
                userProfile = user.getProfile();
            }

            Map<String, Object> variables = HashMap.newHashMap(ChatVar.values().length);

            if (StringUtils.isNotBlank(promptInfo.getInputs())) {
                Map<String, Object> inputs =
                        InfoUtils.defaultMapper().readValue(promptInfo.getInputs(), new TypeReference<>() {});
                for (Map.Entry<String, Object> input : inputs.entrySet()) {
                    Object value = input.getValue();
                    if (value == null || (value instanceof String strValue && StringUtils.isBlank(strValue))) {
                        continue;
                    }
                    variables.put(input.getKey(), value);
                }
            }

            if (StringUtils.isNotBlank(promptTask.getVariables())) {
                Map<String, Object> predefinedVariables =
                        InfoUtils.defaultMapper().readValue(promptTask.getVariables(), new TypeReference<>() {});
                variables.putAll(predefinedVariables);
            }

            String lang = characterInfo.getLang();
            variables.put(CHARACTER_LANG.text(), LangUtils.codeToLabel(lang));
            variables.put(CHARACTER_NICKNAME.text(), characterNickname);
            variables.put(CHARACTER_DESCRIPTION.text(), characterInfo.getDescription());
            variables.put(CHARACTER_GENDER.text(), characterInfo.getGender());
            variables.put(CHARACTER_CHAT_STYLE.text(), getOrBlank(characterInfo.getChatStyle()));
            variables.put(CHARACTER_CHAT_EXAMPLE.text(), getOrBlank(characterInfo.getChatExample()));
            variables.put(CHARACTER_GREETING.text(), getOrBlank(characterInfo.getGreeting()));
            variables.put(CHARACTER_PROFILE.text(), getOrBlank(characterInfo.getProfile()));
            variables.put(USER_PROFILE.text(), getOrBlank(userProfile));
            variables.put(USER_NICKNAME.text(), userNickname);
            variables.put(CHAT_CONTEXT.text(), getOrBlank(context.getAbout()));

            stage = "memory";
            Integer windowSize = backend.getMessageWindowSize();
            SystemAlwaysOnTopMessageWindowChatMemory chatMemory = SystemAlwaysOnTopMessageWindowChatMemory.builder()
                    .id(chatId)
                    .maxMessages(windowSize)
                    .chatMemoryStore(chatMemoryService)
                    .build();

            PromptFormat promptFormat = PromptFormat.of(promptInfo.getFormat());
            boolean memoryEnabled =
                    backend.getLongTermMemoryWindowSize() != null && backend.getLongTermMemoryWindowSize() > 0;
            if (!memoryEnabled && CollectionUtils.isEmpty(chatMemory.messages())) {
                chatMemory.add(SystemMessage.from(promptService.apply(prompt.getSystem(), variables, promptFormat)));
                if (CollectionUtils.isNotEmpty(prompt.getMessages())) {
                    prompt.getMessages().forEach(chatMemory::add);
                }
            }

            // knowledge
            stage = "retrieval";
            EmbeddingModel embeddingModel = embeddingModelService.modelForLang(lang);
            EmbeddingStore<TextSegment> embeddingStore =
                    embeddingStoreService.of(characterUid, documentTypeForLang(lang));

            QueryTransformer origQueryTransformer = NamedCompressingQueryTransformer.extraBuilder()
                    .aiName(characterNickname)
                    .chatModel(chatModel)
                    .promptTemplate(
                            "zh".equalsIgnoreCase(lang)
                                    ? NamedCompressingQueryTransformer.DEFAULT_PROMPT_TEMPLATE_ZH
                                    : NamedCompressingQueryTransformer.DEFAULT_PROMPT_TEMPLATE_EN)
                    .build();

            QueryTransformer delegatedQueryTransformer = DelegatedQueryTransformer.builder()
                    .queryTransformer(origQueryTransformer)
                    .postProcessor(queries -> queries.stream()
                            .map(query -> Query.from(embeddingModelService.queryPrefixForLang(lang) + query.text()))
                            .toList())
                    .build();

            ContentRetriever contentRetriever = EmbeddingStoreContentRetriever.builder()
                    .embeddingModel(embeddingModel)
                    .embeddingStore(embeddingStore)
                    .maxResults(maxResults)
                    .minScore(minScore)
                    .filter(metadataKey(MEMORY_ID.text()).isEqualTo(characterUid))
                    .build();

            ContentInjector contentInjector = DefaultContentInjector.builder()
                    .promptTemplate(PromptTemplate.from("{{{contents}}}"))
                    .build();

            RetrievalAugmentor retrievalAugmentor = DefaultRetrievalAugmentor.builder()
                    .queryTransformer(delegatedQueryTransformer)
                    .contentRetriever(contentRetriever)
                    .contentInjector(contentInjector)
                    .executor(executor)
                    .build();

            stage = "usage";
            MemoryUsage memoryUsage = chatMemoryService.usage(chatId);

            // tools
            stage = "tools";
            AlbumTool albumTool = AlbumTool.builder()
                    .homeUrl(homeUrl)
                    .characterService(characterService)
                    .chatContextService(chatContextService)
                    .chatSessionService(this)
                    .shortLinkService(shortLinkService)
                    .lang(lang)
                    .build();

            return ChatSession.builder()
                    .chatModel(chatModel)
                    .streamingChatModel(streamingChatModel)
                    .imageChatModel(imageChatModel)
                    .emotionRuntime(emotionRuntime)
                    .moderationModel(moderationModel)
                    .chatMemory(chatMemory)
                    .prompt(prompt)
                    .promptFormat(promptFormat)
                    .variables(variables)
                    .retriever(retrievalAugmentor)
                    .memoryUsage(memoryUsage)
                    .memoryFingerprint(memoryFingerprint)
                    .objectsWithTools(List.of(albumTool))
                    .toolBinder(
                            toolRuntimeBroker.binder(chatId, context.getUserId(), characterUid, backend.getBackendId()))
                    .skillBinder(skillRuntimeBinder.binder(
                            chatId, context.getUserId(), characterUid, backend.getBackendId()))
                    .connectorBinder(connectorRuntimeBinder.binder(
                            chatId, context.getUserId(), characterUid, backend.getBackendId()))
                    .build();
        } catch (RuntimeException | IOException e) {
            log.warn(
                    "Failed to build chat session of {} (stage={}, error={})",
                    chatId,
                    stage,
                    e.getClass().getSimpleName());
            return null;
        } finally {
            try {
                lock.unlock();
            } catch (Exception ignored) {
                log.warn("Chat session coordination release failed");
            }
        }
    }

    @Override
    @CacheEvict(
            cacheNames = LONG_PERIOD_CACHE_NAME,
            cacheManager = IN_PROCESS_LONG_CACHE_MANAGER,
            key = CACHE_KEY_SPEL_PREFIX + "#p0")
    public void reset(String chatId) {
        queueManager.drainAndRemove(chatId, 30_000);
    }

    @Override
    @Async
    public CompletableFuture<Moderation> triggerModerationIfNeeded(
            ChatSession session, List<dev.langchain4j.data.message.ChatMessage> messages) {
        ModerationModel moderationModel = session.getModerationModel();
        if (moderationModel == null) {
            return null;
        }
        List<ChatMessage> messagesToModerate = removeToolMessages(messages);
        return CompletableFuture.completedFuture(
                moderationModel.moderate(messagesToModerate).content());
    }

    @Override
    public void verifyModerationIfNeeded(Future<Moderation> moderationFuture) {
        if (moderationFuture != null) {
            try {
                Moderation moderation = moderationFuture.get();
                if (moderation != null && moderation.flagged()) {
                    throw new ModerationException(
                            String.format("Text \"%s\" violates content policy", moderation.flaggedText()), moderation);
                }
            } catch (InterruptedException | ExecutionException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    @Override
    public ChatSession createTemporary(ChatContext context, ChatMemoryStore memoryStore) {
        String chatId = context.getChatId();
        try {
            CharacterBackend backend = characterService.getBackend(context.getBackendId());
            String characterUid = backend.getCharacterUid();
            String ownerId = characterService.getOwnerByUid(characterUid);
            User owner = userService.loadByUserId(ownerId);
            Long characterId = characterService.getLatestIdByUid(characterUid, owner);
            CharacterInfo characterInfo =
                    characterService.details(characterId, owner).getLeft();
            PromptTask promptTask = promptTaskService.get(backend.getChatPromptTaskId());
            AiModelInfo modelInfo = InfoUtils.toAiModelInfo(promptTask.getModelId());
            AiModelInfo imageModelInfo = InfoUtils.toAiModelInfo(backend.getImageModelId());
            AiModelInfo moderationModelInfo = InfoUtils.toAiModelInfo(backend.getModerationModelId());
            ModelProvider provider = ModelProvider.of(modelInfo.getProvider());
            Map<String, Object> parameters = StringUtils.isNotBlank(promptTask.getParams())
                    ? InfoUtils.defaultMapper().readValue(promptTask.getParams(), new TypeReference<>() {})
                    : Collections.emptyMap();

            ChatModel chatModel;
            StreamingChatModel streamingChatModel;
            try (var apiKeyClient = getCloseableAiApiKeyForChatModel(context, ownerId, promptTask)) {
                switch (provider) {
                    case OPEN_AI -> {
                        chatModel = createOpenAiChatModel(apiKeyClient.token(), modelInfo.getName(), parameters);
                        streamingChatModel =
                                createOpenAiStreamingChatModel(apiKeyClient.token(), modelInfo.getName(), parameters);
                    }
                    case GOOGLE_AI -> {
                        chatModel = createGoogleAiChatModel(apiKeyClient.token(), modelInfo.getName(), parameters);
                        streamingChatModel =
                                createGoogleAiStreamingChatModel(apiKeyClient.token(), modelInfo.getName(), parameters);
                    }
                    case DASH_SCOPE -> {
                        chatModel = createQwenChatModel(apiKeyClient.token(), modelInfo.getName(), parameters);
                        streamingChatModel =
                                createQwenStreamingChatModel(apiKeyClient.token(), modelInfo.getName(), parameters);
                    }
                    case OLLAMA -> {
                        chatModel = createOllamaChatModel(modelInfo.getName(), parameters);
                        streamingChatModel = createOllamaStreamingChatModel(modelInfo.getName(), parameters);
                    }
                    default -> throw new NotImplementedException("Not implemented.");
                }
            }

            ChatModel imageChatModel =
                    buildImageChatModel(context, ownerId, promptTask, backend, imageModelInfo, provider);

            ModerationModel moderationModel = null;
            if (moderationModelInfo != null) {
                ModelProvider specialProvider =
                        getOrDefault(ModelProvider.of(moderationModelInfo.getProvider()), provider);
                Map<String, Object> specialParameters = StringUtils.isNotBlank(backend.getModerationParams())
                        ? InfoUtils.defaultMapper().readValue(backend.getModerationParams(), new TypeReference<>() {})
                        : Collections.emptyMap();
                try (var apiKeyClient = getCloseableAiApiKeyForModerationModel(context, ownerId, promptTask, backend)) {
                    switch (specialProvider) {
                        case OPEN_AI ->
                            moderationModel = createOpenAiModerationModel(
                                    apiKeyClient.token(), moderationModelInfo.getName(), specialParameters);
                        default -> throw new NotImplementedException("Not implemented.");
                    }
                }
            }

            Long promptId = promptService.getLatestIdByUid(promptTask.getPromptUid(), owner);
            PromptInfo promptInfo = promptService.details(promptId, owner).getLeft();
            String promptTemplate = isTrue(promptTask.getDraft()) && StringUtils.isNotBlank(promptInfo.getDraft())
                    ? PromptUtils.getDraftTemplate(promptInfo.getDraft())
                    : promptInfo.getTemplate();
            ChatPromptContent prompt = InfoUtils.defaultMapper().readValue(promptTemplate, ChatPromptContent.class);

            String characterNickname = context.getCharacterNickname();
            if (StringUtils.isBlank(characterNickname)) {
                characterNickname = characterInfo.getName();
            }

            String userNickname = context.getUserNickname();
            String userProfile = context.getUserProfile();

            Map<String, Object> variables = HashMap.newHashMap(ChatVar.values().length);

            if (StringUtils.isNotBlank(promptInfo.getInputs())) {
                Map<String, Object> inputs =
                        InfoUtils.defaultMapper().readValue(promptInfo.getInputs(), new TypeReference<>() {});
                for (Map.Entry<String, Object> input : inputs.entrySet()) {
                    Object value = input.getValue();
                    if (value == null || (value instanceof String strValue && StringUtils.isBlank(strValue))) {
                        continue;
                    }
                    variables.put(input.getKey(), value);
                }
            }

            if (StringUtils.isNotBlank(promptTask.getVariables())) {
                Map<String, Object> predefinedVariables =
                        InfoUtils.defaultMapper().readValue(promptTask.getVariables(), new TypeReference<>() {});
                variables.putAll(predefinedVariables);
            }

            String lang = characterInfo.getLang();
            variables.put(CHARACTER_LANG.text(), LangUtils.codeToLabel(lang));
            variables.put(CHARACTER_NICKNAME.text(), characterNickname);
            variables.put(CHARACTER_DESCRIPTION.text(), characterInfo.getDescription());
            variables.put(CHARACTER_GENDER.text(), characterInfo.getGender());
            variables.put(CHARACTER_CHAT_STYLE.text(), getOrBlank(characterInfo.getChatStyle()));
            variables.put(CHARACTER_CHAT_EXAMPLE.text(), getOrBlank(characterInfo.getChatExample()));
            variables.put(CHARACTER_GREETING.text(), getOrBlank(characterInfo.getGreeting()));
            variables.put(CHARACTER_PROFILE.text(), getOrBlank(characterInfo.getProfile()));
            variables.put(USER_PROFILE.text(), getOrBlank(userProfile));
            variables.put(USER_NICKNAME.text(), userNickname);
            variables.put(CHAT_CONTEXT.text(), getOrBlank(context.getAbout()));

            Integer windowSize = backend.getMessageWindowSize();
            SystemAlwaysOnTopMessageWindowChatMemory chatMemory = SystemAlwaysOnTopMessageWindowChatMemory.builder()
                    .id(chatId)
                    .maxMessages(windowSize)
                    .chatMemoryStore(memoryStore)
                    .build();

            PromptFormat promptFormat = PromptFormat.of(promptInfo.getFormat());
            List<ChatMessage> messages = chatMemory.messages();
            if (CollectionUtils.isEmpty(messages)) {
                chatMemory.add(SystemMessage.from(promptService.apply(prompt.getSystem(), variables, promptFormat)));

                if (CollectionUtils.isNotEmpty(prompt.getMessages())) {
                    prompt.getMessages().forEach(chatMemory::add);
                }
            }

            // knowledge
            EmbeddingModel embeddingModel = embeddingModelService.modelForLang(lang);
            EmbeddingStore<TextSegment> embeddingStore =
                    embeddingStoreService.of(characterUid, documentTypeForLang(lang));

            QueryTransformer origQueryTransformer = NamedCompressingQueryTransformer.extraBuilder()
                    .aiName(characterNickname)
                    .chatModel(chatModel)
                    .promptTemplate(
                            "zh".equalsIgnoreCase(lang)
                                    ? NamedCompressingQueryTransformer.DEFAULT_PROMPT_TEMPLATE_ZH
                                    : NamedCompressingQueryTransformer.DEFAULT_PROMPT_TEMPLATE_EN)
                    .build();

            QueryTransformer delegatedQueryTransformer = DelegatedQueryTransformer.builder()
                    .queryTransformer(origQueryTransformer)
                    .postProcessor(queries -> queries.stream()
                            .map(query -> Query.from(embeddingModelService.queryPrefixForLang(lang) + query.text()))
                            .toList())
                    .build();

            ContentRetriever contentRetriever = EmbeddingStoreContentRetriever.builder()
                    .embeddingModel(embeddingModel)
                    .embeddingStore(embeddingStore)
                    .maxResults(maxResults)
                    .minScore(minScore)
                    .filter(metadataKey(MEMORY_ID.text()).isEqualTo(characterUid))
                    .build();

            ContentInjector contentInjector = DefaultContentInjector.builder()
                    .promptTemplate(PromptTemplate.from("{{{contents}}}"))
                    .build();

            RetrievalAugmentor retrievalAugmentor = DefaultRetrievalAugmentor.builder()
                    .queryTransformer(delegatedQueryTransformer)
                    .contentRetriever(contentRetriever)
                    .contentInjector(contentInjector)
                    .executor(executor)
                    .build();

            return ChatSession.builder()
                    .chatModel(chatModel)
                    .streamingChatModel(streamingChatModel)
                    .imageChatModel(imageChatModel)
                    .moderationModel(moderationModel)
                    .chatMemory(chatMemory)
                    .prompt(prompt)
                    .promptFormat(promptFormat)
                    .variables(variables)
                    .retriever(retrievalAugmentor)
                    .build();
        } catch (NotImplementedException
                | NoSuchElementException
                | NullPointerException
                | JacksonException
                | IOException e) {
            log.warn("Failed to build chat session of {}", chatId);
            return null;
        }
    }

    private List<ChatMessage> removeToolMessages(List<ChatMessage> messages) {
        return messages.stream()
                .filter(it -> !(it instanceof ToolExecutionResultMessage))
                .filter(it -> !(it instanceof AiMessage aiMessage && aiMessage.hasToolExecutionRequests()))
                .toList();
    }

    private String getOrBlank(String content) {
        return StringUtils.isBlank(content) ? "" : content;
    }
}
