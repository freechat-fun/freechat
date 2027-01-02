package fun.freechat.langchain4j.model.dashscope;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import dev.langchain4j.exception.InvalidDecisionResponseException;
import dev.langchain4j.model.ModelProvider;
import dev.langchain4j.model.decision.DecisionModel;
import dev.langchain4j.model.decision.request.ChoiceQuestion;
import dev.langchain4j.model.decision.request.DecisionInput;
import dev.langchain4j.model.decision.request.DecisionRequest;
import dev.langchain4j.model.decision.request.FieldsInput;
import dev.langchain4j.model.decision.request.Question;
import dev.langchain4j.model.decision.request.ScaleQuestion;
import dev.langchain4j.model.decision.request.TextInput;
import dev.langchain4j.model.decision.request.YesNoQuestion;
import dev.langchain4j.model.decision.response.ChoiceAnswer;
import dev.langchain4j.model.decision.response.DecisionAnswer;
import dev.langchain4j.model.decision.response.DecisionResponse;
import dev.langchain4j.model.decision.response.DecisionResponseMetadata;
import dev.langchain4j.model.decision.response.ScaleAnswer;
import dev.langchain4j.model.decision.response.YesNoAnswer;
import dev.langchain4j.model.output.TokenUsage;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import org.apache.commons.lang3.StringUtils;

/**
 * LangChain4j {@link DecisionModel} adapter for Alibaba Cloud DashScope System-One
 * ({@code /compatible-mode/v1/systemone}).
 *
 * <p>Uses {@link HttpClient} with {@link HttpClient.Redirect#NEVER} and an optional pre-connect
 * URI validator so custom workspace endpoints are strictly protected against SSRF and redirects.
 */
public class DashScopeDecisionModel implements DecisionModel {

    public static final String DEFAULT_MODEL_NAME = "decision-model";
    public static final String DEFAULT_BASE_URL = "https://dashscope.aliyuncs.com/compatible-mode/v1";
    public static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(8L);

    private final String apiKey;
    private final String baseUrl;
    private final String modelName;
    private final Duration timeout;
    private final Map<String, String> customHeaders;
    private final Consumer<URI> preConnectValidator;
    private final HttpClient httpClient;

    private DashScopeDecisionModel(Builder builder) {
        if (StringUtils.isBlank(builder.apiKey)) {
            throw new IllegalArgumentException("DashScope decision model apiKey must not be blank");
        }
        this.apiKey = builder.apiKey.trim();
        this.baseUrl = normalizeBaseUrl(StringUtils.isNotBlank(builder.baseUrl) ? builder.baseUrl : DEFAULT_BASE_URL);
        this.modelName = StringUtils.isNotBlank(builder.modelName) ? builder.modelName.trim() : DEFAULT_MODEL_NAME;
        this.timeout = builder.timeout != null && !builder.timeout.isNegative() && !builder.timeout.isZero()
                ? builder.timeout
                : DEFAULT_TIMEOUT;
        this.customHeaders = builder.customHeaders != null
                ? Collections.unmodifiableMap(new LinkedHashMap<>(builder.customHeaders))
                : Collections.emptyMap();
        this.preConnectValidator = builder.preConnectValidator;
        Duration connectTimeout = builder.connectTimeout != null
                        && !builder.connectTimeout.isNegative()
                        && !builder.connectTimeout.isZero()
                ? builder.connectTimeout
                : (this.timeout.compareTo(Duration.ofSeconds(5L)) < 0 ? this.timeout : Duration.ofSeconds(5L));
        this.httpClient = builder.httpClient != null
                ? builder.httpClient
                : HttpClient.newBuilder()
                        .followRedirects(HttpClient.Redirect.NEVER)
                        .connectTimeout(connectTimeout)
                        .build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public static String normalizeBaseUrl(String rawBaseUrl) {
        String trimmed = StringUtils.trimToEmpty(rawBaseUrl);
        if (trimmed.isEmpty()) {
            return DEFAULT_BASE_URL;
        }
        if (!trimmed.contains("://") && !trimmed.startsWith("/")) {
            trimmed = "https://" + trimmed;
        }
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        String lower = trimmed.toLowerCase(Locale.ROOT);
        if (lower.endsWith("/systemone")) {
            trimmed = trimmed.substring(0, trimmed.length() - "/systemone".length());
        } else if (lower.endsWith("/chat/completions")) {
            trimmed = trimmed.substring(0, trimmed.length() - "/chat/completions".length());
        }
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        try {
            URI parsed = URI.create(trimmed);
            if (parsed.getRawQuery() != null || parsed.getRawFragment() != null) {
                throw new IllegalArgumentException(
                        "DashScope decision model baseUrl must not contain query parameters or fragments");
            }
            String host = parsed.getHost() != null ? parsed.getHost().toLowerCase(Locale.ROOT) : "";
            String path = parsed.getPath();
            boolean isDashScopeHost = host.endsWith(".maas.aliyuncs.com")
                    || host.equals("dashscope.aliyuncs.com")
                    || host.equals("dashscope-intl.aliyuncs.com")
                    || host.equals("dashscope-us.aliyuncs.com");
            if (isDashScopeHost && StringUtils.isBlank(path)) {
                return trimmed + "/compatible-mode/v1";
            }
        } catch (IllegalArgumentException e) {
            if (e.getMessage() != null && e.getMessage().contains("query parameters")) {
                throw e;
            }
            // Let downstream URI validation report exact error
        }
        return trimmed;
    }

    public URI resolveEndpointUri() {
        URI parsed = URI.create(this.baseUrl);
        if (parsed.getRawQuery() != null || parsed.getRawFragment() != null) {
            throw new IllegalArgumentException(
                    "DashScope decision model baseUrl must not contain query parameters or fragments");
        }
        String rawPath = StringUtils.defaultString(parsed.getPath());
        while (rawPath.endsWith("/")) {
            rawPath = rawPath.substring(0, rawPath.length() - 1);
        }
        String fullPath = rawPath + "/systemone";
        try {
            return new URI(parsed.getScheme(), null, parsed.getHost(), parsed.getPort(), fullPath, null, null);
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid DashScope decision endpoint URI: " + this.baseUrl, e);
        }
    }

    @Override
    public String modelName() {
        return this.modelName;
    }

    @Override
    public ModelProvider provider() {
        return ModelProvider.OTHER;
    }

    @Override
    public DecisionResponse doDecide(DecisionRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        URI endpoint = resolveEndpointUri();
        if (preConnectValidator != null) {
            preConnectValidator.accept(endpoint);
        }

        String effectiveModel = StringUtils.isNotBlank(request.modelName())
                ? request.modelName().trim()
                : this.modelName;
        JsonObject payload = buildRequestPayload(request, effectiveModel);

        HttpRequest.Builder reqBuilder = HttpRequest.newBuilder(endpoint)
                .timeout(timeout)
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload.toString(), StandardCharsets.UTF_8));
        for (Map.Entry<String, String> entry : customHeaders.entrySet()) {
            if (StringUtils.isNotBlank(entry.getKey()) && entry.getValue() != null) {
                reqBuilder.header(entry.getKey(), entry.getValue());
            }
        }

        HttpResponse<String> response;
        try {
            response = httpClient.send(reqBuilder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("DashScope decision model request interrupted", e);
        } catch (IOException e) {
            throw new IllegalStateException("DashScope decision model request failed: " + e.getMessage(), e);
        }

        int status = response.statusCode();
        String body = response.body();
        if (status < 200 || status >= 300) {
            String snippet =
                    body != null && body.length() > 300 ? body.substring(0, 300) : StringUtils.defaultString(body);
            throw new IllegalStateException(
                    "DashScope decision model HTTP " + status + (snippet.isEmpty() ? "" : ": " + snippet));
        }

        return parseResponse(body, request, effectiveModel);
    }

    private JsonObject buildRequestPayload(DecisionRequest request, String effectiveModel) {
        JsonObject root = new JsonObject();
        root.addProperty("model", effectiveModel);
        root.add("state", serializeInput(request.input(), request.instructions()));

        JsonObject questionsObj = new JsonObject();
        for (Map.Entry<String, Question> entry : request.questions().entrySet()) {
            String qKey = entry.getKey();
            Question q = entry.getValue();
            questionsObj.add(qKey, serializeQuestion(q));
        }
        root.add("questions", questionsObj);
        return root;
    }

    private JsonElement serializeInput(DecisionInput input, String instructions) {
        if (input instanceof TextInput textInput) {
            String text = textInput.text();
            if (StringUtils.isNotBlank(instructions)) {
                return new JsonPrimitive(instructions.trim() + "\n\n" + text);
            }
            return new JsonPrimitive(text);
        }
        if (input instanceof FieldsInput fieldsInput) {
            JsonObject obj = new JsonObject();
            if (StringUtils.isNotBlank(instructions)) {
                obj.addProperty("_instructions", instructions.trim());
            }
            for (Map.Entry<String, Object> entry : fieldsInput.fields().entrySet()) {
                obj.addProperty(entry.getKey(), String.valueOf(entry.getValue()));
            }
            return obj;
        }
        String fallback = input != null ? input.toString() : "";
        if (StringUtils.isNotBlank(instructions)) {
            return new JsonPrimitive(instructions.trim() + "\n\n" + fallback);
        }
        return new JsonPrimitive(fallback);
    }

    private JsonObject serializeQuestion(Question question) {
        JsonObject obj = new JsonObject();
        if (question instanceof ScaleQuestion sq) {
            obj.addProperty("type", "score");
            obj.addProperty("instructions", sq.text());
            JsonArray criteria = new JsonArray();
            List<String> levels = sq.levels();
            List<String> descs = sq.levelDescriptions();
            for (int i = 0; i < levels.size(); i++) {
                String label = levels.get(i);
                String desc = (descs != null && i < descs.size()) ? descs.get(i) : null;
                if (StringUtils.isNotBlank(desc)) {
                    criteria.add(label + ": " + desc);
                } else {
                    criteria.add(label);
                }
            }
            obj.add("criteria", criteria);
            return obj;
        }
        if (question instanceof YesNoQuestion ynq) {
            obj.addProperty("type", "noul");
            StringBuilder sb = new StringBuilder(ynq.text());
            if (StringUtils.isNotBlank(ynq.yesWhen())) {
                sb.append(" (Yes when: ").append(ynq.yesWhen()).append(")");
            }
            if (StringUtils.isNotBlank(ynq.noWhen())) {
                sb.append(" (No when: ").append(ynq.noWhen()).append(")");
            }
            obj.addProperty("instructions", sb.toString());
            return obj;
        }
        if (question instanceof ChoiceQuestion cq) {
            obj.addProperty("type", "choice");
            obj.addProperty("instructions", cq.text());
            JsonObject criteria = new JsonObject();
            for (Map.Entry<String, String> opt : cq.options().entrySet()) {
                criteria.addProperty(opt.getKey(), StringUtils.defaultIfBlank(opt.getValue(), opt.getKey()));
            }
            obj.add("criteria", criteria);
            return obj;
        }
        throw new IllegalArgumentException(
                "Unsupported decision question type: " + question.getClass().getName());
    }

    private DecisionResponse parseResponse(String body, DecisionRequest request, String effectiveModel) {
        if (StringUtils.isBlank(body)) {
            throw new InvalidDecisionResponseException("DashScope decision model returned empty response body");
        }
        JsonObject root;
        try {
            JsonElement parsed = JsonParser.parseString(body);
            if (!parsed.isJsonObject()) {
                throw new InvalidDecisionResponseException("DashScope decision response is not a JSON object");
            }
            root = parsed.getAsJsonObject();
        } catch (InvalidDecisionResponseException e) {
            throw e;
        } catch (Exception e) {
            throw new InvalidDecisionResponseException("Failed to parse DashScope decision response JSON", e);
        }

        JsonObject answersNode = extractAnswersObject(root);
        if (answersNode == null) {
            throw new InvalidDecisionResponseException("DashScope decision response missing 'answers' object");
        }

        Map<String, DecisionAnswer> answers = new LinkedHashMap<>();
        for (Map.Entry<String, Question> entry : request.questions().entrySet()) {
            String key = entry.getKey();
            Question question = entry.getValue();
            JsonElement rawAnswer = answersNode.get(key);
            if (rawAnswer == null || rawAnswer.isJsonNull()) {
                throw new InvalidDecisionResponseException("Missing answer for decision question: " + key);
            }
            if (question instanceof ScaleQuestion sq) {
                answers.put(key, parseScaleAnswer(key, rawAnswer, sq.levels().size()));
            } else if (question instanceof YesNoQuestion) {
                answers.put(key, parseYesNoAnswer(key, rawAnswer));
            } else if (question instanceof ChoiceQuestion) {
                answers.put(key, parseChoiceAnswer(key, rawAnswer));
            }
        }

        String respModel = root.has("model") && root.get("model").isJsonPrimitive()
                ? root.get("model").getAsString()
                : effectiveModel;
        TokenUsage tokenUsage = parseTokenUsage(root);

        DecisionResponseMetadata.Builder<?> metaBuilder =
                DecisionResponseMetadata.builder().modelName(respModel);
        if (tokenUsage != null) {
            metaBuilder.tokenUsage(tokenUsage);
        }

        return DecisionResponse.builder()
                .answers(answers)
                .metadata(metaBuilder.build())
                .build();
    }

    private JsonObject extractAnswersObject(JsonObject root) {
        if (root.has("answers") && root.get("answers").isJsonObject()) {
            return root.getAsJsonObject("answers");
        }
        if (root.has("output") && root.get("output").isJsonObject()) {
            JsonObject output = root.getAsJsonObject("output");
            if (output.has("answers") && output.get("answers").isJsonObject()) {
                return output.getAsJsonObject("answers");
            }
        }
        return null;
    }

    private ScaleAnswer parseScaleAnswer(String key, JsonElement raw, int expectedLevels) {
        if (raw.isJsonPrimitive() && raw.getAsJsonPrimitive().isNumber()) {
            double score = raw.getAsDouble();
            ensureFinite(score, key);
            return ScaleAnswer.builder().mean(score).build();
        }
        if (!raw.isJsonObject()) {
            throw new InvalidDecisionResponseException("Invalid scale answer type for " + key);
        }
        JsonObject obj = raw.getAsJsonObject();
        Double confidence = extractNullableNumber(obj, "confidence");
        if (confidence != null) {
            confidence = clamp01(confidence);
        }

        List<Double> probs = extractProbabilities(obj, expectedLevels);
        Double mean = extractNullableNumber(obj, "score", "expected_score", "mean", "value", "level", "index");
        if (mean == null && probs != null) {
            double weighted = 0.0;
            for (int i = 0; i < probs.size(); i++) {
                weighted += i * probs.get(i);
            }
            mean = weighted;
        }
        if (mean == null) {
            throw new InvalidDecisionResponseException("Scale answer missing both probabilities and score for " + key);
        }
        ensureFinite(mean, key);

        ScaleAnswer.Builder builder = ScaleAnswer.builder().mean(mean);
        if (probs != null) {
            builder.probabilities(probs);
        }
        if (confidence != null) {
            builder.confidence(confidence);
        }
        return builder.build();
    }

    private YesNoAnswer parseYesNoAnswer(String key, JsonElement raw) {
        if (raw.isJsonPrimitive()) {
            JsonPrimitive prim = raw.getAsJsonPrimitive();
            if (prim.isBoolean()) {
                return YesNoAnswer.from(prim.getAsBoolean() ? 1.0 : 0.0);
            }
            if (prim.isNumber()) {
                double val = prim.getAsDouble();
                ensureFinite(val, key);
                return YesNoAnswer.from(clamp01(val));
            }
        }
        if (raw.isJsonObject()) {
            JsonObject obj = raw.getAsJsonObject();
            for (String field : List.of("noul", "probability", "prob", "score", "true", "value")) {
                JsonElement el = obj.get(field);
                if (el != null && el.isJsonPrimitive()) {
                    JsonPrimitive p = el.getAsJsonPrimitive();
                    if (p.isBoolean()) {
                        return YesNoAnswer.from(p.getAsBoolean() ? 1.0 : 0.0);
                    }
                    if (p.isNumber()) {
                        double val = p.getAsDouble();
                        ensureFinite(val, key);
                        return YesNoAnswer.from(clamp01(val));
                    }
                }
            }
        }
        throw new InvalidDecisionResponseException("Invalid yes/no answer for " + key);
    }

    private ChoiceAnswer parseChoiceAnswer(String key, JsonElement raw) {
        if (raw.isJsonPrimitive() && raw.getAsJsonPrimitive().isString()) {
            return ChoiceAnswer.builder().value(raw.getAsString()).build();
        }
        if (raw.isJsonObject()) {
            JsonObject obj = raw.getAsJsonObject();
            JsonElement choiceEl = obj.get("choice");
            if (choiceEl != null && choiceEl.isJsonPrimitive()) {
                ChoiceAnswer.Builder builder = ChoiceAnswer.builder().value(choiceEl.getAsString());
                Double conf = extractNullableNumber(obj, "confidence");
                if (conf != null) {
                    builder.confidence(clamp01(conf));
                }
                return builder.build();
            }
        }
        throw new InvalidDecisionResponseException("Invalid choice answer for " + key);
    }

    private List<Double> extractProbabilities(JsonObject obj, int expectedLevels) {
        JsonElement probsEl = firstPresent(obj, "probabilities", "probs", "distribution");
        if (probsEl == null || probsEl.isJsonNull()) {
            return null;
        }
        List<Double> rawValues = new ArrayList<>(expectedLevels);
        if (probsEl.isJsonObject()) {
            JsonObject mapObj = probsEl.getAsJsonObject();
            for (int i = 0; i < expectedLevels; i++) {
                JsonElement v = mapObj.get(String.valueOf(i));
                if (v == null || !v.isJsonPrimitive() || !v.getAsJsonPrimitive().isNumber()) {
                    return null;
                }
                double d = v.getAsDouble();
                if (!Double.isFinite(d) || d < 0.0) {
                    return null;
                }
                rawValues.add(d);
            }
        } else if (probsEl.isJsonArray()) {
            JsonArray arr = probsEl.getAsJsonArray();
            if (arr.size() != expectedLevels) {
                return null;
            }
            for (int i = 0; i < expectedLevels; i++) {
                JsonElement v = arr.get(i);
                if (v == null || !v.isJsonPrimitive() || !v.getAsJsonPrimitive().isNumber()) {
                    return null;
                }
                double d = v.getAsDouble();
                if (!Double.isFinite(d) || d < 0.0) {
                    return null;
                }
                rawValues.add(d);
            }
        } else {
            return null;
        }
        double sum = 0.0;
        for (double v : rawValues) {
            sum += v;
        }
        if (sum <= 0.0 || !Double.isFinite(sum)) {
            return null;
        }
        List<Double> normalized = new ArrayList<>(expectedLevels);
        for (double v : rawValues) {
            normalized.add(v / sum);
        }
        return normalized;
    }

    private TokenUsage parseTokenUsage(JsonObject root) {
        JsonObject usage = null;
        if (root.has("usage") && root.get("usage").isJsonObject()) {
            usage = root.getAsJsonObject("usage");
        } else if (root.has("output")
                && root.get("output").isJsonObject()
                && root.getAsJsonObject("output").has("usage")
                && root.getAsJsonObject("output").get("usage").isJsonObject()) {
            usage = root.getAsJsonObject("output").getAsJsonObject("usage");
        }
        if (usage == null) {
            return null;
        }
        Integer input = extractNullableInt(usage, "input_tokens", "prompt_tokens");
        Integer output = extractNullableInt(usage, "output_tokens", "completion_tokens");
        Integer total = extractNullableInt(usage, "total_tokens");
        if (input == null && output == null && total == null) {
            return null;
        }
        return new TokenUsage(input, output, total);
    }

    private static JsonElement firstPresent(JsonObject obj, String... keys) {
        for (String k : keys) {
            if (obj.has(k) && !obj.get(k).isJsonNull()) {
                return obj.get(k);
            }
        }
        return null;
    }

    private static Double extractNullableNumber(JsonObject obj, String... keys) {
        for (String k : keys) {
            JsonElement el = obj.get(k);
            if (el != null && el.isJsonPrimitive() && el.getAsJsonPrimitive().isNumber()) {
                double d = el.getAsDouble();
                if (Double.isFinite(d)) {
                    return d;
                }
            }
        }
        return null;
    }

    private static Integer extractNullableInt(JsonObject obj, String... keys) {
        for (String k : keys) {
            JsonElement el = obj.get(k);
            if (el != null && el.isJsonPrimitive() && el.getAsJsonPrimitive().isNumber()) {
                return el.getAsInt();
            }
        }
        return null;
    }

    private static void ensureFinite(double val, String key) {
        if (!Double.isFinite(val)) {
            throw new InvalidDecisionResponseException("Non-finite numeric value for " + key);
        }
    }

    private static double clamp01(double v) {
        return Math.max(0.0, Math.min(1.0, v));
    }

    public static class Builder {
        private String apiKey;
        private String baseUrl;
        private String modelName = DEFAULT_MODEL_NAME;
        private Duration timeout = DEFAULT_TIMEOUT;
        private Duration connectTimeout;
        private Map<String, String> customHeaders;
        private Consumer<URI> preConnectValidator;
        private HttpClient httpClient;

        public Builder apiKey(String apiKey) {
            this.apiKey = apiKey;
            return this;
        }

        public Builder baseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
            return this;
        }

        public Builder modelName(String modelName) {
            this.modelName = modelName;
            return this;
        }

        public Builder timeout(Duration timeout) {
            this.timeout = timeout;
            return this;
        }

        public Builder connectTimeout(Duration connectTimeout) {
            this.connectTimeout = connectTimeout;
            return this;
        }

        public Builder customHeaders(Map<String, String> customHeaders) {
            this.customHeaders = customHeaders;
            return this;
        }

        public Builder preConnectValidator(Consumer<URI> preConnectValidator) {
            this.preConnectValidator = preConnectValidator;
            return this;
        }

        public Builder httpClient(HttpClient httpClient) {
            this.httpClient = httpClient;
            return this;
        }

        public DashScopeDecisionModel build() {
            return new DashScopeDecisionModel(this);
        }
    }
}
