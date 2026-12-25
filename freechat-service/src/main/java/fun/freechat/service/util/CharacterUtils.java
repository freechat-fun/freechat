package fun.freechat.service.util;

import fun.freechat.service.character.CharacterInfoDraft;
import fun.freechat.util.PojoUtils;
import java.util.Optional;
import java.util.function.Function;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;

@Slf4j
public class CharacterUtils {
    public static CharacterInfoDraft getDraftInfo(String draft) {
        if (StringUtils.isBlank(draft)) {
            return null;
        }
        CharacterInfoDraft draftInfo = new CharacterInfoDraft();
        try {
            JsonNode rootNode = InfoUtils.defaultMapper().readTree(draft);
            Function<String, String> converter = key -> Optional.ofNullable(rootNode.get(key))
                    .filter(JsonNode::isTextual)
                    .map(JsonNode::asText)
                    .orElse(null);

            PojoUtils.mapWhenExists(() -> "profile", draftInfo::setProfile, converter);
            PojoUtils.mapWhenExists(() -> "greeting", draftInfo::setGreeting, converter);
            PojoUtils.mapWhenExists(() -> "chatStyle", draftInfo::setChatStyle, converter);
            PojoUtils.mapWhenExists(() -> "chatExample", draftInfo::setChatExample, converter);
            PojoUtils.mapWhenExists(() -> "ext", draftInfo::setExt, converter);
        } catch (JacksonException e) {
            log.warn("Failed to parse draft: {}", draft);
        }
        return draftInfo;
    }
}
