package fun.freechat.api.dto;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

import fun.freechat.api.util.CommonUtils;
import fun.freechat.model.ChatContext;
import fun.freechat.service.chat.ChatContextExtUtils;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.Data;

@Schema(description = "Chat context")
@Data
public class ChatContextDTO extends TraceableDTO {
    @Schema(description = "Chat identifier")
    private String chatId;

    @Schema(description = "Creation time")
    private LocalDateTime gmtCreate;

    @Schema(description = "Modification time")
    private LocalDateTime gmtModified;

    @Schema(description = "Read time")
    private LocalDateTime gmtRead;

    @Schema(description = "User nickname for this session")
    private String userNickname;

    @Schema(description = "User profile for this session")
    private String userProfile;

    @Schema(description = "Character nickname for this session")
    private String characterNickname;

    @Schema(description = "Anything about this session")
    private String about;

    @Schema(description = "Character backend for this session", requiredMode = REQUIRED)
    private String backendId;

    @Schema(description = "API-KEY name, priority: apiKeyName > apiKeyValue")
    private String apiKeyName;

    @Schema(description = "API-KEY value")
    private String apiKeyValue;

    @Schema(description = "Quota of this chat")
    private Long quota;

    @Schema(description = "Quota type: messages | tokens | none (not limited)")
    private String quotaType;

    @Schema(description = "Live API-KEY name for chatter BYOK")
    private String liveApiKeyName;

    @Schema(description = "Masked Live API-KEY value for chatter BYOK")
    private String liveApiKeyValue;

    @Schema(description = "Live trial quota of this chat in seconds")
    private Long liveQuota;

    @Schema(description = "Live quota type: seconds | none")
    private String liveQuotaType;

    @Schema(description = "Image model API-KEY name for chatter BYOK")
    private String imageApiKeyName;

    @Schema(description = "Masked Image model API-KEY value for chatter BYOK")
    private String imageApiKeyValue;

    @Schema(description = "Extra info for this session")
    private String ext;

    public static ChatContextDTO from(ChatContext chatContext) {
        if (chatContext == null) {
            return null;
        }

        ChatContextDTO dto = CommonUtils.convert(chatContext, ChatContextDTO.class);
        if (dto != null) {
            dto.setLiveApiKeyValue(fun.freechat.service.util.InfoUtils.desensitize(chatContext.getLiveApiKeyValue()));
            dto.setImageApiKeyName(ChatContextExtUtils.getImageApiKeyName(chatContext.getExt()));
            dto.setImageApiKeyValue(fun.freechat.service.util.InfoUtils.desensitize(
                    ChatContextExtUtils.getImageApiKeyValue(chatContext.getExt())));
            dto.setExt(ChatContextExtUtils.stripImageApiKey(chatContext.getExt()));
        }
        return dto;
    }
}
