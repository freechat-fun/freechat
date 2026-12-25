package fun.freechat.api.dto;

import fun.freechat.model.ChatContext;
import fun.freechat.service.chat.ChatContextExtUtils;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Schema(description = "Request data for updating a chat session")
@Data
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class ChatUpdateDTO extends ChatCreateDTO {
    @Schema(description = "Read time")
    private LocalDateTime gmtRead;

    public ChatContext toChatContext(String chatId) {
        String mergedExt = ChatContextExtUtils.withImageApiKey(getExt(), getImageApiKeyName(), getImageApiKeyValue());
        return new ChatContext()
                .withChatId(chatId)
                .withExt(mergedExt)
                .withAbout(getAbout())
                .withBackendId(getBackendId())
                .withCharacterNickname(getCharacterNickname())
                .withUserNickname(getUserNickname())
                .withUserProfile(getUserProfile())
                .withApiKeyName(getApiKeyName())
                .withApiKeyValue(getApiKeyValue())
                .withLiveApiKeyName(getLiveApiKeyName())
                .withLiveApiKeyValue(getLiveApiKeyValue())
                .withGmtRead(getGmtRead());
    }
}
