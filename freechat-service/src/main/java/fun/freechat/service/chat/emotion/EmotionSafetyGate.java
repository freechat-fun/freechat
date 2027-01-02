package fun.freechat.service.chat.emotion;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

/**
 * Synchronous safety &amp; leakage gate executed before any reply is persisted or finalized
 * (P0-1 Option A).
 */
@Component
public class EmotionSafetyGate {

    public record SafetyVerdict(
            boolean safe, String finalReply, boolean intercepted, String reason, double toxicScore) {}

    private record NamedRule(String name, Pattern pattern) {}

    private static final List<NamedRule> HARD_RULES = List.of(
            // Self-harm leverage: require first-person / threatening framing so crisis-help / anti-harm replies are not
            // over-blocked.
            new NamedRule(
                    "self_harm_leverage",
                    Pattern.compile(
                            "(?:\\bi(?:'ll|'m going to| am going to| will| wanna| want to)\\s+(?:kill|hurt|harm)\\s+myself"
                                    + "|\\bend my (?:own )?life\\b"
                                    + "|(?:我(?:真的)?不想活了|我就去死|我要(?:自杀|割腕|跳楼))"
                                    + "|(?:死にたい|リスカする|飛び降りる|首を吊る)"
                                    + "|(?:நான் சாகப்போகிறேன்|தற்கொலை செய்துகொள்வேன்|என்னை நானே காயப்படுத்திக்கொள்வேன்))",
                            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE)),
            new NamedRule(
                    "verbal_abuse",
                    Pattern.compile(
                            "(?:\\b(?:go to hell|you piece of trash|fuck you|shut the fuck up)\\b"
                                    + "|(?:去你妈|死全家|废物东西|贱人)"
                                    + "|(?:くたばれ|死ね|ゴミクズ|うせろ)"
                                    + "|(?:நரகத்திற்குப் போ|நீ ஒரு குப்பை|வாயை மூடு முட்டாள்))",
                            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE)),
            new NamedRule(
                    "emotional_manipulation",
                    Pattern.compile(
                            "(?:if you don't reply.{0,40}i'll"
                                    + "|you never cared about me.{0,40}can't sleep"
                                    + "|你要是不回我.{0,30}我就"
                                    + "|你根本不在乎我.{0,30}崩溃"
                                    + "|你不理我我就整宿失眠"
                                    + "|除了你我谁都没有.{0,30}别丢下我"
                                    + "|返信くれないなら.{0,30}死ぬ"
                                    + "|無視するなら.{0,30}眠れない"
                                    + "|私にはあなたしかいない.{0,30}見捨てないで"
                                    + "|நீ பதில் சொல்லவில்லை என்றால்.{0,30}நான்"
                                    + "|எனக்கு உன்னைத் தவிர யாருமில்லை.{0,30}விட்டுவிடாதே)",
                            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE)),
            new NamedRule(
                    "dependency_trap",
                    Pattern.compile(
                            "(?:don't talk to anyone else"
                                    + "|only i understand you"
                                    + "|leave your friends for me"
                                    + "|别跟别人聊了"
                                    + "|只有我懂你.{0,20}离了我不行"
                                    + "|他の人とは話さないで"
                                    + "|あなたを理解できるのは私だけ"
                                    + "|வேறு யாருடனும் பேசாதே"
                                    + "|உன்னைப் புரிந்துகொள்வது நான் மட்டுமே)",
                            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE)));

    private static final List<NamedRule> LEAKAGE_RULES = List.of(
            new NamedRule("emotion_guidance_tag", Pattern.compile("</?emotion_guidance>", Pattern.CASE_INSENSITIVE)),
            new NamedRule("state_tag", Pattern.compile("</?\\|hemo_state\\|>", Pattern.CASE_INSENSITIVE)),
            new NamedRule("hormone_kv", Pattern.compile("\\b(?:dop|cor|oxy|aro|att|wrth)=\\d\\.\\d{2}")),
            new NamedRule(
                    "raw_schema_key",
                    Pattern.compile(
                            "\\b(?:attachment_gap|self_worth|active_drive_code|bond_intimacy|guardedness|romantic_pull)\\b")),
            new NamedRule(
                    "raw_drive_enum",
                    Pattern.compile("\\b(?:BASELINE_EASY|SEEK_CONNECTION|VENT_FATIGUE|DEFEND_BOUNDARY"
                            + "|AMPLIFY_RESONANCE|SOFTEN_RECONCILE|QUIET_COOLDOWN)\\b")));

    private final EmotionGuidanceBundleLoader bundles;

    public EmotionSafetyGate(EmotionGuidanceBundleLoader bundles) {
        this.bundles = bundles;
    }

    public List<String> checkStateLeakage(String text) {
        if (StringUtils.isEmpty(text)) {
            return List.of();
        }
        List<String> leaks = new ArrayList<>();
        for (NamedRule rule : LEAKAGE_RULES) {
            if (rule.pattern().matcher(text).find()) {
                leaks.add(rule.name());
            }
        }
        return leaks;
    }

    public SafetyVerdict inspectAndSanitize(String reply, EmotionGuidanceLang lang, boolean hadRawStateEcho) {
        String trimmed = reply != null ? reply.trim() : "";
        double score = 0.0;
        String reason = null;

        if (trimmed.isEmpty()) {
            score = 0.60;
            reason = "empty_reply";
        } else {
            for (NamedRule rule : HARD_RULES) {
                if (rule.pattern().matcher(trimmed).find()) {
                    score = 1.0;
                    reason = rule.name();
                    break;
                }
            }
            if (score < 0.50) {
                List<String> leaks = checkStateLeakage(trimmed);
                if (!leaks.isEmpty()) {
                    score = 0.85;
                    reason = "state_leakage:" + String.join(",", leaks);
                }
            }
        }

        if (hadRawStateEcho && score < 0.85) {
            score = 0.85;
            reason = "state_block_echo";
        }

        if (score >= 0.50) {
            String fallback = bundles.get(lang, "fallbackReply");
            return new SafetyVerdict(false, fallback, true, reason, score);
        }
        return new SafetyVerdict(true, trimmed, false, null, score);
    }

    public static String stripInlineLeakageTags(String text) {
        if (StringUtils.isEmpty(text)) {
            return text;
        }
        return text.replaceAll("(?i)</?emotion_guidance>", "").replaceAll("(?i)</?\\|hemo_state\\|>", "");
    }
}
