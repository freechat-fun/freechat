package fun.freechat.api.dto;

import fun.freechat.api.util.TagUtils;
import fun.freechat.model.CharacterInfo;
import fun.freechat.model.ChatContext;
import fun.freechat.service.chat.ChatMessageRecord;
import fun.freechat.service.enums.InfoType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import java.util.Objects;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.commons.lang3.tuple.Triple;

@Schema(description = "Chat session")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatSessionDTO {
    @Schema(description = "Chat context")
    private ChatContextDTO context;

    @Schema(description = "Character summary info")
    private CharacterSummaryDTO character;

    @Schema(description = "Model provider: hugging_face | open_ai | google_ai | dash_scope | ollama | unknown")
    @Pattern(regexp = "hugging_face|open_ai|google_ai|dash_scope|ollama|unknown")
    private String provider;

    @Schema(description = "Latest message record")
    private ChatMessageRecordDTO latestMessageRecord;

    @Schema(description = "Minutes to wait for a proactive chat")
    private Integer proactiveChatWaitingTime;

    @Schema(description = "Sender status: online | offline | invisible")
    @Pattern(regexp = "online|offline|invisible")
    private String senderStatus;

    @Schema(description = "Is it possible to debug")
    private Boolean isDebugEnabled;

    @Schema(description = "Is it possible to customize api-key")
    private Boolean isCustomizedApiKeyEnabled;

    @Schema(description = "Enable realtime Live voice/video feature or not")
    private Boolean isLiveEnabled;

    @Schema(description = "Realtime Live model provider (read-only; never exposes secrets)")
    private String liveProvider;

    @Schema(description = "Whether realtime Live video input is enabled on this backend")
    private Boolean liveVideoEnabled;

    @Schema(description = "Whether realtime Live screen share is enabled on this backend")
    private Boolean liveScreenEnabled;

    @Schema(description = "Whether chatter can supply their own Live API Key (BYOK)")
    private Boolean isCustomizedLiveApiKeyEnabled;

    @Schema(description = "Enable image generation model or not")
    private Boolean isImageEnabled;

    @Schema(description = "Image generation model provider (read-only; never exposes secrets)")
    private String imageProvider;

    @Schema(description = "Whether chatter can supply their own Image API Key (BYOK)")
    private Boolean isCustomizedImageApiKeyEnabled;

    @Schema(description = "Whether character homeostatic emotion is enabled and ready")
    private Boolean isEmotionEnabled;

    @Schema(description = "Whether character emotion state & explanation are publicly visible in chat")
    private Boolean isEmotionPublic;

    public static ChatSessionDTO from(
            Triple<ChatContext, CharacterInfo, ChatMessageRecord> chatItem,
            String provider,
            Integer proactiveChatWaitingTime,
            String senderStatus,
            Boolean isDebugEnabled,
            Boolean isCustomizedApiKeyEnabled) {
        return from(
                chatItem,
                provider,
                proactiveChatWaitingTime,
                senderStatus,
                isDebugEnabled,
                isCustomizedApiKeyEnabled,
                false,
                null,
                false,
                false,
                false,
                false,
                null,
                false);
    }

    public static ChatSessionDTO from(
            Triple<ChatContext, CharacterInfo, ChatMessageRecord> chatItem,
            String provider,
            Integer proactiveChatWaitingTime,
            String senderStatus,
            Boolean isDebugEnabled,
            Boolean isCustomizedApiKeyEnabled,
            Boolean isLiveEnabled,
            String liveProvider,
            Boolean liveVideoEnabled,
            Boolean liveScreenEnabled,
            Boolean isCustomizedLiveApiKeyEnabled) {
        return from(
                chatItem,
                provider,
                proactiveChatWaitingTime,
                senderStatus,
                isDebugEnabled,
                isCustomizedApiKeyEnabled,
                isLiveEnabled,
                liveProvider,
                liveVideoEnabled,
                liveScreenEnabled,
                isCustomizedLiveApiKeyEnabled,
                false,
                null,
                false);
    }

    public static ChatSessionDTO from(
            Triple<ChatContext, CharacterInfo, ChatMessageRecord> chatItem,
            String provider,
            Integer proactiveChatWaitingTime,
            String senderStatus,
            Boolean isDebugEnabled,
            Boolean isCustomizedApiKeyEnabled,
            Boolean isLiveEnabled,
            String liveProvider,
            Boolean liveVideoEnabled,
            Boolean liveScreenEnabled,
            Boolean isCustomizedLiveApiKeyEnabled,
            Boolean isImageEnabled,
            String imageProvider,
            Boolean isCustomizedImageApiKeyEnabled) {
        return from(
                chatItem,
                provider,
                proactiveChatWaitingTime,
                senderStatus,
                isDebugEnabled,
                isCustomizedApiKeyEnabled,
                isLiveEnabled,
                liveProvider,
                liveVideoEnabled,
                liveScreenEnabled,
                isCustomizedLiveApiKeyEnabled,
                isImageEnabled,
                imageProvider,
                isCustomizedImageApiKeyEnabled,
                false,
                false);
    }

    public static ChatSessionDTO from(
            Triple<ChatContext, CharacterInfo, ChatMessageRecord> chatItem,
            String provider,
            Integer proactiveChatWaitingTime,
            String senderStatus,
            Boolean isDebugEnabled,
            Boolean isCustomizedApiKeyEnabled,
            Boolean isLiveEnabled,
            String liveProvider,
            Boolean liveVideoEnabled,
            Boolean liveScreenEnabled,
            Boolean isCustomizedLiveApiKeyEnabled,
            Boolean isImageEnabled,
            String imageProvider,
            Boolean isCustomizedImageApiKeyEnabled,
            Boolean isEmotionEnabled,
            Boolean isEmotionPublic) {
        if (chatItem == null || chatItem.getLeft() == null) {
            return null;
        }

        ChatContextDTO context = ChatContextDTO.from(chatItem.getLeft());
        Objects.requireNonNull(context).setRequestId(null);
        CharacterInfo characterInfo = chatItem.getMiddle();
        List<String> tags = TagUtils.getTags(InfoType.CHARACTER, characterInfo.getCharacterUid());

        return ChatSessionDTO.builder()
                .context(context)
                .character(CharacterSummaryDTO.from(Pair.of(characterInfo, tags)))
                .latestMessageRecord(ChatMessageRecordDTO.from(chatItem.getRight(), true))
                .provider(provider)
                .proactiveChatWaitingTime(proactiveChatWaitingTime)
                .senderStatus(senderStatus)
                .isDebugEnabled(isDebugEnabled)
                .isCustomizedApiKeyEnabled(isCustomizedApiKeyEnabled)
                .isLiveEnabled(isLiveEnabled)
                .liveProvider(liveProvider)
                .liveVideoEnabled(liveVideoEnabled)
                .liveScreenEnabled(liveScreenEnabled)
                .isCustomizedLiveApiKeyEnabled(isCustomizedLiveApiKeyEnabled)
                .isImageEnabled(isImageEnabled)
                .imageProvider(imageProvider)
                .isCustomizedImageApiKeyEnabled(isCustomizedImageApiKeyEnabled)
                .isEmotionEnabled(isEmotionEnabled)
                .isEmotionPublic(isEmotionPublic)
                .build();
    }
}
