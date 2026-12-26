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
            new VoiceOption("coral", "Coral", List.of("en", "zh-CN", "zh-TW", "ja"), "Female · Bright friendly voice"),
            new VoiceOption("shimmer", "Shimmer", List.of("en", "zh-CN", "zh-TW", "ja"), "Female · Soft warm voice"),
            new VoiceOption("sage", "Sage", List.of("en", "zh-CN", "zh-TW"), "Female · Gentle composed voice"),
            new VoiceOption(
                    "halo",
                    "Halo",
                    List.of("en", "zh-CN", "zh-TW", "ja"),
                    "Female · Clear natural voice (British accent)"),
            new VoiceOption(
                    "pearl",
                    "Pearl",
                    List.of("en", "zh-CN", "zh-TW", "ja"),
                    "Female · Warm natural voice (Australian accent)"),
            new VoiceOption(
                    "delta", "Delta", List.of("en", "zh-CN"), "Female · Friendly warm voice (Southern US accent)"),
            new VoiceOption(
                    "alloy", "Alloy", List.of("en", "zh-CN", "zh-TW", "ja", "es"), "Neutral · Balanced clear voice"),
            new VoiceOption(
                    "cedar",
                    "Cedar",
                    List.of("en", "zh-CN", "zh-TW", "ja", "es"),
                    "Male · Clear natural voice (recommended)"),
            new VoiceOption("ash", "Ash", List.of("en", "zh-CN", "zh-TW"), "Male · Clear calm voice"),
            new VoiceOption("ballad", "Ballad", List.of("en", "zh-CN", "zh-TW"), "Male · Warm expressive voice"),
            new VoiceOption("echo", "Echo", List.of("en", "zh-CN"), "Male · Deep steady voice"),
            new VoiceOption("verse", "Verse", List.of("en", "zh-CN"), "Male · Dynamic natural voice"),
            new VoiceOption(
                    "vesper",
                    "Vesper",
                    List.of("en", "zh-CN", "zh-TW", "ja"),
                    "Male · Clear natural voice (British accent)"),
            new VoiceOption(
                    "stone", "Stone", List.of("en", "zh-CN", "zh-TW"), "Male · Grounded natural voice (Irish accent)"),
            new VoiceOption(
                    "ripple",
                    "Ripple",
                    List.of("en", "zh-CN", "zh-TW"),
                    "Male · Easy-going natural voice (Australian accent)"),
            new VoiceOption(
                    "cinder", "Cinder", List.of("en", "zh-CN"), "Male · Warm steady voice (Southern US accent)"));

    private static final List<VoiceOption> GOOGLE_AI_LIVE_VOICES = List.of(
            new VoiceOption(
                    "Aoede", "Aoede", List.of("en", "zh-CN", "zh-TW", "ja", "es"), "Female · Breezy warm voice"),
            new VoiceOption("Kore", "Kore", List.of("en", "zh-CN", "zh-TW", "ja"), "Female · Firm clear voice"),
            new VoiceOption("Leda", "Leda", List.of("en", "zh-CN", "zh-TW"), "Female · Youthful warm voice"),
            new VoiceOption("Zephyr", "Zephyr", List.of("en", "zh-CN", "zh-TW", "ja"), "Female · Bright natural voice"),
            new VoiceOption(
                    "Callirrhoe", "Callirrhoe", List.of("en", "zh-CN", "zh-TW"), "Female · Easy-going relaxed voice"),
            new VoiceOption("Despina", "Despina", List.of("en", "zh-CN", "zh-TW"), "Female · Smooth expressive voice"),
            new VoiceOption(
                    "Vindemiatrix", "Vindemiatrix", List.of("en", "zh-CN", "zh-TW"), "Female · Gentle soft voice"),
            new VoiceOption("Sulafat", "Sulafat", List.of("en", "zh-CN", "zh-TW"), "Female · Warm engaging voice"),
            new VoiceOption("Puck", "Puck", List.of("en", "zh-CN", "zh-TW", "ja"), "Male · Upbeat lively voice"),
            new VoiceOption("Charon", "Charon", List.of("en", "zh-CN", "zh-TW"), "Male · Calm informative voice"),
            new VoiceOption("Fenrir", "Fenrir", List.of("en", "zh-CN"), "Male · Energetic bold voice"),
            new VoiceOption("Orus", "Orus", List.of("en", "zh-CN"), "Male · Firm composed voice"),
            new VoiceOption("Enceladus", "Enceladus", List.of("en", "zh-CN", "zh-TW"), "Male · Breathy calm voice"),
            new VoiceOption("Iapetus", "Iapetus", List.of("en", "zh-CN", "zh-TW"), "Male · Clear steady voice"),
            new VoiceOption("Algieba", "Algieba", List.of("en", "zh-CN", "zh-TW"), "Male · Smooth warm voice"),
            new VoiceOption("Achird", "Achird", List.of("en", "zh-CN", "zh-TW"), "Male · Friendly natural voice"));

    private static final List<VoiceOption> DASHSCOPE_OMNI_38_VOICES = List.of(
            new VoiceOption(
                    "Tina",
                    "Tina (甜甜)",
                    List.of("zh-CN", "en", "ja", "ko", "es"),
                    "Female · Warm sweet natural voice (default)"),
            new VoiceOption("Serena", "Serena (苏瑶)", List.of("zh-CN", "en", "ja"), "Female · Gentle warm voice"),
            new VoiceOption("Mia", "Mia (舒然)", List.of("zh-CN", "en", "ja"), "Female · Soft healing voice"),
            new VoiceOption("Cici", "Cici (绵绵)", List.of("zh-CN", "en", "ja"), "Female · Lively cute soft voice"),
            new VoiceOption("Maia", "Maia (四月)", List.of("zh-CN", "en", "ja"), "Female · Intellectual gentle voice"),
            new VoiceOption("Cindy", "Cindy (林欣宜)", List.of("zh-TW", "zh-CN", "en"), "Female · Sweet Taiwanese accent"),
            new VoiceOption("Momo", "Momo (茉兔)", List.of("zh-CN", "en", "ja"), "Female · Playful cheerful voice"),
            new VoiceOption("Qiao", "Qiao (小乔妹)", List.of("zh-TW", "zh-CN", "en"), "Female · Expressive sweet voice"),
            new VoiceOption("Liora Mira", "Liora Mira (清欢)", List.of("zh-CN", "en"), "Female · Tender warm voice"),
            new VoiceOption(
                    "Ono Anna", "Ono Anna (小野杏)", List.of("zh-CN", "ja", "en"), "Female · Spirited playful voice"),
            new VoiceOption("Sohee", "Sohee (素熙)", List.of("zh-CN", "ko", "en"), "Female · Warm expressive voice"),
            new VoiceOption("Zane", "Zane (泽恩)", List.of("zh-CN", "en", "ja"), "Male · Magnetic charming voice"),
            new VoiceOption("Evan", "Evan (江晨)", List.of("zh-CN", "en"), "Male · Youthful sunny voice"),
            new VoiceOption("Raymond", "Raymond (林川野)", List.of("zh-CN", "en"), "Male · Clear casual voice"),
            new VoiceOption("Theo Calm", "Theo Calm (予安)", List.of("zh-CN", "en"), "Male · Calm healing voice"),
            new VoiceOption("Andre", "Andre (安德雷)", List.of("zh-CN", "en"), "Male · Deep steady magnetic voice"),
            new VoiceOption("Aiden", "Aiden (艾登)", List.of("en", "zh-CN"), "Male · Friendly upbeat voice"),
            new VoiceOption("Ethan", "Ethan (晨煦)", List.of("zh-CN", "en"), "Male · Sunny warm energetic voice"),
            new VoiceOption("Moon", "Moon (月白)", List.of("zh-CN", "en"), "Male · Bold free-spirited voice"),
            new VoiceOption("Ryan", "Ryan (甜茶)", List.of("zh-CN", "en"), "Male · Dramatic high-energy voice"),
            new VoiceOption("Lenn", "Lenn (莱恩)", List.of("zh-CN", "en"), "Male · Composed cool youthful voice"));

    private static final List<VoiceOption> DASHSCOPE_AUDIO_31_VOICES = List.of(
            new VoiceOption(
                    "longanqian_v3.1",
                    "龙安倩 (longanqian_v3.1)",
                    List.of("zh-CN", "en"),
                    "Female · Natural expressive voice (default)"),
            new VoiceOption(
                    "longanlingxin_v3.1",
                    "龙安灵心 (longanlingxin_v3.1)",
                    List.of("zh-CN", "en"),
                    "Female · Gentle warm companion voice"),
            new VoiceOption(
                    "longanhuan_v3.1",
                    "龙安欢 (longanhuan_v3.1)",
                    List.of("zh-CN", "en", "ko"),
                    "Female · Cheerful lively voice"),
            new VoiceOption(
                    "longfeifei_v3.1",
                    "龙菲菲 (longfeifei_v3.1)",
                    List.of("zh-CN", "en"),
                    "Female · Sweet social companion voice"),
            new VoiceOption(
                    "xieshurou_v3.1",
                    "谢舒柔 (xieshurou_v3.1)",
                    List.of("zh-CN", "en"),
                    "Female · Soft intellectual natural voice"),
            new VoiceOption(
                    "yeqinghe_v3.1", "叶清禾 (yeqinghe_v3.1)", List.of("zh-CN", "en"), "Female · Friendly tender voice"),
            new VoiceOption(
                    "xuxiaoqiao_v3.1",
                    "徐小俏 (xuxiaoqiao_v3.1)",
                    List.of("zh-CN", "en"),
                    "Female · Playful natural voice"),
            new VoiceOption(
                    "anyuqing_v3.1", "安语晴 (anyuqing_v3.1)", List.of("zh-CN", "en"), "Female · Sweet bright voice"),
            new VoiceOption(
                    "xuyanchu_v3.1",
                    "许言初 (xuyanchu_v3.1)",
                    List.of("zh-CN", "en"),
                    "Female · Deep magnetic calm voice"),
            new VoiceOption(
                    "xunanchuan_v3.1",
                    "许南川 (xunanchuan_v3.1)",
                    List.of("zh-CN", "en"),
                    "Male · Warm affectionate voice"),
            new VoiceOption(
                    "anmingyuan_v3.1", "安明远 (anmingyuan_v3.1)", List.of("zh-CN", "en"), "Male · Clear natural voice"),
            new VoiceOption(
                    "huozhuoshi_v3.1", "霍拙石 (huozhuoshi_v3.1)", List.of("zh-CN", "en"), "Male · Crisp clear voice"),
            new VoiceOption(
                    "longanyang_v3.1",
                    "龙安洋 (longanyang_v3.1)",
                    List.of("zh-CN", "en"),
                    "Male · Cheerful youthful voice"),
            new VoiceOption(
                    "longshao_v3.1", "龙邵 (longshao_v3.1)", List.of("zh-CN", "en"), "Male · Energetic positive voice"),
            new VoiceOption(
                    "longcheng_v3.1", "龙城 (longcheng_v3.1)", List.of("zh-CN", "en"), "Male · Wise magnetic voice"),
            new VoiceOption("longshu_v3.1", "龙书 (longshu_v3.1)", List.of("zh-CN", "en"), "Male · Calm magnetic voice"),
            new VoiceOption(
                    "longyichen_v3.1",
                    "龙逸尘 (longyichen_v3.1)",
                    List.of("zh-CN", "en"),
                    "Male · Free-spirited energetic voice"),
            new VoiceOption(
                    "longlaotie_v3.1",
                    "龙老铁 (longlaotie_v3.1)",
                    List.of("zh-CN"),
                    "Male · Straightforward Northeastern dialect"));

    private static final List<String> SPEECH_EAGERNESS = List.of("low", "medium", "high");

    private static final List<LiveModelCapability> BUILTIN_CATALOG = List.of(
            new LiveModelCapability(
                    "[dash_scope]qwen3.8-omni-flash-realtime|live",
                    "dash_scope",
                    "qwen3.8-omni-flash-realtime",
                    ModelType.LIVE.text(),
                    "https://dashscope.aliyuncs.com",
                    true,
                    true,
                    true,
                    false,
                    DASHSCOPE_OMNI_38_VOICES,
                    SPEECH_EAGERNESS,
                    "Tina",
                    LiveParams.DEFAULT_SPEECH_EAGERNESS),
            new LiveModelCapability(
                    "[dash_scope]qwen-audio-3.1-realtime-flash|live",
                    "dash_scope",
                    "qwen-audio-3.1-realtime-flash",
                    ModelType.LIVE.text(),
                    "https://dashscope.aliyuncs.com",
                    true,
                    false,
                    false,
                    false,
                    DASHSCOPE_AUDIO_31_VOICES,
                    SPEECH_EAGERNESS,
                    "longanqian_v3.1",
                    LiveParams.DEFAULT_SPEECH_EAGERNESS),
            new LiveModelCapability(
                    "[dash_scope]qwen-audio-3.1-realtime-plus|live",
                    "dash_scope",
                    "qwen-audio-3.1-realtime-plus",
                    ModelType.LIVE.text(),
                    "https://dashscope.aliyuncs.com",
                    true,
                    false,
                    false,
                    false,
                    DASHSCOPE_AUDIO_31_VOICES,
                    SPEECH_EAGERNESS,
                    "longanqian_v3.1",
                    LiveParams.DEFAULT_SPEECH_EAGERNESS),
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
