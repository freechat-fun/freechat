package fun.freechat.api.dto;

import fun.freechat.api.util.AccountUtils;
import fun.freechat.api.util.CommonUtils;
import fun.freechat.model.CharacterBackend;
import fun.freechat.model.CharacterInfo;
import fun.freechat.model.User;
import fun.freechat.util.AuthorityUtils;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Objects;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.apache.commons.lang3.tuple.Triple;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Schema(description = "Character detailed content")
@Data
@EqualsAndHashCode(callSuper = true)
public class CharacterDetailsDTO extends CharacterSummaryDTO {
    @Schema(description = "Character profile")
    private String profile;

    @Schema(description = "Character chat-style")
    private String chatStyle;

    @Schema(description = "Character chat-example")
    private String chatExample;

    @Schema(description = "Additional information, JSON format")
    private String ext;

    @Schema(description = "Character draft information")
    private String draft;

    @Schema(description = "Character backends information")
    private List<CharacterBackendDetailsDTO> backends;

    public static CharacterDetailsDTO from(
            Triple<CharacterInfo, List<String>, List<CharacterBackend>> characterInfoTriple) {
        if (characterInfoTriple == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Failed to find character!");
        }
        CharacterInfo info = characterInfoTriple.getLeft();
        boolean canViewManagementFields = canViewManagementFields(info);
        return from(characterInfoTriple, canViewManagementFields);
    }

    public static CharacterDetailsDTO from(
            Triple<CharacterInfo, List<String>, List<CharacterBackend>> characterInfoTriple,
            boolean includeManagementFields) {
        if (characterInfoTriple == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Failed to find character!");
        }
        CharacterInfo info = characterInfoTriple.getLeft();
        CharacterDetailsDTO dto = CommonUtils.convert(info, CharacterDetailsDTO.class);
        dto.setUsername(AccountUtils.userIdToName(info.getUserId()));
        dto.setTags(characterInfoTriple.getMiddle());
        if (!includeManagementFields) {
            dto.setDraft(null);
        }
        dto.setBackends(characterInfoTriple.getRight().stream()
                .map(CharacterBackendDetailsDTO::from)
                .filter(Objects::nonNull)
                .peek(backend -> {
                    backend.setRequestId(null);
                    if (!includeManagementFields) {
                        redactManagementFields(backend);
                    }
                })
                .toList());
        return dto;
    }

    private static boolean canViewManagementFields(CharacterInfo info) {
        if (info == null) {
            return false;
        }
        User currentUser = AccountUtils.currentUserOrNull();
        if (currentUser == null) {
            return false;
        }
        if (Objects.equals(currentUser.getUserId(), info.getUserId())) {
            return true;
        }
        try {
            return AccountUtils.hasSufficientPermission(AuthorityUtils.ADMIN);
        } catch (Exception ignored) {
            return false;
        }
    }

    private static void redactManagementFields(CharacterBackendDetailsDTO backend) {
        backend.setChatPromptTaskId(null);
        backend.setGreetingPromptTaskId(null);
        backend.setModerationModelId(null);
        backend.setModerationApiKeyName(null);
        backend.setModerationApiKeyValue(null);
        backend.setModerationParams(null);
        backend.setImageModelId(null);
        backend.setImageApiKeyName(null);
        backend.setImageApiKeyValue(null);
        backend.setImageParams(null);
        backend.setEmotionModelId(null);
        backend.setEmotionApiKeyName(null);
        backend.setEmotionApiKeyValue(null);
        backend.setEmotionParams(null);
        backend.setLiveModelId(null);
        backend.setLiveApiKeyName(null);
        backend.setLiveApiKeyValue(null);
        backend.setLiveParams(null);
        backend.setTgBotId(null);
        backend.setTgBotToken(null);
    }
}
