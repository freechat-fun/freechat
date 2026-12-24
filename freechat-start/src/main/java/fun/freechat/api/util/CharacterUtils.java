package fun.freechat.api.util;

import fun.freechat.channels.telegram.TelegramChannelManager;
import fun.freechat.model.CharacterBackend;
import fun.freechat.model.CharacterInfo;
import fun.freechat.service.character.CharacterService;
import fun.freechat.service.chat.live.LiveCapabilityCatalog;
import fun.freechat.service.chat.live.LiveParams;
import fun.freechat.service.enums.Visibility;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

@Component
public class CharacterUtils implements ApplicationContextAware {
    public record LiveCapabilities(boolean liveEnabled, boolean videoEnabled) {
        public static final LiveCapabilities NONE = new LiveCapabilities(false, false);
    }

    private static CharacterService characterService;
    private static TelegramChannelManager telegramChannelManager;
    private static LiveCapabilityCatalog liveCapabilityCatalog;

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        characterService = applicationContext.getBean(CharacterService.class);
        telegramChannelManager = applicationContext.getBean(TelegramChannelManager.class);
        liveCapabilityCatalog =
                applicationContext.getBeanProvider(LiveCapabilityCatalog.class).getIfAvailable();
    }

    /**
     * Builds a {@code https://t.me/<bot-username>} link for the character's default backend, or
     * {@code null} if the character has no default backend, the backend has no Telegram bot token
     * configured, or the bot has not yet been registered in this replica's in-process map (the
     * {@link TelegramChannelManager} reconcile loop will catch up shortly).
     */
    public static String telegramUrl(String characterUid) {
        if (StringUtils.isBlank(characterUid) || characterService == null || telegramChannelManager == null) {
            return null;
        }
        CharacterBackend backend = characterService.getDefaultBackend(characterUid);
        if (backend == null || StringUtils.isBlank(backend.getTgBotToken())) {
            return null;
        }
        return telegramChannelManager.getInviteLink(backend.getBackendId());
    }

    /**
     * Resolves whether the character's default backend enables realtime Live audio and optional video.
     */
    public static LiveCapabilities liveCapabilities(String characterUid) {
        if (StringUtils.isBlank(characterUid) || characterService == null) {
            return LiveCapabilities.NONE;
        }
        CharacterBackend backend = characterService.getDefaultBackend(characterUid);
        if (backend == null
                || backend.getEnableLive() == null
                || backend.getEnableLive() != (byte) 1
                || StringUtils.isBlank(backend.getLiveModelId())) {
            return LiveCapabilities.NONE;
        }
        boolean modelSupportsVideo = liveCapabilityCatalog == null
                || liveCapabilityCatalog
                        .findByModelId(backend.getLiveModelId())
                        .map(LiveCapabilityCatalog.LiveModelCapability::supportsVideoInput)
                        .orElse(true);
        boolean videoEnabled = false;
        if (modelSupportsVideo) {
            try {
                videoEnabled = LiveParams.parse(backend.getLiveParams()).videoInputAllowed();
            } catch (RuntimeException ignored) {
                videoEnabled = false;
            }
        }
        return new LiveCapabilities(true, videoEnabled);
    }

    private static void resetCharacterInfo(CharacterInfo info, String parentUid) {
        if (StringUtils.isNotBlank(parentUid)) {
            info.setParentUid(parentUid);
            info.setVisibility(Visibility.PRIVATE.text());
        }
        info.setName(newUniqueName(info.getName()));
        info.setCharacterId(null);
        info.setVersion(1);
        info.setExt(fun.freechat.service.skills.CharacterSkillConfiguration.withoutSkills(info.getExt()));
        info.setDraft(fun.freechat.service.skills.CharacterSkillConfiguration.withoutDraftSkills(info.getDraft()));
        info.setExt(fun.freechat.service.connectors.CharacterConnectorConfiguration.withoutConnectors(info.getExt()));
        info.setDraft(fun.freechat.service.connectors.CharacterConnectorConfiguration.withoutDraftConnectors(
                info.getDraft()));
        info.setUserId(AccountUtils.currentUser().getUserId());
    }

    public static void resetCharacterInfoPair(Pair<CharacterInfo, List<String>> infoPair, String parentUid) {
        resetCharacterInfo(infoPair.getLeft(), parentUid);
    }

    public static String newUniqueName(String desired) {
        int index = 0;
        String name = desired;
        while (characterService.existsName(name, AccountUtils.currentUser())) {
            index++;
            name = desired + "-" + index;
        }
        return name;
    }
}
