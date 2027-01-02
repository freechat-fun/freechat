package fun.freechat.channels.telegram.command;

import fun.freechat.api.dto.ChatEmotionStateDTO;
import fun.freechat.api.util.EmotionApiHelper;
import fun.freechat.channels.spi.ChannelText;
import fun.freechat.channels.spi.ChannelTurnContext;
import fun.freechat.model.CharacterBackend;
import fun.freechat.model.CharacterInfo;
import fun.freechat.model.PromptTask;
import fun.freechat.service.character.CharacterService;
import fun.freechat.service.chat.TgChatBindingService;
import fun.freechat.service.chat.emotion.ChatEmotionService;
import fun.freechat.service.chat.emotion.EmotionGuidanceRenderer;
import fun.freechat.service.chat.emotion.EmotionProperties;
import fun.freechat.service.prompt.PromptTaskService;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.User;
import org.telegram.telegrambots.meta.api.objects.chat.Chat;
import org.telegram.telegrambots.meta.api.objects.message.Message;

/**
 * {@code /emotion} — displays the character's current 6-dim hormone state and natural-language
 * explanation when {@code enableEmotion && emotionPublic && ready}. Intercepted as a command so it
 * never pollutes chat memory or triggers emotion state transitions.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class EmotionCommand implements TelegramCommandHandler {

    private final TgChatBindingService tgChatBindingService;
    private final CharacterService characterService;
    private final PromptTaskService promptTaskService;
    private final ChatEmotionService chatEmotionService;
    private final EmotionGuidanceRenderer emotionGuidanceRenderer;
    private final EmotionProperties emotionProperties;

    @Override
    public String name() {
        return "emotion";
    }

    @Override
    public CompletionStage<Void> execute(String backendId, Update update, ChannelTurnContext turn) {
        if (!update.hasMessage()) {
            return CompletableFuture.completedFuture(null);
        }
        Message message = update.getMessage();
        Chat chat = message.getChat();
        if (chat == null) {
            return CompletableFuture.completedFuture(null);
        }
        String uiLang = resolveUiLang(message.getFrom());
        CharacterBackend backend = characterService.getBackend(backendId);
        PromptTask chatTask = backend != null && StringUtils.isNotBlank(backend.getChatPromptTaskId())
                ? promptTaskService.get(backend.getChatPromptTaskId())
                : null;

        String reply;
        if (!EmotionApiHelper.isEmotionPublicAndReady(backend, chatTask, emotionProperties)) {
            reply = unavailableMessage(uiLang);
        } else {
            String chatId = tgChatBindingService.findChatId(backendId, chat.getId());
            CharacterInfo characterInfo = Optional.ofNullable(backend.getCharacterUid())
                    .map(characterService::getLatestIdByUid)
                    .map(characterService::summary)
                    .orElse(null);
            ChatEmotionStateDTO dto = EmotionApiHelper.buildEmotionStateDto(
                    chatId != null ? chatId : "", backend, characterInfo, chatEmotionService, emotionGuidanceRenderer);
            reply = formatEmotionCard(dto, uiLang);
        }

        return turn.outbound()
                .sendText(ChannelText.plain(reply))
                .<Void>thenApply(receipt -> null)
                .whenComplete((ignored, failure) -> {
                    if (failure != null) {
                        log.warn("/emotion reply failed for chat {}", chat.getId());
                    }
                });
    }

    static String resolveUiLang(User from) {
        if (from == null || StringUtils.isBlank(from.getLanguageCode())) {
            return "en";
        }
        String code = from.getLanguageCode().trim().toLowerCase(Locale.ROOT);
        if (code.startsWith("zh")) {
            return "zh";
        }
        if (code.startsWith("ta")) {
            return "ta";
        }
        return "en";
    }

    static String unavailableMessage(String uiLang) {
        return switch (uiLang) {
            case "zh" -> "当前角色未开启情绪状态或未对外公开。";
            case "ta" -> "இந்தக் கதாபாத்திரத்திற்கு உணர்ச்சி நிலை இயக்கப்படவில்லை அல்லது பொதுவில் காட்டப்படவில்லை.";
            default -> "Emotion state is not enabled or not public for this character.";
        };
    }

    static String formatEmotionCard(ChatEmotionStateDTO dto, String uiLang) {
        StringBuilder sb = new StringBuilder();
        String title =
                switch (uiLang) {
                    case "zh" -> "情绪状态";
                    case "ta" -> "உணர்ச்சி நிலை";
                    default -> "Emotion State";
                };
        sb.append(title);
        String profileLabel = localizedRoleProfile(uiLang, dto.getRoleProfileId());
        if (StringUtils.isNotBlank(profileLabel)) {
            sb.append(" · ").append(profileLabel);
        }
        if ("DEGRADED".equals(dto.getStatus())) {
            sb.append(
                    switch (uiLang) {
                        case "zh" -> " (降级中)";
                        case "ta" -> " (குறைந்த நிலை)";
                        default -> " (degraded)";
                    });
        }
        sb.append("\n\n");

        appendBar(sb, label(uiLang, "dopamine"), dto.getDopamine());
        appendBar(sb, label(uiLang, "cortisol"), dto.getCortisol());
        appendBar(sb, label(uiLang, "oxytocin"), dto.getOxytocin());
        appendBar(sb, label(uiLang, "arousal"), dto.getArousal());
        appendBar(sb, label(uiLang, "attachment_gap"), dto.getAttachmentGap());
        appendBar(sb, label(uiLang, "self_worth"), dto.getSelfWorth());

        sb.append('\n');
        sb.append(label(uiLang, "drive"))
                .append(": ")
                .append(localizedDrive(uiLang, StringUtils.defaultString(dto.getActiveDriveCode(), "BASELINE_EASY")))
                .append(" | ")
                .append(label(uiLang, "guard"))
                .append(": ")
                .append(localizedGuard(uiLang, StringUtils.defaultString(dto.getBoundaryGuardLevel(), "OPEN")))
                .append('\n');
        sb.append(label(uiLang, "bond"))
                .append(": ")
                .append(localizedBond(uiLang, StringUtils.defaultString(dto.getBondStage(), "EARLY_ACQUAINTANCE")))
                .append('\n');

        if (StringUtils.isNotBlank(dto.getDisplayExplanation())) {
            sb.append('\n').append(dto.getDisplayExplanation().trim());
        }
        return sb.toString();
    }

    private static String localizedRoleProfile(String uiLang, String roleProfileId) {
        if (StringUtils.isBlank(roleProfileId)) {
            return null;
        }
        String canonical = fun.freechat.service.chat.emotion.RoleProfileCatalog.canonicalId(roleProfileId);
        if (canonical == null) {
            return null;
        }
        return switch (uiLang) {
            case "zh" ->
                switch (canonical) {
                    case "upbeat_extrovert" -> "易怒易喜 / 外放型";
                    case "slow_burn" -> "慢热深情型";
                    case "calm_restrained" -> "冷静克制型";
                    case "sensitive_guarded" -> "敏感记仇型";
                    default -> null;
                };
            case "ta" ->
                switch (canonical) {
                    case "upbeat_extrovert" -> "உற்சாகமான மற்றும் வெளிப்படையான";
                    case "slow_burn" -> "மெதுவாக நெருங்கும் மற்றும் ஆழமான";
                    case "calm_restrained" -> "அமைதியான மற்றும் கட்டுப்பாடான";
                    case "sensitive_guarded" -> "உணர்திறன் மற்றும் எச்சரிக்கையான";
                    default -> null;
                };
            default ->
                switch (canonical) {
                    case "upbeat_extrovert" -> "Expressive & Upbeat";
                    case "slow_burn" -> "Slow-Burn & Devoted";
                    case "calm_restrained" -> "Calm & Restrained";
                    case "sensitive_guarded" -> "Sensitive & Guarded";
                    default -> null;
                };
        };
    }

    private static void appendBar(StringBuilder sb, String name, Double value) {
        double v = value != null && Double.isFinite(value) ? Math.max(0.0, Math.min(1.0, value)) : 0.0;
        int filled = (int) Math.round(v * 10.0);
        sb.append(name).append('\n');
        sb.append("█".repeat(filled)).append("░".repeat(10 - filled));
        sb.append(String.format(Locale.ROOT, " %.2f\n", v));
    }

    private static String label(String uiLang, String key) {
        return switch (uiLang) {
            case "zh" ->
                switch (key) {
                    case "dopamine" -> "多巴胺";
                    case "cortisol" -> "皮质醇 / 压力";
                    case "oxytocin" -> "催产素 / 亲密";
                    case "arousal" -> "唤醒度";
                    case "attachment_gap" -> "失联空窗感";
                    case "self_worth" -> "自我价值感";
                    case "drive" -> "驱动";
                    case "guard" -> "边界";
                    case "bond" -> "关系阶段";
                    default -> key;
                };
            case "ta" ->
                switch (key) {
                    case "dopamine" -> "டோபமைன் (மகிழ்ச்சி)";
                    case "cortisol" -> "கார்டிசோல் (அழுத்தம்)";
                    case "oxytocin" -> "ஆக்ஸிடோசின் (நெருக்கம்)";
                    case "arousal" -> "விழிப்புணர்வு (ஆற்றல்)";
                    case "attachment_gap" -> "இணைப்பு இடைவெளி";
                    case "self_worth" -> "சுயமதிப்பு";
                    case "drive" -> "உந்துதல்";
                    case "guard" -> "எல்லை";
                    case "bond" -> "உறவு நிலை";
                    default -> key;
                };
            default ->
                switch (key) {
                    case "dopamine" -> "Dopamine";
                    case "cortisol" -> "Cortisol / Stress";
                    case "oxytocin" -> "Oxytocin / Warmth";
                    case "arousal" -> "Arousal";
                    case "attachment_gap" -> "Attachment Gap";
                    case "self_worth" -> "Self-Worth";
                    case "drive" -> "Drive";
                    case "guard" -> "Boundary";
                    case "bond" -> "Bond";
                    default -> key;
                };
        };
    }

    private static String localizedDrive(String uiLang, String code) {
        return switch (uiLang) {
            case "zh" ->
                switch (code) {
                    case "DEESCALATE_SELF" -> "自我安抚降温";
                    case "DEFEND_BOUNDARY" -> "坚守边界";
                    case "SEEK_REASSURANCE" -> "寻求确认";
                    case "RECONNECT_WARMLY" -> "温和重连";
                    case "AMPLIFY_RESONANCE" -> "放大共鸣";
                    case "BASELINE_EASY" -> "平和自然";
                    default -> code;
                };
            case "ta" ->
                switch (code) {
                    case "DEESCALATE_SELF" -> "மனதை அமைதிப்படுத்தல்";
                    case "DEFEND_BOUNDARY" -> "எல்லையைப் பாதுகாத்தல்";
                    case "SEEK_REASSURANCE" -> "உறுதிப்படுத்தல் தேடல்";
                    case "RECONNECT_WARMLY" -> "அன்புடன் மீண்டும் இணைதல்";
                    case "AMPLIFY_RESONANCE" -> "மகிழ்ச்சிப் பகிர்வு";
                    case "BASELINE_EASY" -> "இயல்பான சமநிலை";
                    default -> code;
                };
            default ->
                switch (code) {
                    case "DEESCALATE_SELF" -> "Calm Down";
                    case "DEFEND_BOUNDARY" -> "Defend Boundary";
                    case "SEEK_REASSURANCE" -> "Seek Reassurance";
                    case "RECONNECT_WARMLY" -> "Reconnect Warmly";
                    case "AMPLIFY_RESONANCE" -> "Amplify Resonance";
                    case "BASELINE_EASY" -> "Baseline Easy";
                    default -> code;
                };
        };
    }

    private static String localizedGuard(String uiLang, String code) {
        return switch (uiLang) {
            case "zh" ->
                switch (code) {
                    case "OPEN" -> "轻松开放";
                    case "CAUTIOUS" -> "温和谨慎";
                    case "FIRM_BOUNDARY" -> "坚定边界";
                    case "COOL_DOWN" -> "暂停降温";
                    default -> code;
                };
            case "ta" ->
                switch (code) {
                    case "OPEN" -> "திறந்த நிலை";
                    case "CAUTIOUS" -> "கவனமான நிலை";
                    case "FIRM_BOUNDARY" -> "உறுதியான எல்லை";
                    case "COOL_DOWN" -> "அமைதியான இடைவேளை";
                    default -> code;
                };
            default ->
                switch (code) {
                    case "OPEN" -> "Open";
                    case "CAUTIOUS" -> "Cautious";
                    case "FIRM_BOUNDARY" -> "Firm Boundary";
                    case "COOL_DOWN" -> "Cool Down";
                    default -> code;
                };
        };
    }

    private static String localizedBond(String uiLang, String code) {
        return switch (uiLang) {
            case "zh" ->
                switch (code) {
                    case "EARLY_ACQUAINTANCE" -> "初识阶段";
                    case "WARMING_UP" -> "逐步熟络";
                    case "FAMILIAR_TRUST" -> "熟悉信任";
                    case "DEEP_BOND" -> "深厚默契";
                    default -> code;
                };
            case "ta" ->
                switch (code) {
                    case "EARLY_ACQUAINTANCE" -> "புதிய அறிமுகம்";
                    case "WARMING_UP" -> "நெருக்கம் வளரும் நிலை";
                    case "FAMILIAR_TRUST" -> "நம்பிக்கையான நட்பு";
                    case "DEEP_BOND" -> "ஆழமான பிணைப்பு";
                    default -> code;
                };
            default ->
                switch (code) {
                    case "EARLY_ACQUAINTANCE" -> "Early Acquaintance";
                    case "WARMING_UP" -> "Warming Up";
                    case "FAMILIAR_TRUST" -> "Familiar Trust";
                    case "DEEP_BOND" -> "Deep Bond";
                    default -> code;
                };
        };
    }
}
