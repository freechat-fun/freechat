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

    private static final List<VoiceOption> OPENAI_REALTIME_VOICES = List.of(
            new VoiceOption(
                    "marin",
                    "Marin",
                    List.of("en", "zh-CN", "zh-TW", "ja", "es"),
                    "Female · Clear natural voice (recommended)"),
            new VoiceOption(
                    "cedar",
                    "Cedar",
                    List.of("en", "zh-CN", "zh-TW", "ja", "es"),
                    "Male · Clear natural voice (recommended)"),
            new VoiceOption("coral", "Coral", List.of("en", "zh-CN", "zh-TW", "ja"), "Female · Bright friendly voice"),
            new VoiceOption("shimmer", "Shimmer", List.of("en", "zh-CN", "zh-TW", "ja"), "Female · Soft warm voice"),
            new VoiceOption("sage", "Sage", List.of("en", "zh-CN", "zh-TW"), "Female · Gentle composed voice"),
            new VoiceOption(
                    "alloy", "Alloy", List.of("en", "zh-CN", "zh-TW", "ja", "es"), "Neutral · Balanced clear voice"),
            new VoiceOption("ash", "Ash", List.of("en", "zh-CN", "zh-TW"), "Male · Clear calm voice"),
            new VoiceOption("ballad", "Ballad", List.of("en", "zh-CN", "zh-TW"), "Male · Warm expressive voice"),
            new VoiceOption("echo", "Echo", List.of("en", "zh-CN"), "Male · Deep steady voice"),
            new VoiceOption("verse", "Verse", List.of("en", "zh-CN"), "Male · Dynamic natural voice"));

    private static final List<VoiceOption> OPENAI_GPT_LIVE_VOICES = List.of(
            new VoiceOption(
                    "willow",
                    "Willow",
                    List.of("en", "zh-CN", "zh-TW", "ja", "es"),
                    "Female · Warm natural voice (Irish accent)"),
            new VoiceOption(
                    "marin",
                    "Marin",
                    List.of("en", "zh-CN", "zh-TW", "ja", "es"),
                    "Female · Clear natural voice (recommended)"),
            new VoiceOption(
                    "cedar",
                    "Cedar",
                    List.of("en", "zh-CN", "zh-TW", "ja", "es"),
                    "Male · Clear natural voice (recommended)"),
            new VoiceOption("coral", "Coral", List.of("en", "zh-CN", "zh-TW", "ja"), "Female · Bright friendly voice"),
            new VoiceOption("shimmer", "Shimmer", List.of("en", "zh-CN", "zh-TW", "ja"), "Female · Soft warm voice"),
            new VoiceOption("sage", "Sage", List.of("en", "zh-CN", "zh-TW"), "Female · Gentle composed voice"),
            new VoiceOption(
                    "alloy", "Alloy", List.of("en", "zh-CN", "zh-TW", "ja", "es"), "Neutral · Balanced clear voice"),
            new VoiceOption("ash", "Ash", List.of("en", "zh-CN", "zh-TW"), "Male · Clear calm voice"),
            new VoiceOption("ballad", "Ballad", List.of("en", "zh-CN", "zh-TW"), "Male · Warm expressive voice"),
            new VoiceOption("echo", "Echo", List.of("en", "zh-CN"), "Male · Deep steady voice"),
            new VoiceOption("verse", "Verse", List.of("en", "zh-CN"), "Male · Dynamic natural voice"));

    private static final List<VoiceOption> GOOGLE_AI_LIVE_VOICES = List.of(
            new VoiceOption(
                    "Aoede", "Aoede", List.of("en", "zh-CN", "zh-TW", "ja", "es"), "Female · Breezy warm voice"),
            new VoiceOption("Kore", "Kore", List.of("en", "zh-CN", "zh-TW", "ja"), "Female · Firm clear voice"),
            new VoiceOption("Leda", "Leda", List.of("en", "zh-CN", "zh-TW"), "Female · Youthful warm voice"),
            new VoiceOption("Zephyr", "Zephyr", List.of("en", "zh-CN", "zh-TW", "ja"), "Female · Bright natural voice"),
            new VoiceOption("Puck", "Puck", List.of("en", "zh-CN", "zh-TW", "ja"), "Male · Upbeat lively voice"),
            new VoiceOption("Charon", "Charon", List.of("en", "zh-CN", "zh-TW"), "Male · Calm informative voice"),
            new VoiceOption("Fenrir", "Fenrir", List.of("en", "zh-CN"), "Male · Energetic bold voice"),
            new VoiceOption("Orus", "Orus", List.of("en", "zh-CN"), "Male · Firm composed voice"));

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
                    OPENAI_GPT_LIVE_VOICES,
                    SPEECH_EAGERNESS,
                    "coral",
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
                    OPENAI_REALTIME_VOICES,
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
