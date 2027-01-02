package fun.freechat.channels.telegram.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fun.freechat.api.dto.ChatEmotionStateDTO;
import fun.freechat.api.util.EmotionApiHelper;
import fun.freechat.model.CharacterBackend;
import fun.freechat.model.PromptTask;
import fun.freechat.service.chat.emotion.EmotionEndpointValidator;
import fun.freechat.service.chat.emotion.EmotionGuidanceBundleLoader;
import fun.freechat.service.chat.emotion.EmotionGuidanceLang;
import fun.freechat.service.chat.emotion.EmotionGuidanceRenderer;
import fun.freechat.service.chat.emotion.EmotionProperties;
import fun.freechat.service.chat.emotion.RoleProfileCatalog;
import fun.freechat.service.util.InfoUtils;
import java.net.InetAddress;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class EmotionApiAndTelegramTest {

    @Test
    void emotionApiHelperEnforcesCustomEndpointKeyAndPreservesMaskedSecret() {
        EmotionProperties props = new EmotionProperties();
        EmotionEndpointValidator validator =
                new EmotionEndpointValidator(props, host -> new InetAddress[] {InetAddress.getByName("93.184.216.34")});

        // Custom baseUrl without dedicated key -> 400
        CharacterBackend noKeyCustomUrl = new CharacterBackend()
                .withEnableEmotion((byte) 1)
                .withEmotionModelId("[dash_scope]decision-model")
                .withEmotionParams(
                        "{\"baseUrl\":\"https://ws-1.ap-southeast-1.maas.aliyuncs.com/compatible-mode/v1\"}");
        assertThrows(
                ResponseStatusException.class,
                () -> EmotionApiHelper.validateEmotionBackendFields(noKeyCustomUrl, null, validator, props));

        // Update with masked placeholder preserves existing key
        CharacterBackend existing = new CharacterBackend().withEmotionApiKeyValue("sk-1234567890abcdef");
        String masked = InfoUtils.desensitize(existing.getEmotionApiKeyValue());
        CharacterBackend update = new CharacterBackend()
                .withEnableEmotion((byte) 1)
                .withEmotionModelId("[dash_scope]decision-model")
                .withEmotionApiKeyValue(masked)
                .withEmotionParams(
                        "{\"baseUrl\":\"https://ws-1.ap-southeast-1.maas.aliyuncs.com/compatible-mode/v1\"}");
        EmotionApiHelper.validateEmotionBackendFields(update, existing, validator, props);
        assertEquals("sk-1234567890abcdef", update.getEmotionApiKeyValue());

        // Readiness: blank baseUrl + same provider inherits main PromptTask key
        PromptTask openAiTask = new PromptTask().withModelId("[open_ai]gpt-5").withApiKeyValue("sk-main");
        CharacterBackend sameProvider = new CharacterBackend()
                .withEnableEmotion((byte) 1)
                .withEmotionPublic((byte) 1)
                .withEmotionModelId("[open_ai]gpt-6-luna");
        assertTrue(EmotionApiHelper.isEmotionPublicAndReady(sameProvider, openAiTask, props));

        // Cross-provider without dedicated key -> NOT ready
        CharacterBackend crossProvider = new CharacterBackend()
                .withEnableEmotion((byte) 1)
                .withEmotionPublic((byte) 1)
                .withEmotionModelId("[dash_scope]decision-model");
        assertFalse(EmotionApiHelper.isEmotionReady(crossProvider, openAiTask, props));
    }

    @Test
    void telegramEmotionCardFormatsProgressBarsAndLocalizedLabels() {
        EmotionGuidanceRenderer renderer = new EmotionGuidanceRenderer(new EmotionGuidanceBundleLoader());
        ChatEmotionStateDTO dto = ChatEmotionStateDTO.initial(
                "chat-1",
                RoleProfileCatalog.defaultProfile(),
                EmotionGuidanceLang.TA,
                renderer.renderInitialDisplayExplanation(EmotionGuidanceLang.TA));

        String zhCard = EmotionCommand.formatEmotionCard(dto, "zh");
        assertTrue(zhCard.contains("情绪状态 · 冷静克制型"));
        assertTrue(zhCard.contains("多巴胺"));
        assertTrue(zhCard.contains("平和自然"));
        assertTrue(zhCard.contains("轻松开放"));
        assertTrue(zhCard.contains("初识阶段"));
        assertFalse(zhCard.contains("BASELINE_EASY"));
        assertFalse(zhCard.contains("EARLY_ACQUAINTANCE"));
        assertTrue(zhCard.contains("█████░░░░░ 0.48"));
        // Explanation stays in character language (Tamil)
        assertTrue(zhCard.contains("தற்போதைய மனநிலை"));

        String taCard = EmotionCommand.formatEmotionCard(dto, "ta");
        assertTrue(taCard.contains("உணர்ச்சி நிலை · அமைதியான மற்றும் கட்டுப்பாடான"));
        assertTrue(taCard.contains("டோபமைன்"));
        assertFalse(taCard.contains("BASELINE_EASY"));
    }

    @Test
    void p002_characterDetailsRedactsManagementFieldsForNonOwners() {
        fun.freechat.model.CharacterInfo info = new fun.freechat.model.CharacterInfo()
                .withCharacterId(1L)
                .withCharacterUid("uid-1")
                .withUserId("owner-1")
                .withName("PublicChar")
                .withVisibility("public")
                .withDraft("secret-draft");
        CharacterBackend backend = new CharacterBackend()
                .withBackendId("b-1")
                .withEnableEmotion((byte) 1)
                .withEmotionPublic((byte) 1)
                .withEmotionModelId("[dash_scope]decision-model")
                .withEmotionApiKeyName("owner-key")
                .withEmotionApiKeyValue("sk-1234567890")
                .withEmotionParams("{\"baseUrl\":\"https://ws-1.ap-southeast-1.maas.aliyuncs.com\"}");

        var publicDto = fun.freechat.api.dto.CharacterDetailsDTO.from(
                org.apache.commons.lang3.tuple.Triple.of(info, java.util.List.of("tag1"), java.util.List.of(backend)),
                false);
        assertEquals(null, publicDto.getDraft());
        assertEquals(1, publicDto.getBackends().size());
        var publicBackend = publicDto.getBackends().getFirst();
        assertTrue(Boolean.TRUE.equals(publicBackend.getEnableEmotion()));
        assertTrue(Boolean.TRUE.equals(publicBackend.getEmotionPublic()));
        assertEquals(null, publicBackend.getEmotionModelId());
        assertEquals(null, publicBackend.getEmotionApiKeyName());
        assertEquals(null, publicBackend.getEmotionApiKeyValue());
        assertEquals(null, publicBackend.getEmotionParams());

        var ownerDto = fun.freechat.api.dto.CharacterDetailsDTO.from(
                org.apache.commons.lang3.tuple.Triple.of(info, java.util.List.of("tag1"), java.util.List.of(backend)),
                true);
        assertEquals("secret-draft", ownerDto.getDraft());
        assertEquals(
                "[dash_scope]decision-model", ownerDto.getBackends().getFirst().getEmotionModelId());
        assertEquals("owner-key", ownerDto.getBackends().getFirst().getEmotionApiKeyName());
    }
}
