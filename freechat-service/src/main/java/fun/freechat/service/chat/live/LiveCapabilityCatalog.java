package fun.freechat.service.chat.live;

import fun.freechat.service.enums.ModelType;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Dynamic read-only catalog of registered {@link ModelType#LIVE} models, voices, speech eagerness options,
 * video/screen support, and default endpoints (§12 / §13 / L10).
 */
@Service
public class LiveCapabilityCatalog {

    public record VoiceOption(String id, String name, List<String> languages, String description) {}

    public record LiveModelCapability(
            String modelId,
            String provider,
            String name,
            String type,
            String defaultBaseUrl,
            boolean supportsAudioInput,
            boolean supportsVideoInput,
            boolean supportsScreenShare,
            boolean supportsClientDelegation,
            List<VoiceOption> voices,
            List<String> speechEagernessOptions,
            String defaultVoice,
            String defaultSpeechEagerness) {}

    private static final List<VoiceOption> OPENAI_LIVE_VOICES = List.of(
            new VoiceOption("alloy", "Alloy", List.of("en", "zh-CN", "zh-TW", "ja", "es"), "Balanced neutral voice"),
            new VoiceOption("ash", "Ash", List.of("en", "zh-CN", "zh-TW"), "Warm conversational voice"),
            new VoiceOption("ballad", "Ballad", List.of("en", "zh-CN", "zh-TW"), "Expressive melodic voice"),
            new VoiceOption("coral", "Coral", List.of("en", "zh-CN", "zh-TW", "ja"), "Bright friendly voice"),
            new VoiceOption("echo", "Echo", List.of("en", "zh-CN"), "Clear calm voice"),
            new VoiceOption("sage", "Sage", List.of("en", "zh-CN", "zh-TW"), "Gentle composed voice"),
            new VoiceOption("shimmer", "Shimmer", List.of("en", "zh-CN", "zh-TW", "ja"), "Soft warm voice"),
            new VoiceOption("verse", "Verse", List.of("en", "zh-CN"), "Dynamic natural voice"));

    private static final List<VoiceOption> GOOGLE_AI_LIVE_VOICES = List.of(
            new VoiceOption("Aoede", "Aoede", List.of("en", "zh-CN", "zh-TW", "ja", "es"), "Breezy expressive voice"),
            new VoiceOption("Puck", "Puck", List.of("en", "zh-CN", "zh-TW", "ja"), "Upbeat energetic voice"),
            new VoiceOption("Charon", "Charon", List.of("en", "zh-CN", "zh-TW"), "Informative steady voice"),
            new VoiceOption("Kore", "Kore", List.of("en", "zh-CN", "zh-TW", "ja"), "Firm clear voice"),
            new VoiceOption("Fenrir", "Fenrir", List.of("en", "zh-CN"), "Excitable lively voice"),
            new VoiceOption("Leda", "Leda", List.of("en", "zh-CN", "zh-TW"), "Youthful warm voice"),
            new VoiceOption("Orus", "Orus", List.of("en", "zh-CN"), "Calm composed voice"),
            new VoiceOption("Zephyr", "Zephyr", List.of("en", "zh-CN", "zh-TW", "ja"), "Bright natural voice"));

    private static final List<String> SPEECH_EAGERNESS = List.of("low", "medium", "high");

    private static final List<LiveModelCapability> BUILTIN_CATALOG = List.of(
            new LiveModelCapability(
                    "[open_ai]gpt-live-1.2|live",
                    "open_ai",
                    "gpt-live-1.2",
                    ModelType.LIVE.text(),
                    "https://api.openai.com/v1",
                    true,
                    true,
                    true,
                    true,
                    OPENAI_LIVE_VOICES,
                    SPEECH_EAGERNESS,
                    "coral",
                    LiveParams.DEFAULT_SPEECH_EAGERNESS),
            new LiveModelCapability(
                    "[open_ai]gpt-realtime|live",
                    "open_ai",
                    "gpt-realtime",
                    ModelType.LIVE.text(),
                    "https://api.openai.com/v1",
                    true,
                    true,
                    true,
                    true,
                    OPENAI_LIVE_VOICES,
                    SPEECH_EAGERNESS,
                    "alloy",
                    LiveParams.DEFAULT_SPEECH_EAGERNESS),
            new LiveModelCapability(
                    "[open_ai]gpt-realtime-2.1|live",
                    "open_ai",
                    "gpt-realtime-2.1",
                    ModelType.LIVE.text(),
                    "https://api.openai.com/v1",
                    true,
                    true,
                    true,
                    true,
                    OPENAI_LIVE_VOICES,
                    SPEECH_EAGERNESS,
                    "coral",
                    LiveParams.DEFAULT_SPEECH_EAGERNESS),
            new LiveModelCapability(
                    "[google_ai]gemini-4-live|live",
                    "google_ai",
                    "gemini-4-live",
                    ModelType.LIVE.text(),
                    "https://generativelanguage.googleapis.com/v1beta",
                    true,
                    true,
                    true,
                    true,
                    GOOGLE_AI_LIVE_VOICES,
                    SPEECH_EAGERNESS,
                    "Aoede",
                    LiveParams.DEFAULT_SPEECH_EAGERNESS),
            new LiveModelCapability(
                    "[google_ai]gemini-2.5-flash-native-audio-latest|live",
                    "google_ai",
                    "gemini-2.5-flash-native-audio-latest",
                    ModelType.LIVE.text(),
                    "https://generativelanguage.googleapis.com/v1beta",
                    true,
                    true,
                    true,
                    true,
                    GOOGLE_AI_LIVE_VOICES,
                    SPEECH_EAGERNESS,
                    "Aoede",
                    LiveParams.DEFAULT_SPEECH_EAGERNESS));

    private final LiveProperties properties;

    @Autowired
    public LiveCapabilityCatalog(LiveProperties properties) {
        this.properties = Objects.requireNonNull(properties, "properties is required");
    }

    public List<LiveModelCapability> listCapabilities(String providerFilter) {
        String normalizedFilter = StringUtils.isBlank(providerFilter)
                ? null
                : providerFilter.trim().toLowerCase(Locale.ROOT);
        return BUILTIN_CATALOG.stream()
                .filter(cap -> isProviderAllowed(cap.provider()))
                .filter(cap -> normalizedFilter == null || cap.provider().equalsIgnoreCase(normalizedFilter))
                .toList();
    }

    public Optional<LiveModelCapability> findByModelId(String modelId) {
        if (StringUtils.isBlank(modelId)) {
            return Optional.empty();
        }
        return BUILTIN_CATALOG.stream()
                .filter(cap -> isProviderAllowed(cap.provider()))
                .filter(cap -> cap.modelId().equalsIgnoreCase(modelId.trim())
                        || cap.name().equalsIgnoreCase(modelId.trim()))
                .findFirst();
    }

    private boolean isProviderAllowed(String provider) {
        return properties.getAllowedProviders().stream()
                .filter(StringUtils::isNotBlank)
                .anyMatch(p -> p.trim().equalsIgnoreCase(provider));
    }
}
