package fun.freechat.api.dto;

import static fun.freechat.util.ByteUtils.isTrue;

import fun.freechat.api.util.CommonUtils;
import fun.freechat.model.CharacterBackend;
import fun.freechat.service.util.InfoUtils;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Schema(description = "Character backend detailed information")
@Data
@EqualsAndHashCode(callSuper = true)
public class CharacterBackendDetailsDTO extends TraceableDTO {
    @Schema(description = "Character backend identifier")
    private String backendId;

    @Schema(description = "Creation time")
    private LocalDateTime gmtCreate;

    @Schema(description = "Modification time")
    private LocalDateTime gmtModified;

    @Schema(description = "Character immutable identifier")
    private String characterUid;

    @Schema(description = "Whether it is the default backend")
    private Boolean isDefault;

    @Schema(description = "Prompt task identifier for chat")
    private String chatPromptTaskId;

    @Schema(description = "Prompt task identifier for greeting")
    private String greetingPromptTaskId;

    @Schema(description = "Moderation model for the character's response")
    private String moderationModelId;

    @Schema(description = "Api key name for moderation model")
    private String moderationApiKeyName;

    @Schema(description = "Api key value for moderation model")
    private String moderationApiKeyValue;

    @Schema(description = "Parameters for moderation model")
    private String moderationParams;

    @Schema(description = "Image model for the character")
    private String imageModelId;

    @Schema(description = "Api key name for image model")
    private String imageApiKeyName;

    @Schema(description = "Api key value for image model")
    private String imageApiKeyValue;

    @Schema(description = "Parameters for image model")
    private String imageParams;

    @Schema(description = "Max messages in the character's memory")
    private Integer messageWindowSize;

    @Schema(
            description =
                    "Max turns (a turn includes a user message and a character reply) in the character's long term memory")
    private Integer longTermMemoryWindowSize;

    @Schema(description = "Minutes to wait for a proactive chat")
    private Integer proactiveChatWaitingTime;

    @Schema(description = "Initial quota when opening a chat")
    private Long initQuota;

    @Schema(description = "Quota type: messages | tokens | none (not limited)")
    private String quotaType;

    @Schema(description = "Enable character album image retrieval tool")
    private Boolean enableAlbumTool;

    @Schema(description = "Enable character homeostatic emotion feature")
    private Boolean enableEmotion;

    @Schema(description = "Whether emotion state & explanation are visible to chat users")
    private Boolean emotionPublic;

    @Schema(description = "Decision model identifier for emotion encoding")
    private String emotionModelId;

    @Schema(description = "Api key name for emotion decision model")
    private String emotionApiKeyName;

    @Schema(description = "Masked api key value for emotion decision model")
    private String emotionApiKeyValue;

    @Schema(description = "Parameters JSON for emotion decision model")
    private String emotionParams;

    @Schema(description = "Enable realtime voice/video Live feature")
    private Boolean enableLive;

    @Schema(description = "Realtime Live model identifier")
    private String liveModelId;

    @Schema(description = "Api key name for realtime Live model")
    private String liveApiKeyName;

    @Schema(description = "Masked api key value for realtime Live model")
    private String liveApiKeyValue;

    @Schema(description = "Controlled parameters JSON for realtime Live model")
    private String liveParams;

    @Schema(description = "Initial Live trial quota in seconds")
    private Long liveInitQuota;

    @Schema(description = "Live quota type: seconds | none")
    private String liveQuotaType;

    @Schema(description = "Telegram-assigned bot id")
    private Long tgBotId;

    @Schema(description = "Telegram bot token issued by BotFather")
    private String tgBotToken;

    @Schema(description = "Telegram bot username resolved via getMe (null when bot not active)")
    private String tgBotUsername;

    @Schema(description = "Telegram invite link in the form https://t.me/<username> (null when bot not active)")
    private String tgBotLink;

    public static CharacterBackendDetailsDTO from(CharacterBackend backend) {
        if (backend == null) {
            return null;
        }
        CharacterBackendDetailsDTO dto = CommonUtils.convert(backend, CharacterBackendDetailsDTO.class);
        dto.setIsDefault(isTrue(backend.getIsDefault()));
        dto.setEnableAlbumTool(isTrue(backend.getEnableAlbumTool()));
        dto.setEnableEmotion(isTrue(backend.getEnableEmotion()));
        dto.setEmotionPublic(isTrue(backend.getEmotionPublic()));
        dto.setEmotionApiKeyValue(InfoUtils.desensitize(backend.getEmotionApiKeyValue()));
        dto.setEnableLive(isTrue(backend.getEnableLive()));
        dto.setLiveApiKeyValue(InfoUtils.desensitize(backend.getLiveApiKeyValue()));
        return dto;
    }
}
