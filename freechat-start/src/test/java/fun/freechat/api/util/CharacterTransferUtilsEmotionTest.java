package fun.freechat.api.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fun.freechat.api.dto.CharacterBackendDTO;
import fun.freechat.api.dto.CharacterCreateDTO;
import fun.freechat.api.dto.conf.CharacterBackendConfigurationDTO;
import fun.freechat.api.dto.conf.CharacterConfigurationDTO;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class CharacterTransferUtilsEmotionTest {

    @Test
    void sanitizeStripsEmotionSecretsAndUrlCredentials() {
        CharacterBackendDTO dto = CharacterBackendDTO.builder()
                .enableEmotion(true)
                .emotionPublic(true)
                .emotionModelId("[dash_scope]decision-model")
                .emotionApiKeyName("my-dash-key")
                .emotionApiKeyValue("sk-super-secret")
                .emotionParams(
                        "{\"baseUrl\":\"https://user:pass@ws-1.ap-southeast-1.maas.aliyuncs.com/compatible-mode/v1?api_key=leak#frag\",\"roleProfileId\":\"slow_burn\",\"timeoutMs\":7000,\"extraSecret\":\"must-drop\"}")
                .build();

        CharacterTransferUtils.sanitize(dto);

        assertNull(dto.getEmotionApiKeyName());
        assertNull(dto.getEmotionApiKeyValue());
        assertEquals("[dash_scope]decision-model", dto.getEmotionModelId());
        assertTrue(Boolean.TRUE.equals(dto.getEmotionPublic()));
        assertNotNull(dto.getEmotionParams());
        assertFalse(dto.getEmotionParams().contains("user:pass"));
        assertFalse(dto.getEmotionParams().contains("api_key=leak"));
        assertFalse(dto.getEmotionParams().contains("frag"));
        assertFalse(dto.getEmotionParams().contains("extraSecret"));
        assertFalse(dto.getEmotionParams().contains("timeoutMs"));
        assertTrue(dto.getEmotionParams().contains("slow_burn"));
        assertTrue(dto.getEmotionParams().contains("https://ws-1.ap-southeast-1.maas.aliyuncs.com/compatible-mode/v1"));
    }

    @Test
    void validateForcesEnableEmotionFalseOnImportAndRejectsUnsafeParams() {
        CharacterBackendDTO validBackend = CharacterBackendDTO.builder()
                .enableEmotion(true)
                .emotionPublic(true)
                .emotionModelId("[open_ai]gpt-6-luna")
                .emotionParams("{\"roleProfileId\":\"direct_sensitive\",\"timeoutMs\":6000}")
                .build();
        CharacterConfigurationDTO conf = CharacterConfigurationDTO.builder()
                .character(CharacterCreateDTO.builder().name("Luna").build())
                .backends(List.of(CharacterBackendConfigurationDTO.builder()
                        .backend(validBackend)
                        .build()))
                .build();

        CharacterTransferUtils.validate(conf, Path.of("."));
        assertEquals(Boolean.FALSE, validBackend.getEnableEmotion());
        assertEquals(Boolean.TRUE, validBackend.getEmotionPublic());

        // Reject HTTP baseUrl on import
        CharacterBackendDTO badUrl = CharacterBackendDTO.builder()
                .enableEmotion(true)
                .emotionParams("{\"baseUrl\":\"http://evil.example.com/v1\"}")
                .build();
        CharacterConfigurationDTO badConf = CharacterConfigurationDTO.builder()
                .character(CharacterCreateDTO.builder().name("Luna").build())
                .backends(List.of(CharacterBackendConfigurationDTO.builder()
                        .backend(badUrl)
                        .build()))
                .build();
        assertThrows(ResponseStatusException.class, () -> CharacterTransferUtils.validate(badConf, Path.of(".")));

        // Reject unknown roleProfileId
        CharacterBackendDTO badRole = CharacterBackendDTO.builder()
                .emotionParams("{\"roleProfileId\":\"nonexistent_role\"}")
                .build();
        CharacterConfigurationDTO badRoleConf = CharacterConfigurationDTO.builder()
                .character(CharacterCreateDTO.builder().name("Luna").build())
                .backends(List.of(CharacterBackendConfigurationDTO.builder()
                        .backend(badRole)
                        .build()))
                .build();
        assertThrows(ResponseStatusException.class, () -> CharacterTransferUtils.validate(badRoleConf, Path.of(".")));
    }
}
