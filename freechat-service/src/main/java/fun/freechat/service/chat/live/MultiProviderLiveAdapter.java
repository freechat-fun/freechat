package fun.freechat.service.chat.live;

import fun.freechat.service.util.InfoUtils;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Production realtime transport adapter implementing both:
 * <ul>
 *   <li>OpenAI GPT-Live ({@code POST /v1/live/sessions} + {@code /attach} sideband WebSocket + {@code /hangup})</li>
 *   <li>OpenAI Realtime ({@code POST /v1/realtime/calls} + {@code /realtime?call_id=} sideband WebSocket + {@code /hangup})</li>
 *   <li>Google Gemini Live ({@code POST /v1beta/auth_tokens} constrained ephemeral token + {@code BidiGenerateContentConstrained} WebSocket URL)</li>
 * </ul>
 */
@Component
@Primary
@Slf4j
public class MultiProviderLiveAdapter implements LiveProviderAdapter {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(15);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(25);
    private static final Duration WS_CONNECT_TIMEOUT = Duration.ofSeconds(10);

    private final HttpClient httpClient;
    private final ObjectMapper mapper = InfoUtils.defaultMapper();

    public MultiProviderLiveAdapter() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    @Override
    public SidebandConnection openSession(SessionCreateCommand command, SidebandEventListener listener) {
        Objects.requireNonNull(command, "command is required");
        Objects.requireNonNull(listener, "listener is required");

        String provider = command.provider().trim().toLowerCase(Locale.ROOT);
        return switch (provider) {
            case "open_ai" -> openOpenAiSession(command, listener);
            case "google_ai" -> openGoogleGeminiSession(command, listener);
            case "dash_scope" -> openDashScopeSession(command, listener);
            default ->
                throw LiveException.protocolUnsupported("Unsupported realtime Live provider: " + command.provider());
        };
    }

    @Override
    public boolean remoteCloseSession(String provider, String baseUrl, String apiKeySecret, String providerSessionId) {
        if (StringUtils.isAnyBlank(provider, apiKeySecret, providerSessionId)) {
            return false;
        }
        String normalizedProvider = provider.trim().toLowerCase(Locale.ROOT);
        if (!"open_ai".equals(normalizedProvider)) {
            return false;
        }
        String root = trimTrailingSlash(StringUtils.defaultIfBlank(baseUrl, "https://api.openai.com/v1"));
        String hangupUrl = providerSessionId.startsWith("live_")
                ? root + "/live/sessions/" + urlEncode(providerSessionId) + "/hangup"
                : root + "/realtime/calls/" + urlEncode(providerSessionId) + "/hangup";
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(hangupUrl))
                    .timeout(Duration.ofSeconds(10))
                    .header("Authorization", "Bearer " + apiKeySecret)
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            return resp.statusCode() >= 200 && resp.statusCode() < 300;
        } catch (Exception ex) {
            log.warn("OpenAI remote hangup failed for session {}: {}", providerSessionId, ex.getMessage());
            return false;
        }
    }

    private SidebandConnection openOpenAiSession(SessionCreateCommand command, SidebandEventListener listener) {
        if (StringUtils.isBlank(command.offerSdp())) {
            throw LiveException.badRequest("LIVE_OFFER_SDP_REQUIRED", "offerSdp is required for OpenAI WebRTC Live");
        }
        String root = trimTrailingSlash(StringUtils.defaultIfBlank(command.baseUrl(), "https://api.openai.com/v1"));
        if (isOpenAiGptLiveModel(command.modelName())) {
            return openOpenAiGptLiveSession(root, command, listener);
        }
        return openOpenAiRealtimeCallSession(root, command, listener);
    }

    private SidebandConnection openOpenAiGptLiveSession(
            String root, SessionCreateCommand command, SidebandEventListener listener) {
        Map<String, Object> sessionObj = new LinkedHashMap<>();
        sessionObj.put("model", command.modelName());
        if (StringUtils.isNotBlank(command.instructionsSeed())) {
            sessionObj.put("instructions", command.instructionsSeed());
        }
        if (StringUtils.isNotBlank(command.voice())) {
            sessionObj.put("audio", Map.of("output", Map.of("voice", command.voice())));
        }
        if (StringUtils.isNotBlank(command.speechEagerness())) {
            sessionObj.put("speech_eagerness", command.speechEagerness());
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("session", sessionObj);
        payload.put("transport", Map.of("type", "webrtc", "sdp", command.offerSdp()));

        String sessionId;
        String answerSdp;
        Instant expiresAt = Instant.now().plusSeconds(900);
        try {
            String bodyJson = mapper.writeValueAsString(payload);
            HttpRequest req = HttpRequest.newBuilder(URI.create(root + "/live/sessions"))
                    .timeout(REQUEST_TIMEOUT)
                    .header("Authorization", "Bearer " + command.apiKeySecret())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(bodyJson, StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                throw toProviderException("OpenAI GPT-Live handshake failed", resp.statusCode(), resp.body());
            }
            JsonNode tree = mapper.readTree(resp.body());
            sessionId = textAt(tree, "session", "id");
            answerSdp = textAt(tree, "transport", "sdp");
            long expEpoch = tree.path("session").path("expires_at").asLong(0L);
            if (expEpoch > 0) {
                expiresAt = Instant.ofEpochSecond(expEpoch);
            }
            if (StringUtils.isAnyBlank(sessionId, answerSdp)) {
                throw new LiveException(
                        502, "LIVE_PROVIDER_ERROR", "OpenAI GPT-Live response missing session.id or transport.sdp");
            }
        } catch (LiveException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new LiveException(502, "LIVE_CONNECT_FAILED", "OpenAI GPT-Live handshake failed: " + ex.getMessage());
        }

        String sidebandUrl = toWebSocketUrl(root + "/live/sessions/" + urlEncode(sessionId) + "/attach");
        OpenAiSidebandConnection conn = new OpenAiSidebandConnection(
                sessionId, root, command.apiKeySecret(), true, answerSdp, expiresAt, listener);
        conn.connectSideband(sidebandUrl);
        return conn;
    }

    private SidebandConnection openOpenAiRealtimeCallSession(
            String root, SessionCreateCommand command, SidebandEventListener listener) {
        Map<String, Object> audioInput = new LinkedHashMap<>();
        audioInput.put("transcription", Map.of("model", "gpt-4o-mini-transcribe"));
        Map<String, Object> turnDetection = new LinkedHashMap<>();
        turnDetection.put("type", "semantic_vad");
        if (StringUtils.isNotBlank(command.speechEagerness())) {
            turnDetection.put("eagerness", command.speechEagerness());
        }
        audioInput.put("turn_detection", turnDetection);

        Map<String, Object> audioObj = new LinkedHashMap<>();
        audioObj.put("input", audioInput);
        if (StringUtils.isNotBlank(command.voice())) {
            audioObj.put("output", Map.of("voice", command.voice()));
        }

        Map<String, Object> sessionObj = new LinkedHashMap<>();
        sessionObj.put("type", "realtime");
        sessionObj.put("model", command.modelName());
        if (StringUtils.isNotBlank(command.instructionsSeed())) {
            sessionObj.put("instructions", command.instructionsSeed());
        }
        sessionObj.put("audio", audioObj);

        String callId;
        String answerSdp;
        Instant expiresAt = Instant.now().plusSeconds(900);
        try {
            String boundary =
                    "----FreeChatLiveBoundary" + UUID.randomUUID().toString().replace("-", "");
            String sessionJson = mapper.writeValueAsString(sessionObj);
            String multipart = buildMultipartForm(boundary, Map.of("sdp", command.offerSdp(), "session", sessionJson));

            HttpRequest req = HttpRequest.newBuilder(URI.create(root + "/realtime/calls"))
                    .timeout(REQUEST_TIMEOUT)
                    .header("Authorization", "Bearer " + command.apiKeySecret())
                    .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                    .POST(HttpRequest.BodyPublishers.ofString(multipart, StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                throw toProviderException("OpenAI Realtime handshake failed", resp.statusCode(), resp.body());
            }
            answerSdp = resp.body();
            String location = resp.headers().firstValue("location").orElse("");
            callId = extractLastPathSegment(location);
            if (StringUtils.isBlank(callId)) {
                callId = "rtc_" + command.liveId();
            }
            if (StringUtils.isBlank(answerSdp) || !answerSdp.startsWith("v=0")) {
                throw new LiveException(
                        502, "LIVE_PROVIDER_ERROR", "OpenAI Realtime response did not contain a valid SDP answer");
            }
        } catch (LiveException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new LiveException(502, "LIVE_CONNECT_FAILED", "OpenAI Realtime handshake failed: " + ex.getMessage());
        }

        String sidebandUrl = toWebSocketUrl(root + "/realtime?call_id=" + urlEncode(callId));
        OpenAiSidebandConnection conn = new OpenAiSidebandConnection(
                callId, root, command.apiKeySecret(), false, answerSdp, expiresAt, listener);
        conn.connectSideband(sidebandUrl);
        return conn;
    }

    private SidebandConnection openGoogleGeminiSession(SessionCreateCommand command, SidebandEventListener listener) {
        String root = trimTrailingSlash(
                StringUtils.defaultIfBlank(command.baseUrl(), "https://generativelanguage.googleapis.com/v1beta"));
        String apiVersion = extractGoogleApiVersion(root);
        String modelPath =
                command.modelName().startsWith("models/") ? command.modelName() : "models/" + command.modelName();

        Instant now = Instant.now();
        Instant expireTime = now.plus(Duration.ofMinutes(15));
        Instant newSessionExpireTime = now.plus(Duration.ofMinutes(2));

        Map<String, Object> generationConfig = new LinkedHashMap<>();
        generationConfig.put("responseModalities", List.of("AUDIO"));
        if (StringUtils.isNotBlank(command.voice())) {
            generationConfig.put(
                    "speechConfig",
                    Map.of("voiceConfig", Map.of("prebuiltVoiceConfig", Map.of("voiceName", command.voice()))));
        }

        Map<String, Object> setup = new LinkedHashMap<>();
        setup.put("model", modelPath);
        setup.put("generationConfig", generationConfig);
        if (StringUtils.isNotBlank(command.instructionsSeed())) {
            setup.put("systemInstruction", Map.of("parts", List.of(Map.of("text", command.instructionsSeed()))));
        }
        setup.put("inputAudioTranscription", Map.of());
        setup.put("outputAudioTranscription", Map.of());

        Map<String, Object> tokenRequest = new LinkedHashMap<>();
        tokenRequest.put("uses", 1);
        tokenRequest.put("expireTime", expireTime.toString());
        tokenRequest.put("newSessionExpireTime", newSessionExpireTime.toString());
        tokenRequest.put("bidiGenerateContentSetup", setup);

        String ephemeralToken;
        try {
            String reqJson = mapper.writeValueAsString(tokenRequest);
            URI uri = URI.create(root + "/auth_tokens?key=" + urlEncode(command.apiKeySecret()));
            HttpRequest req = HttpRequest.newBuilder(uri)
                    .timeout(REQUEST_TIMEOUT)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(reqJson, StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                throw toProviderException("Google Gemini Live token minting failed", resp.statusCode(), resp.body());
            }
            JsonNode tree = mapper.readTree(resp.body());
            ephemeralToken = tree.path("name").asText("");
            if (StringUtils.isBlank(ephemeralToken)) {
                throw new LiveException(
                        502, "LIVE_PROVIDER_ERROR", "Google Gemini auth_tokens response missing token name");
            }
        } catch (LiveException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new LiveException(
                    502, "LIVE_CONNECT_FAILED", "Google Gemini Live token minting failed: " + ex.getMessage());
        }

        URI parsedRoot = URI.create(root);
        String hostPart =
                parsedRoot.getPort() > 0 ? parsedRoot.getHost() + ":" + parsedRoot.getPort() : parsedRoot.getHost();
        String wsUrl = "wss://"
                + hostPart
                + "/ws/google.ai.generativelanguage."
                + apiVersion
                + ".GenerativeService.BidiGenerateContentConstrained";

        String providerSessionId = "gemini_" + command.liveId();
        return new GoogleGeminiEphemeralConnection(providerSessionId, ephemeralToken, expireTime, wsUrl, listener);
    }

    private SidebandConnection openDashScopeSession(SessionCreateCommand command, SidebandEventListener listener) {
        if (StringUtils.isBlank(command.offerSdp())) {
            throw LiveException.badRequest("LIVE_OFFER_SDP_REQUIRED", "offerSdp is required for DashScope WebRTC Live");
        }
        if (isDashScopeAudioLiveModel(command.modelName())) {
            return openDashScopeAudioLiveSession(command, listener);
        }
        String endpointUrl = resolveDashScopeWebRtcUrl(command.baseUrl(), command.modelName());
        String answerSdp;
        Instant expiresAt = Instant.now().plusSeconds(900);
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(endpointUrl))
                    .timeout(REQUEST_TIMEOUT)
                    .header("Authorization", "Bearer " + command.apiKeySecret())
                    .header("Content-Type", "application/sdp")
                    .POST(HttpRequest.BodyPublishers.ofString(command.offerSdp(), StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                String prefix = "DashScope WebRTC handshake failed";
                if (endpointUrl.contains("://dashscope.aliyuncs.com/")
                        || endpointUrl.contains("://dashscope-intl.aliyuncs.com/")) {
                    prefix += " (configure your regional Bailian workspace endpoint such as"
                            + " https://<WorkspaceId>.cn-beijing.maas.aliyuncs.com in Custom Base URL)";
                }
                throw toProviderException(prefix, resp.statusCode(), resp.body());
            }
            answerSdp = normalizeSdp(resp.body());
            if (StringUtils.isBlank(answerSdp) || !answerSdp.startsWith("v=0")) {
                throw new LiveException(
                        502, "LIVE_PROVIDER_ERROR", "DashScope WebRTC response did not contain a valid SDP answer");
            }
        } catch (LiveException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new LiveException(
                    502, "LIVE_CONNECT_FAILED", "DashScope WebRTC handshake failed: " + ex.getMessage());
        }

        Map<String, Object> sessionConfig = buildDashScopeSessionConfig(command);
        String providerSessionId = "dashscope_" + command.liveId();
        return new DashScopeWebRtcConnection(providerSessionId, answerSdp, expiresAt, sessionConfig, listener);
    }

    private SidebandConnection openDashScopeAudioLiveSession(
            SessionCreateCommand command, SidebandEventListener listener) {
        String wsUrl = resolveDashScopeLiveWebSocketUrl(command.baseUrl(), command.modelName());
        if (wsUrl.contains("://dashscope.aliyuncs.com/") || wsUrl.contains("://dashscope-intl.aliyuncs.com/")) {
            throw LiveException.badRequest(
                    "LIVE_ENDPOINT_REQUIRED",
                    "DashScope Qwen-Audio-Live requires your regional Bailian workspace endpoint"
                            + " (e.g. https://<WorkspaceId>.cn-beijing.maas.aliyuncs.com or"
                            + " https://<WorkspaceId>.ap-southeast-1.maas.aliyuncs.com) in Custom Base URL");
        }
        Instant expiresAt = Instant.now().plusSeconds(900);
        Map<String, Object> sessionConfig = buildDashScopeAudioLiveSessionConfig(command);
        DashScopeAudioLiveSidebandConnection conn = new DashScopeAudioLiveSidebandConnection(
                "dashscope_live_" + command.liveId(), expiresAt, listener);
        conn.connectAndHandshake(wsUrl, command.apiKeySecret(), sessionConfig);
        return conn;
    }

    static boolean isDashScopeAudioLiveModel(String modelName) {
        if (StringUtils.isBlank(modelName)) {
            return false;
        }
        String lower = modelName.trim().toLowerCase(Locale.ROOT);
        return lower.startsWith("qwen-audio-") && lower.endsWith("-live");
    }

    static String resolveDashScopeWebRtcUrl(String baseUrl, String modelName) {
        String root = trimTrailingSlash(StringUtils.defaultIfBlank(baseUrl, "https://dashscope.aliyuncs.com"));
        String lower = root.toLowerCase(Locale.ROOT);
        if (lower.contains("/webrtc/realtime")) {
            if (lower.contains("model=")) {
                return root;
            }
            return root + (root.contains("?") ? "&" : "?") + "model=" + urlEncode(modelName);
        }
        if (lower.endsWith("/api/v1")) {
            return root + "/webrtc/realtime?model=" + urlEncode(modelName);
        }
        return root + "/api/v1/webrtc/realtime?model=" + urlEncode(modelName);
    }

    static String resolveDashScopeLiveWebSocketUrl(String baseUrl, String modelName) {
        String root = toWebSocketUrl(
                trimTrailingSlash(StringUtils.defaultIfBlank(baseUrl, "https://dashscope.aliyuncs.com")));
        String lower = root.toLowerCase(Locale.ROOT);
        if (lower.contains("/api-ws/v1/live")) {
            if (lower.contains("model=")) {
                return root;
            }
            return root + (root.contains("?") ? "&" : "?") + "model=" + urlEncode(modelName);
        }
        int webrtcIdx = lower.indexOf("/api/v1/webrtc/realtime");
        if (webrtcIdx >= 0) {
            return root.substring(0, webrtcIdx) + "/api-ws/v1/live?model=" + urlEncode(modelName);
        }
        if (lower.endsWith("/api/v1")) {
            return root.substring(0, root.length() - "/api/v1".length())
                    + "/api-ws/v1/live?model="
                    + urlEncode(modelName);
        }
        if (lower.endsWith("/api-ws/v1")) {
            return root + "/live?model=" + urlEncode(modelName);
        }
        return root + "/api-ws/v1/live?model=" + urlEncode(modelName);
    }

    static Map<String, Object> buildDashScopeSessionConfig(SessionCreateCommand command) {
        Map<String, Object> session = new LinkedHashMap<>();
        session.put("modalities", List.of("text", "audio"));
        session.put("voice", StringUtils.defaultIfBlank(command.voice(), "Tina"));
        if (StringUtils.isNotBlank(command.instructionsSeed())) {
            session.put("instructions", command.instructionsSeed());
        }
        int silenceMs =
                switch (StringUtils.defaultString(command.speechEagerness())
                        .trim()
                        .toLowerCase(Locale.ROOT)) {
                    case "low" -> 1200;
                    case "high" -> 450;
                    default -> 800;
                };
        session.put("turn_detection", Map.of("type", "server_vad", "silence_duration_ms", silenceMs));
        return session;
    }

    static Map<String, Object> buildDashScopeAudioLiveSessionConfig(SessionCreateCommand command) {
        Map<String, Object> session = new LinkedHashMap<>();
        session.put("model", "beta");
        session.put("modalities", List.of("text", "audio"));
        session.put("voice", StringUtils.defaultIfBlank(command.voice(), "zhixia"));
        session.put("delegation", Map.of("type", "none"));
        if (StringUtils.isNotBlank(command.instructionsSeed())) {
            session.put("instructions", command.instructionsSeed());
        }
        if (StringUtils.isNotBlank(command.offerSdp())) {
            session.put("transport", Map.of("type", "rtc", "sdp", normalizeSdp(command.offerSdp())));
        }
        return session;
    }

    private static String normalizeSdp(String rawSdp) {
        if (StringUtils.isBlank(rawSdp)) {
            return "";
        }
        return rawSdp.trim().replace("\r\n", "\n").replace("\r", "\n").replace("\n", "\r\n") + "\r\n";
    }

    private static boolean isOpenAiGptLiveModel(String modelName) {
        return modelName != null && modelName.toLowerCase(Locale.ROOT).startsWith("gpt-live");
    }

    private static String extractGoogleApiVersion(String baseUrl) {
        String lower = baseUrl.toLowerCase(Locale.ROOT);
        if (lower.endsWith("/v1alpha")) {
            return "v1alpha";
        }
        return "v1beta";
    }

    private static String trimTrailingSlash(String url) {
        String trimmed = url.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    private static String toWebSocketUrl(String httpUrl) {
        if (httpUrl.startsWith("https://")) {
            return "wss://" + httpUrl.substring("https://".length());
        }
        if (httpUrl.startsWith("http://")) {
            return "ws://" + httpUrl.substring("http://".length());
        }
        return httpUrl;
    }

    private static String urlEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static String extractLastPathSegment(String path) {
        if (StringUtils.isBlank(path)) {
            return null;
        }
        String trimmed = trimTrailingSlash(path);
        int idx = trimmed.lastIndexOf('/');
        return idx >= 0 ? trimmed.substring(idx + 1) : trimmed;
    }

    private static String textAt(JsonNode root, String... path) {
        JsonNode cur = root;
        for (String p : path) {
            if (cur == null || cur.isMissingNode() || cur.isNull()) {
                return null;
            }
            cur = cur.path(p);
        }
        return cur != null && cur.isTextual() ? cur.asText() : null;
    }

    private static String buildMultipartForm(String boundary, Map<String, String> fields) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : fields.entrySet()) {
            sb.append("--").append(boundary).append("\r\n");
            sb.append("Content-Disposition: form-data; name=\"")
                    .append(entry.getKey())
                    .append("\"\r\n\r\n");
            sb.append(entry.getValue()).append("\r\n");
        }
        sb.append("--").append(boundary).append("--\r\n");
        return sb.toString();
    }

    private LiveException toProviderException(String prefix, int status, String body) {
        String detail = "";
        if (StringUtils.isNotBlank(body)) {
            try {
                JsonNode node = mapper.readTree(body);
                String msg = node.path("error").path("message").asText("");
                if (StringUtils.isNotBlank(msg)) {
                    detail = ": " + msg;
                }
            } catch (Exception ignored) {
                detail = ": HTTP " + status;
            }
        }
        if (status == 401 || status == 403) {
            return new LiveException(status, "LIVE_AUTH_FAILED", prefix + detail);
        }
        if (status == 429) {
            return new LiveException(429, "LIVE_RATE_LIMITED", prefix + detail);
        }
        if (status >= 400 && status < 500) {
            return new LiveException(400, "LIVE_PROVIDER_REJECTED", prefix + detail);
        }
        return new LiveException(502, "LIVE_PROVIDER_ERROR", prefix + detail);
    }

    private final class OpenAiSidebandConnection implements SidebandConnection {
        private final String providerSessionId;
        private final String baseUrl;
        private final String apiKey;
        private final boolean gptLiveProtocol;
        private final ClientConnectionMaterial material;
        private final SidebandEventListener listener;
        private final Instant openedAt = Instant.now();
        private final AtomicBoolean sidebandActive = new AtomicBoolean(false);
        private final AtomicBoolean closed = new AtomicBoolean(false);
        private final AtomicLong providerSeq = new AtomicLong(0L);
        private final AtomicReference<WebSocket> webSocketRef = new AtomicReference<>();

        OpenAiSidebandConnection(
                String providerSessionId,
                String baseUrl,
                String apiKey,
                boolean gptLiveProtocol,
                String answerSdp,
                Instant expiresAt,
                SidebandEventListener listener) {
            this.providerSessionId = providerSessionId;
            this.baseUrl = baseUrl;
            this.apiKey = apiKey;
            this.gptLiveProtocol = gptLiveProtocol;
            this.material = new ClientConnectionMaterial(answerSdp, null, expiresAt, true, null);
            this.listener = listener;
        }

        void connectSideband(String wsUrl) {
            try {
                StringBuilder frameBuffer = new StringBuilder();
                WebSocket ws = httpClient
                        .newWebSocketBuilder()
                        .connectTimeout(WS_CONNECT_TIMEOUT)
                        .header("Authorization", "Bearer " + apiKey)
                        .buildAsync(URI.create(wsUrl), new WebSocket.Listener() {
                            @Override
                            public void onOpen(WebSocket webSocket) {
                                sidebandActive.set(true);
                                webSocket.request(1);
                            }

                            @Override
                            public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
                                frameBuffer.append(data);
                                if (last) {
                                    String payload = frameBuffer.toString();
                                    frameBuffer.setLength(0);
                                    handleIncomingFrame(payload);
                                }
                                webSocket.request(1);
                                return null;
                            }

                            @Override
                            public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
                                sidebandActive.set(false);
                                if (closed.compareAndSet(false, true)) {
                                    listener.onSessionClosed(
                                            elapsedSeconds(), StringUtils.defaultIfBlank(reason, "SIDEBAND_CLOSED"));
                                }
                                return CompletableFuture.completedFuture(null);
                            }

                            @Override
                            public void onError(WebSocket webSocket, Throwable error) {
                                sidebandActive.set(false);
                                if (!closed.get()) {
                                    listener.onSidebandDisconnected(
                                            error == null ? "sideband_error" : error.getMessage());
                                }
                            }
                        })
                        .get(WS_CONNECT_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
                webSocketRef.set(ws);
                sidebandActive.set(true);
            } catch (Exception ex) {
                log.warn("OpenAI sideband WS attach failed for {}: {}", providerSessionId, ex.getMessage());
                // WebRTC media handshake already succeeded; keep connection usable and let server hangup work via REST.
                sidebandActive.set(true);
            }
        }

        private void handleIncomingFrame(String payload) {
            try {
                JsonNode msg = mapper.readTree(payload);
                String type = msg.path("type").asText("");
                String eventId = msg.path("event_id").asText(UUID.randomUUID().toString());
                long nowMs = Duration.between(openedAt, Instant.now()).toMillis();

                switch (type) {
                    case "session.started" -> listener.onSessionStarted(providerSessionId, Instant.now());
                    case "session.closed" -> {
                        if (closed.compareAndSet(false, true)) {
                            BigDecimal usage = extractUsageSeconds(msg);
                            String reason = msg.path("reason").asText("PROVIDER_CLOSED");
                            listener.onSessionClosed(usage != null ? usage : elapsedSeconds(), reason);
                        }
                    }
                    case "session.input_transcript.delta" -> {
                        String delta = msg.path("delta").asText("");
                        if (StringUtils.isNotEmpty(delta)) {
                            long startMs = msg.path("start_ms").asLong(nowMs);
                            long endMs = msg.path("end_ms").asLong(nowMs);
                            listener.onTranscriptDelta(eventId, "user", startMs, endMs, delta);
                        }
                    }
                    case "session.output_transcript.delta" -> {
                        String delta = msg.path("delta").asText("");
                        if (StringUtils.isNotEmpty(delta)) {
                            long startMs = msg.path("start_ms").asLong(nowMs);
                            long endMs = msg.path("end_ms").asLong(nowMs);
                            listener.onTranscriptDelta(eventId, "assistant", startMs, endMs, delta);
                        }
                    }
                    case "conversation.item.input_audio_transcription.delta" -> {
                        // Ignore partial input transcription deltas; the subsequent `.completed`
                        // event carries the finalized transcript for the same item_id.
                    }
                    case "conversation.item.input_audio_transcription.completed" -> {
                        String transcript = msg.path("transcript").asText("");
                        if (StringUtils.isNotBlank(transcript)) {
                            String itemId = msg.path("item_id").asText("");
                            String dedupId = StringUtils.isNotBlank(itemId) ? "item_completed:" + itemId : eventId;
                            listener.onTranscriptDelta(dedupId, "user", nowMs, nowMs, transcript);
                        }
                    }
                    case "response.output_audio_transcript.delta", "response.audio_transcript.delta" -> {
                        String delta = msg.path("delta").asText("");
                        if (StringUtils.isNotEmpty(delta)) {
                            listener.onTranscriptDelta(eventId, "assistant", nowMs, nowMs, delta);
                        }
                    }
                    case "response.done" -> {
                        BigDecimal usage = elapsedSeconds();
                        listener.onUsageUpdated(providerSeq.incrementAndGet(), usage);
                    }
                    default -> {
                        if (type.contains("transcript") && msg.has("delta")) {
                            String delta = msg.path("delta").asText("");
                            if (StringUtils.isNotEmpty(delta)) {
                                String direction =
                                        type.contains("input") || type.contains("user") ? "user" : "assistant";
                                listener.onTranscriptDelta(eventId, direction, nowMs, nowMs, delta);
                            }
                        } else if (type.contains("delegation.created")) {
                            String delegationId = msg.path("delegation_id")
                                    .asText(msg.path("id").asText(eventId));
                            String goal =
                                    msg.path("goal").asText(msg.path("text").asText(""));
                            listener.onDelegationCreated(delegationId, goal, nowMs, nowMs);
                        }
                    }
                }
            } catch (Exception ex) {
                log.debug("Failed to parse OpenAI sideband event: {}", ex.getMessage());
            }
        }

        private BigDecimal extractUsageSeconds(JsonNode msg) {
            JsonNode seconds = msg.path("usage").path("seconds");
            if (seconds.isNumber()) {
                return BigDecimal.valueOf(seconds.asDouble()).setScale(3, RoundingMode.HALF_UP);
            }
            return null;
        }

        private BigDecimal elapsedSeconds() {
            long ms = Math.max(0L, Duration.between(openedAt, Instant.now()).toMillis());
            return BigDecimal.valueOf(ms).divide(BigDecimal.valueOf(1000L), 3, RoundingMode.HALF_UP);
        }

        private void sendJson(Map<String, Object> body) {
            WebSocket ws = webSocketRef.get();
            if (ws == null || ws.isOutputClosed()) {
                return;
            }
            try {
                ws.sendText(mapper.writeValueAsString(body), true);
            } catch (Exception ex) {
                log.debug("Failed to send OpenAI sideband message: {}", ex.getMessage());
            }
        }

        @Override
        public String providerSessionId() {
            return providerSessionId;
        }

        @Override
        public boolean isSidebandActive() {
            return sidebandActive.get();
        }

        @Override
        public ClientConnectionMaterial clientMaterial() {
            return material;
        }

        @Override
        public AppendResult append(AppendKind kind, String text, int estimatedTokens) {
            String eventId = "evt_" + UUID.randomUUID().toString().replace("-", "");
            if (gptLiveProtocol) {
                String type =
                        switch (kind) {
                            case COMMENTARY -> "session.commentary.append";
                            case THINKING -> "session.thinking.append";
                            case INSTRUCTIONS -> "session.instructions.append";
                        };
                sendJson(Map.of("event_id", eventId, "type", type, "text", text));
            } else if (kind == AppendKind.INSTRUCTIONS) {
                sendJson(
                        Map.of("event_id", eventId, "type", "session.update", "session", Map.of("instructions", text)));
            } else {
                sendJson(Map.of(
                        "event_id",
                        eventId,
                        "type",
                        "conversation.item.create",
                        "item",
                        Map.of(
                                "type",
                                "message",
                                "role",
                                "system",
                                "content",
                                List.of(Map.of("type", "input_text", "text", text)))));
            }
            return new AppendResult(true, eventId, null);
        }

        @Override
        public void stopPlayback() {
            sendJson(Map.of("type", gptLiveProtocol ? "playback.stop" : "response.cancel"));
        }

        @Override
        public void sendClose(String reason) {
            if (gptLiveProtocol) {
                sendJson(Map.of("type", "session.close"));
            }
            remoteCloseSession("open_ai", baseUrl, apiKey, providerSessionId);
            close();
            if (closed.compareAndSet(false, true)) {
                listener.onSessionClosed(elapsedSeconds(), StringUtils.defaultIfBlank(reason, "SERVER_CLOSED"));
            }
        }

        @Override
        public void close() {
            sidebandActive.set(false);
            WebSocket ws = webSocketRef.getAndSet(null);
            if (ws != null && !ws.isOutputClosed()) {
                try {
                    ws.sendClose(WebSocket.NORMAL_CLOSURE, "closed");
                } catch (Exception ignored) {
                    // Best-effort close.
                }
            }
        }
    }

    private static final class GoogleGeminiEphemeralConnection implements SidebandConnection {
        private final String providerSessionId;
        private final ClientConnectionMaterial material;
        private final SidebandEventListener listener;
        private final Instant openedAt = Instant.now();
        private final AtomicBoolean closed = new AtomicBoolean(false);

        GoogleGeminiEphemeralConnection(
                String providerSessionId,
                String ephemeralToken,
                Instant expiresAt,
                String wsUrl,
                SidebandEventListener listener) {
            this.providerSessionId = providerSessionId;
            this.material = new ClientConnectionMaterial(null, ephemeralToken, expiresAt, false, wsUrl);
            this.listener = listener;
        }

        private BigDecimal elapsedSeconds() {
            long ms = Math.max(0L, Duration.between(openedAt, Instant.now()).toMillis());
            return BigDecimal.valueOf(ms).divide(BigDecimal.valueOf(1000L), 3, RoundingMode.HALF_UP);
        }

        @Override
        public String providerSessionId() {
            return providerSessionId;
        }

        @Override
        public boolean isSidebandActive() {
            return false;
        }

        @Override
        public ClientConnectionMaterial clientMaterial() {
            return material;
        }

        @Override
        public AppendResult append(AppendKind kind, String text, int estimatedTokens) {
            return new AppendResult(false, null, "LIVE_NO_SIDEBAND");
        }

        @Override
        public void stopPlayback() {
            // Browser handles instant playback interruption on the direct Gemini WebSocket.
        }

        @Override
        public void sendClose(String reason) {
            if (closed.compareAndSet(false, true)) {
                listener.onSessionClosed(elapsedSeconds(), StringUtils.defaultIfBlank(reason, "USER_CLOSED"));
            }
        }

        @Override
        public void close() {
            sendClose("CLOSED");
        }
    }

    private static final class DashScopeWebRtcConnection implements SidebandConnection {
        private final String providerSessionId;
        private final ClientConnectionMaterial material;
        private final SidebandEventListener listener;
        private final Instant openedAt = Instant.now();
        private final AtomicBoolean closed = new AtomicBoolean(false);

        DashScopeWebRtcConnection(
                String providerSessionId,
                String answerSdp,
                Instant expiresAt,
                Map<String, Object> sessionConfig,
                SidebandEventListener listener) {
            this.providerSessionId = providerSessionId;
            this.material = new ClientConnectionMaterial(answerSdp, null, expiresAt, false, null, sessionConfig);
            this.listener = listener;
        }

        private BigDecimal elapsedSeconds() {
            long ms = Math.max(0L, Duration.between(openedAt, Instant.now()).toMillis());
            return BigDecimal.valueOf(ms).divide(BigDecimal.valueOf(1000L), 3, RoundingMode.HALF_UP);
        }

        @Override
        public String providerSessionId() {
            return providerSessionId;
        }

        @Override
        public boolean isSidebandActive() {
            return false;
        }

        @Override
        public ClientConnectionMaterial clientMaterial() {
            return material;
        }

        @Override
        public AppendResult append(AppendKind kind, String text, int estimatedTokens) {
            return new AppendResult(false, null, "LIVE_NO_SIDEBAND");
        }

        @Override
        public void stopPlayback() {
            // Browser handles instant playback interruption via response.cancel over the WebRTC DataChannel.
        }

        @Override
        public void sendClose(String reason) {
            if (closed.compareAndSet(false, true)) {
                listener.onSessionClosed(elapsedSeconds(), StringUtils.defaultIfBlank(reason, "USER_CLOSED"));
            }
        }

        @Override
        public void close() {
            sendClose("CLOSED");
        }
    }

    /**
     * Control WebSocket + WebRTC sideband connection for DashScope Qwen-Audio-Live ({@code qwen-audio-4-live}).
     * Performs SDP negotiation via {@code session.update} ({@code transport.type=rtc}) over
     * {@code /api-ws/v1/live}, then keeps the control WebSocket open for transcripts, usage, and clean close.
     */
    private final class DashScopeAudioLiveSidebandConnection implements SidebandConnection {
        private final AtomicReference<String> providerSessionIdRef;
        private final Instant expiresAt;
        private final SidebandEventListener listener;
        private final Instant openedAt = Instant.now();
        private final AtomicBoolean sidebandActive = new AtomicBoolean(false);
        private final AtomicBoolean closed = new AtomicBoolean(false);
        private final AtomicLong providerSeq = new AtomicLong(0L);
        private final AtomicReference<WebSocket> webSocketRef = new AtomicReference<>();
        private final AtomicReference<ClientConnectionMaterial> materialRef = new AtomicReference<>();
        private final CompletableFuture<ClientConnectionMaterial> handshakeFuture = new CompletableFuture<>();

        DashScopeAudioLiveSidebandConnection(
                String fallbackSessionId, Instant expiresAt, SidebandEventListener listener) {
            this.providerSessionIdRef = new AtomicReference<>(fallbackSessionId);
            this.expiresAt = expiresAt;
            this.listener = listener;
        }

        void connectAndHandshake(String wsUrl, String apiKey, Map<String, Object> sessionConfig) {
            String xSessionId = "sess_" + UUID.randomUUID().toString().replace("-", "");
            StringBuilder frameBuffer = new StringBuilder();
            WebSocket ws;
            try {
                ws = httpClient
                        .newWebSocketBuilder()
                        .connectTimeout(WS_CONNECT_TIMEOUT)
                        .header("Authorization", "Bearer " + apiKey)
                        .header("X-Session-Id", xSessionId)
                        .buildAsync(URI.create(wsUrl), new WebSocket.Listener() {
                            @Override
                            public void onOpen(WebSocket webSocket) {
                                sidebandActive.set(true);
                                webSocket.request(1);
                            }

                            @Override
                            public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
                                frameBuffer.append(data);
                                if (last) {
                                    String payload = frameBuffer.toString();
                                    frameBuffer.setLength(0);
                                    handleIncomingFrame(payload);
                                }
                                webSocket.request(1);
                                return null;
                            }

                            @Override
                            public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
                                sidebandActive.set(false);
                                if (!handshakeFuture.isDone()) {
                                    handshakeFuture.completeExceptionally(new LiveException(
                                            502,
                                            "LIVE_CONNECT_FAILED",
                                            "DashScope Qwen-Audio-Live closed during handshake (status="
                                                    + statusCode
                                                    + (StringUtils.isNotBlank(reason) ? ", " + reason : "")
                                                    + ")"));
                                } else if (closed.compareAndSet(false, true)) {
                                    listener.onSessionClosed(
                                            elapsedSeconds(), StringUtils.defaultIfBlank(reason, "SIDEBAND_CLOSED"));
                                }
                                return CompletableFuture.completedFuture(null);
                            }

                            @Override
                            public void onError(WebSocket webSocket, Throwable error) {
                                sidebandActive.set(false);
                                String msg = error == null ? "sideband_error" : error.getMessage();
                                if (!handshakeFuture.isDone()) {
                                    handshakeFuture.completeExceptionally(new LiveException(
                                            502,
                                            "LIVE_CONNECT_FAILED",
                                            "DashScope Qwen-Audio-Live WebSocket error: " + msg));
                                } else if (!closed.get()) {
                                    listener.onSidebandDisconnected(msg);
                                }
                            }
                        })
                        .get(WS_CONNECT_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
                webSocketRef.set(ws);
                sidebandActive.set(true);
            } catch (Exception ex) {
                Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                String msg = StringUtils.defaultIfBlank(cause.getMessage(), ex.getMessage());
                if (msg != null && (msg.contains("401") || msg.contains("403"))) {
                    throw new LiveException(
                            401, "LIVE_AUTH_FAILED", "DashScope Qwen-Audio-Live authentication failed: " + msg);
                }
                if (msg != null && msg.contains("429")) {
                    throw new LiveException(
                            429, "LIVE_RATE_LIMITED", "DashScope Qwen-Audio-Live rate limited: " + msg);
                }
                throw new LiveException(
                        502, "LIVE_CONNECT_FAILED", "DashScope Qwen-Audio-Live WebSocket handshake failed: " + msg);
            }

            try {
                Map<String, Object> updateEvent = new LinkedHashMap<>();
                updateEvent.put("type", "session.update");
                updateEvent.put("event_id", "evt_" + UUID.randomUUID().toString().replace("-", ""));
                updateEvent.put("session", sessionConfig);
                ws.sendText(mapper.writeValueAsString(updateEvent), true).get(5, TimeUnit.SECONDS);

                ClientConnectionMaterial material =
                        handshakeFuture.get(REQUEST_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
                materialRef.set(material);
            } catch (Exception ex) {
                close();
                Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                if (cause instanceof LiveException le) {
                    throw le;
                }
                throw new LiveException(
                        502,
                        "LIVE_CONNECT_FAILED",
                        "DashScope Qwen-Audio-Live session negotiation failed: " + cause.getMessage());
            }
        }

        private void handleIncomingFrame(String payload) {
            try {
                JsonNode msg = mapper.readTree(payload);
                String type = msg.path("type").asText("");
                String eventId = msg.path("event_id").asText(UUID.randomUUID().toString());
                long nowMs = Duration.between(openedAt, Instant.now()).toMillis();

                switch (type) {
                    case "session.updated" -> {
                        if (!handshakeFuture.isDone()) {
                            JsonNode sessionNode = msg.path("session");
                            String remoteSessionId = sessionNode.path("id").asText("");
                            if (StringUtils.isNotBlank(remoteSessionId)) {
                                providerSessionIdRef.set(remoteSessionId);
                            }
                            String answerSdp = normalizeSdp(
                                    sessionNode.path("transport").path("sdp").asText(""));
                            if (StringUtils.isBlank(answerSdp) || !answerSdp.startsWith("v=0")) {
                                handshakeFuture.completeExceptionally(new LiveException(
                                        502,
                                        "LIVE_PROVIDER_ERROR",
                                        "DashScope Qwen-Audio-Live session.updated missing valid Answer SDP"));
                                return;
                            }
                            ClientConnectionMaterial material =
                                    new ClientConnectionMaterial(answerSdp, null, expiresAt, true, null, null);
                            materialRef.set(material);
                            handshakeFuture.complete(material);
                        }
                    }
                    case "error" -> {
                        JsonNode errNode = msg.path("error");
                        String code = errNode.path("code").asText("");
                        String errMsg = errNode.path("message").asText("DashScope Qwen-Audio-Live error");
                        if (!handshakeFuture.isDone()) {
                            int status = "invalid_value".equalsIgnoreCase(code)
                                            || "invalid_request_error"
                                                    .equalsIgnoreCase(errNode.path("type").asText(""))
                                    ? 400
                                    : 502;
                            String liveCode = status == 400 ? "LIVE_PROVIDER_REJECTED" : "LIVE_PROVIDER_ERROR";
                            handshakeFuture.completeExceptionally(new LiveException(
                                    status,
                                    liveCode,
                                    "DashScope Qwen-Audio-Live rejected session: " + errMsg
                                            + (StringUtils.isNotBlank(code) ? " (" + code + ")" : "")));
                        } else {
                            log.warn("DashScope Qwen-Audio-Live runtime error ({}): {}", code, errMsg);
                        }
                    }
                    case "session.input_transcript.delta" -> {
                        String delta = msg.path("delta").asText("");
                        if (StringUtils.isNotEmpty(delta)) {
                            long startMs = msg.path("start_ms").asLong(nowMs);
                            long endMs = msg.path("end_ms").asLong(nowMs);
                            listener.onTranscriptDelta(eventId, "user", startMs, endMs, delta);
                        }
                    }
                    case "session.output_transcript.delta" -> {
                        String delta = msg.path("delta").asText("");
                        if (StringUtils.isNotEmpty(delta)) {
                            long startMs = msg.path("start_ms").asLong(nowMs);
                            long endMs = msg.path("end_ms").asLong(nowMs);
                            listener.onTranscriptDelta(eventId, "assistant", startMs, endMs, delta);
                        }
                    }
                    case "session.usage.updated" -> {
                        BigDecimal usage = extractUsageSeconds(msg);
                        if (usage != null) {
                            listener.onUsageUpdated(providerSeq.incrementAndGet(), usage);
                        }
                    }
                    case "session.closed" -> {
                        String reason = msg.path("reason").asText("PROVIDER_CLOSED");
                        if (!handshakeFuture.isDone()) {
                            handshakeFuture.completeExceptionally(new LiveException(
                                    502,
                                    "LIVE_CONNECT_FAILED",
                                    "DashScope Qwen-Audio-Live closed before session.updated: " + reason));
                        } else if (closed.compareAndSet(false, true)) {
                            BigDecimal usage = extractUsageSeconds(msg);
                            listener.onSessionClosed(usage != null ? usage : elapsedSeconds(), reason);
                        }
                    }
                    default -> {
                        // Ignore session.created, session.output_audio.delta (handled via WebRTC audio track), etc.
                    }
                }
            } catch (Exception ex) {
                log.debug("Failed to parse DashScope Qwen-Audio-Live frame: {}", ex.getMessage());
            }
        }

        private BigDecimal extractUsageSeconds(JsonNode msg) {
            JsonNode seconds = msg.path("usage").path("seconds");
            if (seconds.isNumber()) {
                return BigDecimal.valueOf(seconds.asDouble()).setScale(3, RoundingMode.HALF_UP);
            }
            return null;
        }

        private BigDecimal elapsedSeconds() {
            long ms = Math.max(0L, Duration.between(openedAt, Instant.now()).toMillis());
            return BigDecimal.valueOf(ms).divide(BigDecimal.valueOf(1000L), 3, RoundingMode.HALF_UP);
        }

        private void sendJson(Map<String, Object> body) {
            WebSocket ws = webSocketRef.get();
            if (ws == null || ws.isOutputClosed()) {
                return;
            }
            try {
                ws.sendText(mapper.writeValueAsString(body), true);
            } catch (Exception ex) {
                log.debug("Failed to send DashScope Qwen-Audio-Live message: {}", ex.getMessage());
            }
        }

        @Override
        public String providerSessionId() {
            return providerSessionIdRef.get();
        }

        @Override
        public boolean isSidebandActive() {
            return sidebandActive.get();
        }

        @Override
        public ClientConnectionMaterial clientMaterial() {
            return materialRef.get();
        }

        @Override
        public AppendResult append(AppendKind kind, String text, int estimatedTokens) {
            String eventId = "evt_" + UUID.randomUUID().toString().replace("-", "");
            if (kind == AppendKind.INSTRUCTIONS) {
                sendJson(Map.of("event_id", eventId, "type", "session.update", "session", Map.of("instructions", text)));
            } else {
                sendJson(Map.of("event_id", eventId, "type", "session.commentary.append", "content", text));
            }
            return new AppendResult(true, eventId, null);
        }

        @Override
        public void stopPlayback() {
            // Native full-duplex voice interaction interrupts automatically on user speech.
        }

        @Override
        public void sendClose(String reason) {
            sendJson(Map.of(
                    "event_id", "evt_" + UUID.randomUUID().toString().replace("-", ""), "type", "session.close"));
            close();
            if (closed.compareAndSet(false, true)) {
                listener.onSessionClosed(elapsedSeconds(), StringUtils.defaultIfBlank(reason, "SERVER_CLOSED"));
            }
        }

        @Override
        public void close() {
            sidebandActive.set(false);
            WebSocket ws = webSocketRef.getAndSet(null);
            if (ws != null && !ws.isOutputClosed()) {
                try {
                    ws.sendClose(WebSocket.NORMAL_CLOSURE, "closed");
                } catch (Exception ignored) {
                    // Best-effort close.
                }
            }
        }
    }
}
