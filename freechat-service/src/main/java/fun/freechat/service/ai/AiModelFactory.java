package fun.freechat.service.ai;

import static dev.langchain4j.internal.Utils.getOrDefault;

import dev.langchain4j.community.model.dashscope.QwenChatModel;
import dev.langchain4j.community.model.dashscope.QwenChatRequestParameters;
import dev.langchain4j.community.model.dashscope.QwenEmbeddingModel;
import dev.langchain4j.community.model.dashscope.QwenLanguageModel;
import dev.langchain4j.community.model.dashscope.QwenStreamingChatModel;
import dev.langchain4j.community.model.dashscope.QwenStreamingLanguageModel;
import dev.langchain4j.data.image.Image;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.Content;
import dev.langchain4j.data.message.ImageContent;
import dev.langchain4j.data.message.TextContent;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.http.client.HttpClientBuilder;
import dev.langchain4j.http.client.HttpRequest;
import dev.langchain4j.http.client.SuccessfulHttpResponse;
import dev.langchain4j.http.client.jdk.JdkHttpClient;
import dev.langchain4j.http.client.jdk.JdkHttpClientBuilder;
import dev.langchain4j.http.client.sse.ServerSentEventListener;
import dev.langchain4j.http.client.sse.ServerSentEventParser;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.request.ResponseFormat;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.decision.DecisionModel;
import dev.langchain4j.model.googleai.GeminiThinkingConfig;
import dev.langchain4j.model.googleai.GoogleAiEmbeddingModel;
import dev.langchain4j.model.googleai.GoogleAiGeminiChatModel;
import dev.langchain4j.model.googleai.GoogleAiGeminiDecisionModel;
import dev.langchain4j.model.googleai.GoogleAiGeminiImageModel;
import dev.langchain4j.model.googleai.GoogleAiGeminiStreamingChatModel;
import dev.langchain4j.model.image.ImageModel;
import dev.langchain4j.model.ollama.OllamaChatModel;
import dev.langchain4j.model.ollama.OllamaChatRequestParameters;
import dev.langchain4j.model.ollama.OllamaEmbeddingModel;
import dev.langchain4j.model.ollama.OllamaLanguageModel;
import dev.langchain4j.model.ollama.OllamaStreamingChatModel;
import dev.langchain4j.model.ollama.OllamaStreamingLanguageModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiChatRequestParameters;
import dev.langchain4j.model.openai.OpenAiDecisionModel;
import dev.langchain4j.model.openai.OpenAiEmbeddingModel;
import dev.langchain4j.model.openai.OpenAiImageModel;
import dev.langchain4j.model.openai.OpenAiLanguageModel;
import dev.langchain4j.model.openai.OpenAiModerationModel;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;
import dev.langchain4j.model.openai.OpenAiStreamingLanguageModel;
import dev.langchain4j.model.output.Response;
import fun.freechat.langchain4j.model.dashscope.DashScopeDecisionModel;
import fun.freechat.service.common.FileStore;
import fun.freechat.service.util.StoreUtils;
import fun.freechat.util.HttpUtils;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;
import org.apache.commons.lang3.StringUtils;

public class AiModelFactory {
    private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(60L);

    private AiModelFactory() {}

    public static OpenAiLanguageModel createOpenAiLanguageModel(
            String apiKey, String modelName, Map<String, Object> parameters) {
        return OpenAiLanguageModel.builder()
                .apiKey(apiKey)
                .modelName(modelName)
                .timeout(DEFAULT_TIMEOUT)
                .baseUrl(getString(parameters, "baseUrl"))
                .temperature(getDouble(parameters, "temperature"))
                .build();
    }

    public static OpenAiStreamingLanguageModel createOpenAiStreamingLanguageModel(
            String apiKey, String modelName, Map<String, Object> parameters) {
        return OpenAiStreamingLanguageModel.builder()
                .apiKey(apiKey)
                .modelName(modelName)
                .timeout(DEFAULT_TIMEOUT)
                .baseUrl(getString(parameters, "baseUrl"))
                .temperature(getDouble(parameters, "temperature"))
                .build();
    }

    public static OpenAiChatModel createOpenAiChatModel(
            String apiKey, String modelName, Map<String, Object> parameters) {
        return createOpenAiChatModel(apiKey, modelName, parameters, DEFAULT_TIMEOUT);
    }

    public static OpenAiChatModel createOpenAiChatModel(
            String apiKey, String modelName, Map<String, Object> parameters, Duration timeout) {
        OpenAiChatRequestParameters modelParameters = OpenAiChatRequestParameters.builder()
                .modelName(modelName)
                .temperature(getDouble(parameters, "temperature"))
                .topP(getDouble(parameters, "topP"))
                .maxCompletionTokens(getInteger(parameters, "maxTokens"))
                .presencePenalty(getDouble(parameters, "presencePenalty"))
                .frequencyPenalty(getDouble(parameters, "frequencyPenalty"))
                .stopSequences((List<String>) parameters.get("stop"))
                .seed(getInteger(parameters, "seed"))
                .responseFormat(
                        "json_object".equals(parameters.get("responseFormat"))
                                ? ResponseFormat.JSON
                                : ResponseFormat.TEXT)
                .reasoningEffort(getString(parameters, "reasoningEffort"))
                .build();

        return OpenAiChatModel.builder()
                .apiKey(apiKey)
                .baseUrl((String) parameters.get("baseUrl"))
                .timeout(requireTimeout(timeout))
                .logRequests(false)
                .logResponses(false)
                .defaultRequestParameters(modelParameters)
                .build();
    }

    public static OpenAiStreamingChatModel createOpenAiStreamingChatModel(
            String apiKey, String modelName, Map<String, Object> parameters) {
        OpenAiChatRequestParameters modelParameters = OpenAiChatRequestParameters.builder()
                .modelName(modelName)
                .temperature(getDouble(parameters, "temperature"))
                .topP(getDouble(parameters, "topP"))
                .maxCompletionTokens(getInteger(parameters, "maxTokens"))
                .presencePenalty(getDouble(parameters, "presencePenalty"))
                .frequencyPenalty(getDouble(parameters, "frequencyPenalty"))
                .stopSequences((List<String>) parameters.get("stop"))
                .seed(getInteger(parameters, "seed"))
                .responseFormat(
                        "json_object".equals(parameters.get("responseFormat"))
                                ? ResponseFormat.JSON
                                : ResponseFormat.TEXT)
                .reasoningEffort(getString(parameters, "reasoningEffort"))
                .build();

        return OpenAiStreamingChatModel.builder()
                .apiKey(apiKey)
                .baseUrl((String) parameters.get("baseUrl"))
                .timeout(DEFAULT_TIMEOUT)
                .logRequests(false)
                .logResponses(false)
                .defaultRequestParameters(modelParameters)
                .build();
    }

    public static OpenAiEmbeddingModel createOpenAiEmbeddingModel(
            String apiKey, String modelName, Map<String, Object> parameters) {
        return OpenAiEmbeddingModel.builder()
                .apiKey(apiKey)
                .modelName(modelName)
                .baseUrl(getString(parameters, "baseUrl"))
                .build();
    }

    public static OpenAiModerationModel createOpenAiModerationModel(
            String apiKey, String modelName, Map<String, Object> parameters) {
        return OpenAiModerationModel.builder()
                .apiKey(apiKey)
                .modelName(modelName)
                .timeout(DEFAULT_TIMEOUT)
                .baseUrl(getString(parameters, "baseUrl"))
                .build();
    }

    public static GoogleAiGeminiChatModel createGoogleAiChatModel(
            String apiKey, String modelName, Map<String, Object> parameters) {
        return createGoogleAiChatModel(apiKey, modelName, parameters, DEFAULT_TIMEOUT);
    }

    public static GoogleAiGeminiChatModel createGoogleAiChatModel(
            String apiKey, String modelName, Map<String, Object> parameters, Duration timeout) {
        var builder = GoogleAiGeminiChatModel.builder()
                .apiKey(apiKey)
                .modelName(modelName)
                .temperature(getDouble(parameters, "temperature"))
                .topP(getDouble(parameters, "topP"))
                .topK(getInteger(parameters, "topK"))
                .maxOutputTokens(getInteger(parameters, "maxTokens"))
                .seed(getInteger(parameters, "seed"))
                .presencePenalty(getDouble(parameters, "presencePenalty"))
                .frequencyPenalty(getDouble(parameters, "frequencyPenalty"))
                .stopSequences((List<String>) parameters.get("stop"))
                .responseFormat(
                        "json_object".equals(parameters.get("responseFormat"))
                                ? ResponseFormat.JSON
                                : ResponseFormat.TEXT)
                .timeout(requireTimeout(timeout))
                .logRequests(false)
                .logResponses(false);

        String baseUrl = getString(parameters, "baseUrl");
        if (baseUrl != null && !baseUrl.isBlank()) {
            builder.baseUrl(baseUrl.trim());
        }

        Boolean allowGoogleSearch = getBoolean(parameters, "allowGoogleSearch");
        if (allowGoogleSearch == null) {
            allowGoogleSearch = getBoolean(parameters, "enableSearch");
        }
        if (allowGoogleSearch != null) {
            builder.allowGoogleSearch(allowGoogleSearch);
        }

        GeminiThinkingConfig thinkingConfig = buildGeminiThinkingConfig(parameters);
        if (thinkingConfig != null) {
            builder.thinkingConfig(thinkingConfig).returnThinking(true);
        }

        return builder.build();
    }

    public static GoogleAiGeminiStreamingChatModel createGoogleAiStreamingChatModel(
            String apiKey, String modelName, Map<String, Object> parameters) {
        var builder = GoogleAiGeminiStreamingChatModel.builder()
                .apiKey(apiKey)
                .modelName(modelName)
                .temperature(getDouble(parameters, "temperature"))
                .topP(getDouble(parameters, "topP"))
                .topK(getInteger(parameters, "topK"))
                .maxOutputTokens(getInteger(parameters, "maxTokens"))
                .seed(getInteger(parameters, "seed"))
                .presencePenalty(getDouble(parameters, "presencePenalty"))
                .frequencyPenalty(getDouble(parameters, "frequencyPenalty"))
                .stopSequences((List<String>) parameters.get("stop"))
                .responseFormat(
                        "json_object".equals(parameters.get("responseFormat"))
                                ? ResponseFormat.JSON
                                : ResponseFormat.TEXT)
                .timeout(DEFAULT_TIMEOUT)
                .logRequests(false)
                .logResponses(false);

        String baseUrl = getString(parameters, "baseUrl");
        if (baseUrl != null && !baseUrl.isBlank()) {
            builder.baseUrl(baseUrl.trim());
        }

        Boolean allowGoogleSearch = getBoolean(parameters, "allowGoogleSearch");
        if (allowGoogleSearch == null) {
            allowGoogleSearch = getBoolean(parameters, "enableSearch");
        }
        if (allowGoogleSearch != null) {
            builder.allowGoogleSearch(allowGoogleSearch);
        }

        GeminiThinkingConfig thinkingConfig = buildGeminiThinkingConfig(parameters);
        if (thinkingConfig != null) {
            builder.thinkingConfig(thinkingConfig).returnThinking(true);
        }

        return builder.build();
    }

    public static GoogleAiEmbeddingModel createGoogleAiEmbeddingModel(
            String apiKey, String modelName, Map<String, Object> parameters) {
        var builder = GoogleAiEmbeddingModel.builder()
                .apiKey(apiKey)
                .modelName(modelName)
                .timeout(DEFAULT_TIMEOUT);
        String baseUrl = getString(parameters, "baseUrl");
        if (baseUrl != null && !baseUrl.isBlank()) {
            builder.baseUrl(baseUrl.trim());
        }
        return builder.build();
    }

    private static GeminiThinkingConfig buildGeminiThinkingConfig(Map<String, Object> parameters) {
        Boolean enableThinking = getBoolean(parameters, "enableThinking");
        String thinkingLevel = getString(parameters, "thinkingLevel");
        if (Boolean.FALSE.equals(enableThinking)) {
            return null;
        }
        if (thinkingLevel != null && !thinkingLevel.isBlank()) {
            return GeminiThinkingConfig.builder()
                    .includeThoughts(true)
                    .thinkingLevel(thinkingLevel.trim().toUpperCase())
                    .build();
        }
        if (Boolean.TRUE.equals(enableThinking)) {
            return GeminiThinkingConfig.builder()
                    .includeThoughts(true)
                    .thinkingLevel(GeminiThinkingConfig.GeminiThinkingLevel.MEDIUM)
                    .build();
        }
        return null;
    }

    public static OllamaLanguageModel createOllamaLanguageModel(String modelName, Map<String, Object> parameters) {
        return OllamaLanguageModel.builder()
                .baseUrl(getString(parameters, "baseUrl"))
                .modelName(modelName)
                .temperature(getDouble(parameters, "temperature"))
                .topK(getInteger(parameters, "topK"))
                .topP(getDouble(parameters, "topP"))
                .repeatPenalty(getDouble(parameters, "repeatPenalty"))
                .seed(getInteger(parameters, "seed"))
                .numPredict(getInteger(parameters, "numPredict"))
                .numCtx(getInteger(parameters, "numCtx"))
                .stop((List<String>) parameters.get("stop"))
                .responseFormat(
                        "json".equals(getString(parameters, "format")) ? ResponseFormat.JSON : ResponseFormat.TEXT)
                .build();
    }

    public static OllamaStreamingLanguageModel createOllamaStreamingLanguageModel(
            String modelName, Map<String, Object> parameters) {
        return OllamaStreamingLanguageModel.builder()
                .baseUrl(getString(parameters, "baseUrl"))
                .modelName(modelName)
                .temperature(getDouble(parameters, "temperature"))
                .topK(getInteger(parameters, "topK"))
                .topP(getDouble(parameters, "topP"))
                .repeatPenalty(getDouble(parameters, "repeatPenalty"))
                .seed(getInteger(parameters, "seed"))
                .numPredict(getInteger(parameters, "numPredict"))
                .numCtx(getInteger(parameters, "numCtx"))
                .stop((List<String>) parameters.get("stop"))
                .responseFormat(
                        "json".equals(getString(parameters, "format")) ? ResponseFormat.JSON : ResponseFormat.TEXT)
                .build();
    }

    public static OllamaChatModel createOllamaChatModel(String modelName, Map<String, Object> parameters) {
        return createOllamaChatModel(modelName, parameters, DEFAULT_TIMEOUT);
    }

    public static OllamaChatModel createOllamaChatModel(
            String modelName, Map<String, Object> parameters, Duration timeout) {
        OllamaChatRequestParameters modelParameters = OllamaChatRequestParameters.builder()
                .modelName(modelName)
                .temperature(getDouble(parameters, "temperature"))
                .topK(getInteger(parameters, "topK"))
                .topP(getDouble(parameters, "topP"))
                .repeatPenalty(getDouble(parameters, "repeatPenalty"))
                .seed(getInteger(parameters, "seed"))
                .maxOutputTokens(getInteger(parameters, "numPredict"))
                .numCtx(getInteger(parameters, "numCtx"))
                .stopSequences((List<String>) parameters.get("stop"))
                .responseFormat(
                        "json".equals(getString(parameters, "format")) ? ResponseFormat.JSON : ResponseFormat.TEXT)
                .think(getBoolean(parameters, "think"))
                .build();

        return OllamaChatModel.builder()
                .baseUrl(getString(parameters, "baseUrl"))
                .timeout(requireTimeout(timeout))
                .logRequests(false)
                .logResponses(false)
                .defaultRequestParameters(modelParameters)
                .build();
    }

    public static OllamaStreamingChatModel createOllamaStreamingChatModel(
            String modelName, Map<String, Object> parameters) {
        OllamaChatRequestParameters modelParameters = OllamaChatRequestParameters.builder()
                .modelName(modelName)
                .temperature(getDouble(parameters, "temperature"))
                .topK(getInteger(parameters, "topK"))
                .topP(getDouble(parameters, "topP"))
                .repeatPenalty(getDouble(parameters, "repeatPenalty"))
                .seed(getInteger(parameters, "seed"))
                .maxOutputTokens(getInteger(parameters, "numPredict"))
                .numCtx(getInteger(parameters, "numCtx"))
                .stopSequences((List<String>) parameters.get("stop"))
                .responseFormat(
                        "json".equals(getString(parameters, "format")) ? ResponseFormat.JSON : ResponseFormat.TEXT)
                .think(getBoolean(parameters, "think"))
                .build();

        return OllamaStreamingChatModel.builder()
                .baseUrl(getString(parameters, "baseUrl"))
                .timeout(DEFAULT_TIMEOUT)
                .logRequests(false)
                .logResponses(false)
                .defaultRequestParameters(modelParameters)
                .build();
    }

    public static OllamaEmbeddingModel createOllamaEmbeddingModel(String modelName, Map<String, Object> parameters) {
        return OllamaEmbeddingModel.builder()
                .baseUrl(getString(parameters, "baseUrl"))
                .modelName(modelName)
                .build();
    }

    public static QwenLanguageModel createQwenLanguageModel(
            String apiKey, String modelName, Map<String, Object> parameters) {
        return QwenLanguageModel.builder()
                .apiKey(apiKey)
                .baseUrl(getString(parameters, "baseUrl"))
                .modelName(modelName)
                .topP(getDouble(parameters, "topP"))
                .topK(getInteger(parameters, "topK"))
                .enableSearch(getBoolean(parameters, "enableSearch"))
                .seed(getInteger(parameters, "seed"))
                .repetitionPenalty(getFloat(parameters, "repetitionPenalty"))
                .temperature(getFloat(parameters, "temperature"))
                .maxTokens(getInteger(parameters, "maxTokens"))
                .stops((List<String>) parameters.get("stops"))
                .build();
    }

    public static QwenStreamingLanguageModel createQwenStreamingLanguageModel(
            String apiKey, String modelName, Map<String, Object> parameters) {
        return QwenStreamingLanguageModel.builder()
                .apiKey(apiKey)
                .baseUrl(getString(parameters, "baseUrl"))
                .modelName(modelName)
                .topP(getDouble(parameters, "topP"))
                .topK(getInteger(parameters, "topK"))
                .enableSearch(getBoolean(parameters, "enableSearch"))
                .seed(getInteger(parameters, "seed"))
                .repetitionPenalty(getFloat(parameters, "repetitionPenalty"))
                .temperature(getFloat(parameters, "temperature"))
                .maxTokens(getInteger(parameters, "maxTokens"))
                .stops((List<String>) parameters.get("stops"))
                .build();
    }

    public static QwenChatModel createQwenChatModel(String apiKey, String modelName, Map<String, Object> parameters) {
        return createQwenChatModel(apiKey, modelName, parameters, DEFAULT_TIMEOUT);
    }

    public static QwenChatModel createQwenChatModel(
            String apiKey, String modelName, Map<String, Object> parameters, Duration timeout) {
        QwenChatRequestParameters modelParameters = QwenChatRequestParameters.builder()
                .modelName(modelName)
                .topP(getDouble(parameters, "topP"))
                .topK(getInteger(parameters, "topK"))
                .enableSearch(getBoolean(parameters, "enableSearch"))
                .seed(getInteger(parameters, "seed"))
                .temperature(getDouble(parameters, "temperature"))
                .maxOutputTokens(getInteger(parameters, "maxTokens"))
                .stopSequences((List<String>) parameters.get("stops"))
                .enableThinking(getBoolean(parameters, "enableThinking"))
                .enableSanitizeMessages(false)
                .build();

        return new DeadlineQwenChatModel(
                apiKey,
                getString(parameters, "baseUrl"),
                getFloat(parameters, "repetitionPenalty"),
                modelParameters,
                requireTimeout(timeout));
    }

    public static QwenStreamingChatModel createQwenStreamingChatModel(
            String apiKey, String modelName, Map<String, Object> parameters) {
        QwenChatRequestParameters modelParameters = QwenChatRequestParameters.builder()
                .modelName(modelName)
                .topP(getDouble(parameters, "topP"))
                .topK(getInteger(parameters, "topK"))
                .enableSearch(getBoolean(parameters, "enableSearch"))
                .seed(getInteger(parameters, "seed"))
                .temperature(getDouble(parameters, "temperature"))
                .maxOutputTokens(getInteger(parameters, "maxTokens"))
                .stopSequences((List<String>) parameters.get("stops"))
                .enableThinking(getBoolean(parameters, "enableThinking"))
                .enableSanitizeMessages(false)
                .build();

        return QwenStreamingChatModel.builder()
                .apiKey(apiKey)
                .baseUrl(getString(parameters, "baseUrl"))
                .repetitionPenalty(getFloat(parameters, "repetitionPenalty"))
                .defaultRequestParameters(modelParameters)
                .build();
    }

    public static QwenChatModel createQwenImageModel(String apiKey, String modelName, Map<String, Object> parameters) {
        String configuredSize = getString(parameters, "size");
        String resolvedSize;
        if ("auto".equalsIgnoreCase(configuredSize)) {
            resolvedSize = null;
        } else if (StringUtils.isBlank(configuredSize)) {
            resolvedSize = modelName != null && modelName.startsWith("wan2.7-") ? null : "720*1280";
        } else {
            resolvedSize = configuredSize;
        }
        QwenChatRequestParameters modelParameters = QwenChatRequestParameters.builder()
                .modelName(modelName)
                .isMultimodalModel(true)
                .seed(getInteger(parameters, "seed"))
                .enableSanitizeMessages(false)
                .n(getOrDefault(getInteger(parameters, "n"), 1))
                .size(resolvedSize)
                .promptExtend(getOrDefault(getBoolean(parameters, "promptExtend"), true))
                .negativePrompt(getString(parameters, "negativePrompt"))
                .build();

        return QwenChatModel.builder()
                .apiKey(apiKey)
                .baseUrl(getString(parameters, "baseUrl"))
                .defaultRequestParameters(modelParameters)
                .build();
    }

    public static ChatModel createOpenAiImageChatModel(
            String apiKey, String modelName, Map<String, Object> parameters) {
        OpenAiImageModel.OpenAiImageModelBuilder builder = OpenAiImageModel.builder()
                .apiKey(apiKey)
                .modelName(modelName)
                .timeout(Duration.ofSeconds(120L))
                .logRequests(false)
                .logResponses(false);

        String baseUrl = getString(parameters, "baseUrl");
        if (StringUtils.isNotBlank(baseUrl)) {
            builder.baseUrl(baseUrl);
        }
        String size = getString(parameters, "size");
        if (StringUtils.isNotBlank(size) && !"auto".equalsIgnoreCase(size)) {
            builder.size(size);
        }
        String quality = getString(parameters, "quality");
        if (StringUtils.isNotBlank(quality) && !"auto".equalsIgnoreCase(quality)) {
            builder.quality(quality);
        }
        String background = getString(parameters, "background");
        if (StringUtils.isNotBlank(background) && !"auto".equalsIgnoreCase(background)) {
            builder.background(background);
        }
        String outputFormat = getString(parameters, "outputFormat");
        if (StringUtils.isNotBlank(outputFormat)) {
            builder.outputFormat(outputFormat);
        }
        String moderation = getString(parameters, "moderation");
        if (StringUtils.isNotBlank(moderation) && !"auto".equalsIgnoreCase(moderation)) {
            builder.moderation(moderation);
        }

        return adaptImageModelToChatModel(builder.build());
    }

    public static ChatModel createGoogleAiImageChatModel(
            String apiKey, String modelName, Map<String, Object> parameters) {
        GoogleAiGeminiImageModel.GoogleAiGeminiImageModelBuilder builder = GoogleAiGeminiImageModel.builder()
                .apiKey(apiKey)
                .modelName(modelName)
                .timeout(Duration.ofSeconds(120L))
                .logRequests(false)
                .logResponses(false);

        String baseUrl = getString(parameters, "baseUrl");
        if (StringUtils.isNotBlank(baseUrl)) {
            builder.baseUrl(baseUrl);
        }
        String aspectRatio = getString(parameters, "aspectRatio");
        if (StringUtils.isNotBlank(aspectRatio)) {
            builder.aspectRatio(aspectRatio);
        }
        String imageSize = getString(parameters, "imageSize");
        if (StringUtils.isNotBlank(imageSize)) {
            builder.imageSize(imageSize);
        }

        return adaptImageModelToChatModel(builder.build());
    }

    public static ChatModel adaptImageModelToChatModel(ImageModel delegate) {
        return new ImageModelChatModelAdapter(delegate);
    }

    /**
     * Adapts LangChain4j {@link ImageModel} (OpenAI {@code gpt-image-*} and Google Gemini {@code gemini-*-image})
     * to the {@link ChatModel} interface consumed by {@code AlbumTool}, supporting both text-to-image generation
     * and reference-image face-consistent editing.
     */
    private static final class ImageModelChatModelAdapter implements ChatModel {
        private final ImageModel delegate;

        private ImageModelChatModelAdapter(ImageModel delegate) {
            this.delegate = delegate;
        }

        @Override
        public ChatResponse doChat(ChatRequest request) {
            StringBuilder promptBuilder = new StringBuilder();
            Image referenceImage = null;

            for (ChatMessage message : request.messages()) {
                if (message instanceof UserMessage userMessage) {
                    for (Content content : userMessage.contents()) {
                        if (content instanceof TextContent textContent && StringUtils.isNotBlank(textContent.text())) {
                            if (!promptBuilder.isEmpty()) {
                                promptBuilder.append('\n');
                            }
                            promptBuilder.append(textContent.text().trim());
                        } else if (content instanceof ImageContent imageContent && referenceImage == null) {
                            referenceImage = resolveReferenceImage(imageContent.image());
                        }
                    }
                }
            }

            String prompt = promptBuilder.toString();
            Response<Image> response =
                    referenceImage != null ? delegate.edit(referenceImage, prompt) : delegate.generate(prompt);
            Image generated = response == null ? null : response.content();
            AiMessage aiMessage = generated != null
                    ? AiMessage.builder()
                            .text("")
                            .attributes(Map.of(AiMessage.GENERATED_IMAGES_KEY, List.of(generated)))
                            .build()
                    : AiMessage.from("");
            return ChatResponse.builder()
                    .aiMessage(aiMessage)
                    .tokenUsage(response == null ? null : response.tokenUsage())
                    .build();
        }

        private static Image resolveReferenceImage(Image source) {
            if (source == null) {
                return null;
            }
            if (StringUtils.isNotBlank(source.base64Data())) {
                return source;
            }
            URI url = source.url();
            if (url == null) {
                return source;
            }
            // Try direct local FileStore lookup for /public/image/<base64> URLs first so localhost / private
            // character photos can be passed cleanly as inline base64 to external OpenAI / Google APIs.
            String path = url.getPath();
            if (StringUtils.isNotBlank(path)) {
                int idx = path.indexOf("/public/image/");
                if (idx >= 0) {
                    String encoded = path.substring(idx + "/public/image/".length());
                    if (StringUtils.isNotBlank(encoded)) {
                        try {
                            String subPath = new String(Base64.getUrlDecoder().decode(encoded), StandardCharsets.UTF_8);
                            FileStore store = StoreUtils.defaultFileStore();
                            String fullPath = StoreUtils.PUBLIC_DIR + subPath;
                            if (store != null && store.exists(fullPath)) {
                                byte[] bytes = store.readBytes(fullPath);
                                if (bytes != null && bytes.length > 0) {
                                    return Image.builder()
                                            .base64Data(Base64.getEncoder().encodeToString(bytes))
                                            .mimeType(guessImageMimeType(fullPath, bytes))
                                            .build();
                                }
                            }
                        } catch (IllegalArgumentException | IOException ignored) {
                            // Fall through to HTTP download
                        }
                    }
                }
            }

            HttpUtils.DownloadResult downloaded = HttpUtils.download(url.toString());
            if (downloaded != null && downloaded.content() != null && downloaded.content().length > 0) {
                String mime = StringUtils.isNotBlank(downloaded.contentType())
                        ? downloaded.contentType().split(";")[0].trim()
                        : guessImageMimeType(url.toString(), downloaded.content());
                return Image.builder()
                        .base64Data(Base64.getEncoder().encodeToString(downloaded.content()))
                        .mimeType(mime)
                        .build();
            }
            return source;
        }

        private static String guessImageMimeType(String name, byte[] bytes) {
            if (bytes != null && bytes.length >= 4) {
                if ((bytes[0] & 0xFF) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G') {
                    return "image/png";
                }
                if ((bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8) {
                    return "image/jpeg";
                }
                if (bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F') {
                    return "image/webp";
                }
            }
            if (name != null) {
                String lower = name.toLowerCase();
                if (lower.endsWith(".png")) {
                    return "image/png";
                }
                if (lower.endsWith(".webp")) {
                    return "image/webp";
                }
            }
            return "image/jpeg";
        }
    }

    public static QwenEmbeddingModel createQwenEmbeddingModel(
            String apiKey, String modelName, Map<String, Object> parameters) {
        return QwenEmbeddingModel.builder()
                .apiKey(apiKey)
                .baseUrl(getString(parameters, "baseUrl"))
                .modelName(modelName)
                .build();
    }

    private static Duration requireTimeout(Duration timeout) {
        if (timeout == null
                || timeout.compareTo(Duration.ofMillis(1)) < 0
                || timeout.compareTo(Duration.ofDays(365)) > 0) {
            throw new IllegalArgumentException("Model timeout must be between one millisecond and one year");
        }
        return timeout;
    }

    // Qwen lacks native timeouts; interruption bounds local waiting but cannot guarantee remote cancellation.
    private static final class DeadlineQwenChatModel extends QwenChatModel {
        private final Duration timeout;

        private DeadlineQwenChatModel(
                String apiKey,
                String baseUrl,
                Float repetitionPenalty,
                QwenChatRequestParameters parameters,
                Duration timeout) {
            super(
                    baseUrl,
                    apiKey,
                    null,
                    null,
                    null,
                    null,
                    null,
                    repetitionPenalty,
                    null,
                    null,
                    null,
                    null,
                    parameters,
                    null);
            this.timeout = timeout;
        }

        @Override
        public ChatResponse doChat(ChatRequest request) {
            FutureTask<ChatResponse> call = new FutureTask<>(() -> super.doChat(request));
            Thread.startVirtualThread(call);
            try {
                return call.get(timeout.toNanos(), TimeUnit.NANOSECONDS);
            } catch (TimeoutException ignored) {
                throw new IllegalStateException("Chat model request timed out");
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Chat model request interrupted");
            } catch (ExecutionException failure) {
                if (failure.getCause() instanceof RuntimeException runtime) {
                    throw runtime;
                }
                throw new IllegalStateException("Chat model request failed");
            } finally {
                call.cancel(true);
            }
        }
    }

    public static DecisionModel createOpenAiDecisionModel(
            String apiKey, String modelName, Map<String, Object> parameters, Duration timeout) {
        return createOpenAiDecisionModel(apiKey, modelName, parameters, timeout, null);
    }

    public static DecisionModel createOpenAiDecisionModel(
            String apiKey,
            String modelName,
            Map<String, Object> parameters,
            Duration timeout,
            Consumer<URI> preConnectValidator) {
        Duration effectiveTimeout = requireTimeout(timeout);
        String baseUrl = getString(parameters, "baseUrl");
        OpenAiDecisionModel.OpenAiDecisionModelBuilder builder = OpenAiDecisionModel.builder()
                .apiKey(apiKey)
                .modelName(modelName)
                .timeout(effectiveTimeout)
                .maxRetries(0)
                .logRequests(false)
                .logResponses(false)
                .httpClientBuilder(validatingNoRedirectHttpClientBuilder(effectiveTimeout, preConnectValidator));
        if (StringUtils.isNotBlank(baseUrl)) {
            builder.baseUrl(baseUrl);
        }
        return builder.build();
    }

    public static DecisionModel createGoogleAiDecisionModel(
            String apiKey, String modelName, Map<String, Object> parameters, Duration timeout) {
        return createGoogleAiDecisionModel(apiKey, modelName, parameters, timeout, null);
    }

    public static DecisionModel createGoogleAiDecisionModel(
            String apiKey,
            String modelName,
            Map<String, Object> parameters,
            Duration timeout,
            Consumer<URI> preConnectValidator) {
        Duration effectiveTimeout = requireTimeout(timeout);
        String baseUrl = getString(parameters, "baseUrl");
        GoogleAiGeminiDecisionModel.GoogleAiGeminiDecisionModelBuilder builder = GoogleAiGeminiDecisionModel.builder()
                .apiKey(apiKey)
                .modelName(modelName)
                .timeout(effectiveTimeout)
                .maxRetries(0)
                .logRequests(false)
                .logResponses(false)
                .httpClientBuilder(validatingNoRedirectHttpClientBuilder(effectiveTimeout, preConnectValidator));
        if (StringUtils.isNotBlank(baseUrl)) {
            builder.baseUrl(baseUrl);
        }
        return builder.build();
    }

    public static DecisionModel createDashScopeDecisionModel(
            String apiKey,
            String modelName,
            Map<String, Object> parameters,
            Duration timeout,
            Consumer<URI> preConnectValidator) {
        Duration effectiveTimeout = requireTimeout(timeout);
        String baseUrl = getString(parameters, "baseUrl");
        DashScopeDecisionModel.Builder builder = DashScopeDecisionModel.builder()
                .apiKey(apiKey)
                .modelName(modelName)
                .timeout(effectiveTimeout)
                .preConnectValidator(preConnectValidator);
        if (StringUtils.isNotBlank(baseUrl)) {
            builder.baseUrl(baseUrl);
        }
        return builder.build();
    }

    public static OpenAiChatModel createEmotionOpenAiChatModel(
            String apiKey, String modelName, Map<String, Object> parameters, Duration timeout) {
        return createEmotionOpenAiChatModel(apiKey, modelName, parameters, timeout, null);
    }

    public static OpenAiChatModel createEmotionOpenAiChatModel(
            String apiKey,
            String modelName,
            Map<String, Object> parameters,
            Duration timeout,
            Consumer<URI> preConnectValidator) {
        Duration effectiveTimeout = requireTimeout(timeout);
        String baseUrl = getString(parameters, "baseUrl");
        if (StringUtils.isBlank(baseUrl)) {
            throw new IllegalArgumentException(
                    "Explicit baseUrl is required for emotion OpenAI-compatible chat model to prevent cross-provider credential leakage");
        }
        OpenAiChatRequestParameters modelParameters = OpenAiChatRequestParameters.builder()
                .modelName(modelName)
                .temperature(0.0)
                .maxCompletionTokens(256)
                .responseFormat(ResponseFormat.JSON)
                .build();

        return OpenAiChatModel.builder()
                .apiKey(apiKey)
                .baseUrl(baseUrl.trim())
                .timeout(effectiveTimeout)
                .maxRetries(0)
                .logRequests(false)
                .logResponses(false)
                .httpClientBuilder(validatingNoRedirectHttpClientBuilder(effectiveTimeout, preConnectValidator))
                .defaultRequestParameters(modelParameters)
                .build();
    }

    private static HttpClientBuilder validatingNoRedirectHttpClientBuilder(
            Duration timeout, Consumer<URI> preConnectValidator) {
        JdkHttpClientBuilder delegate = noRedirectHttpClientBuilder(timeout);
        if (preConnectValidator == null) {
            return delegate;
        }
        return new HttpClientBuilder() {
            private Duration connectTimeout = delegate.connectTimeout();
            private Duration readTimeout = delegate.readTimeout();

            @Override
            public Duration connectTimeout() {
                return connectTimeout;
            }

            @Override
            public HttpClientBuilder connectTimeout(Duration timeout) {
                this.connectTimeout = timeout;
                delegate.connectTimeout(timeout);
                return this;
            }

            @Override
            public Duration readTimeout() {
                return readTimeout;
            }

            @Override
            public HttpClientBuilder readTimeout(Duration timeout) {
                this.readTimeout = timeout;
                delegate.readTimeout(timeout);
                return this;
            }

            @Override
            public dev.langchain4j.http.client.HttpClient build() {
                dev.langchain4j.http.client.HttpClient client = delegate.build();
                return new dev.langchain4j.http.client.HttpClient() {
                    @Override
                    public SuccessfulHttpResponse execute(HttpRequest request) {
                        preConnectValidator.accept(URI.create(request.url()));
                        return client.execute(request);
                    }

                    @Override
                    public void execute(
                            HttpRequest request, ServerSentEventParser parser, ServerSentEventListener listener) {
                        preConnectValidator.accept(URI.create(request.url()));
                        client.execute(request, parser, listener);
                    }
                };
            }
        };
    }

    private static JdkHttpClientBuilder noRedirectHttpClientBuilder(Duration timeout) {
        Duration connectTimeout = timeout.compareTo(Duration.ofSeconds(5L)) < 0 ? timeout : Duration.ofSeconds(5L);
        return JdkHttpClient.builder()
                .httpClientBuilder(HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER))
                .connectTimeout(connectTimeout)
                .readTimeout(timeout);
    }

    private static Float getFloat(Map<String, Object> parameters, String key) {
        Object value = parameters.get(key);
        return switch (value) {
            case Float floatValue -> floatValue;
            case Number number -> number.floatValue();
            case null, default -> null;
        };
    }

    private static Double getDouble(Map<String, Object> parameters, String key) {
        Object value = parameters.get(key);
        return switch (value) {
            case Double doubleValue -> doubleValue;
            case Number number -> number.doubleValue();
            case null, default -> null;
        };
    }

    private static Long getLong(Map<String, Object> parameters, String key) {
        Object value = parameters.get(key);
        return switch (value) {
            case Long longValue -> longValue;
            case Number number -> number.longValue();
            case null, default -> null;
        };
    }

    private static Integer getInteger(Map<String, Object> parameters, String key) {
        Object value = parameters.get(key);
        return switch (value) {
            case Integer intValue -> intValue;
            case Number number -> number.intValue();
            case null, default -> null;
        };
    }

    private static String getString(Map<String, Object> parameters, String key) {
        Object value = parameters.get(key);
        if (value instanceof String strValue) {
            return strValue;
        } else if (value != null) {
            return value.toString();
        } else {
            return null;
        }
    }

    private static Boolean getBoolean(Map<String, Object> parameters, String key) {
        Object value = parameters.get(key);
        return switch (value) {
            case Boolean boolValue -> boolValue;
            case Number number -> number.intValue() != 0;
            case String str -> "true".equalsIgnoreCase(str);
            case null, default -> null;
        };
    }
}
