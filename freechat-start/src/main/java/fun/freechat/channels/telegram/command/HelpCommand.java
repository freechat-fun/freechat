package fun.freechat.channels.telegram.command;

import fun.freechat.api.util.EmotionApiHelper;
import fun.freechat.channels.spi.ChannelText;
import fun.freechat.channels.spi.ChannelTurnContext;
import fun.freechat.model.CharacterBackend;
import fun.freechat.model.PromptTask;
import fun.freechat.service.character.CharacterService;
import fun.freechat.service.chat.emotion.EmotionProperties;
import fun.freechat.service.prompt.PromptTaskService;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.chat.Chat;
import org.telegram.telegrambots.meta.api.objects.message.Message;

@Component
@Slf4j
public class HelpCommand implements TelegramCommandHandler {

    private static final String BASE_HELP_TEXT = "Available commands:\n"
            + "/start - Start chatting with me\n"
            + "/reset - Clear the current conversation memory\n"
            + "/help  - Show this help";

    private static final String EMOTION_HELP_TEXT = "Available commands:\n"
            + "/start   - Start chatting with me\n"
            + "/emotion - View the character's current emotion state\n"
            + "/reset   - Clear the current conversation memory\n"
            + "/help    - Show this help";

    @Autowired(required = false)
    private CharacterService characterService;

    @Autowired(required = false)
    private PromptTaskService promptTaskService;

    @Autowired(required = false)
    private EmotionProperties emotionProperties;

    @Override
    public String name() {
        return "help";
    }

    private static String localizedHelpText(String langCode, boolean emotionPublic) {
        String norm = langCode == null ? "en" : langCode.trim().toLowerCase(java.util.Locale.ROOT);
        if (norm.startsWith("zh")) {
            return emotionPublic
                    ? "可用命令：\n"
                            + "/start   - 开始与我聊天\n"
                            + "/emotion - 查看角色当前情绪状态\n"
                            + "/reset   - 清空当前对话记忆\n"
                            + "/help    - 显示帮助信息"
                    : "可用命令：\n" + "/start - 开始与我聊天\n" + "/reset - 清空当前对话记忆\n" + "/help  - 显示帮助信息";
        }
        if (norm.startsWith("ta")) {
            return emotionPublic
                    ? "கிடைக்கும் கட்டளைகள்:\n"
                            + "/start   - என்னுடன் உரையாடலைத் தொடங்குக\n"
                            + "/emotion - கதாபாத்திரத்தின் தற்போதைய உணர்ச்சி நிலையைப் பார்க்க\n"
                            + "/reset   - தற்போதைய உரையாடல் நினைவகத்தை அழிக்க\n"
                            + "/help    - இந்த உதவியைக் காட்டுக"
                    : "கிடைக்கும் கட்டளைகள்:\n"
                            + "/start - என்னுடன் உரையாடலைத் தொடங்குக\n"
                            + "/reset - தற்போதைய உரையாடல் நினைவகத்தை அழிக்க\n"
                            + "/help  - இந்த உதவியைக் காட்டுக";
        }
        return emotionPublic ? EMOTION_HELP_TEXT : BASE_HELP_TEXT;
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
        String langCode = message.getFrom() != null ? message.getFrom().getLanguageCode() : null;
        String helpText = localizedHelpText(langCode, isEmotionPublic(backendId));
        return turn.outbound()
                .sendText(ChannelText.plain(helpText))
                .<Void>thenApply(receipt -> null)
                .whenComplete((ignored, failure) -> {
                    if (failure != null) {
                        log.warn("/help reply failed for chat {}", chat.getId());
                    }
                });
    }

    private boolean isEmotionPublic(String backendId) {
        if (characterService == null || StringUtils.isBlank(backendId)) {
            return false;
        }
        CharacterBackend backend = characterService.getBackend(backendId);
        PromptTask chatTask =
                backend != null && promptTaskService != null && StringUtils.isNotBlank(backend.getChatPromptTaskId())
                        ? promptTaskService.get(backend.getChatPromptTaskId())
                        : null;
        return EmotionApiHelper.isEmotionPublicAndReady(backend, chatTask, emotionProperties);
    }
}
