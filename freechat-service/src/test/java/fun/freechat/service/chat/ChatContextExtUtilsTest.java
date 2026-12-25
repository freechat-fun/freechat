package fun.freechat.service.chat;

import static org.junit.jupiter.api.Assertions.*;

import fun.freechat.service.common.EncryptionService;
import org.junit.jupiter.api.Test;

class ChatContextExtUtilsTest {

    private static final EncryptionService PREFIX_CRYPTO = new EncryptionService() {
        @Override
        public String encrypt(String plainText) {
            return plainText == null ? null : "ENC:" + plainText;
        }

        @Override
        public String decrypt(String cipherText) {
            if (cipherText == null) {
                return null;
            }
            return cipherText.startsWith("ENC:") ? cipherText.substring(4) : cipherText;
        }
    };

    @Test
    void mergeAndEncryptPreservesUnrelatedExtFieldsAndDecryptsCleanly() {
        String existing = "{\"theme\":\"dark\",\"customFlag\":true}";
        String incoming = ChatContextExtUtils.withImageApiKey(null, null, "sk-img-secret-123456");

        String persisted = ChatContextExtUtils.mergeAndEncryptForUpdate(existing, incoming, PREFIX_CRYPTO);
        assertNotNull(persisted);
        assertTrue(persisted.contains("\"theme\":\"dark\""));
        assertTrue(persisted.contains("\"customFlag\":true"));
        assertEquals("ENC:sk-img-secret-123456", ChatContextExtUtils.getImageApiKeyValue(persisted));

        String decrypted = ChatContextExtUtils.decryptImageApiKey(persisted, PREFIX_CRYPTO);
        assertEquals("sk-img-secret-123456", ChatContextExtUtils.getImageApiKeyValue(decrypted));

        String stripped = ChatContextExtUtils.stripImageApiKey(decrypted);
        assertNotNull(stripped);
        assertTrue(stripped.contains("\"theme\":\"dark\""));
        assertNull(ChatContextExtUtils.getImageApiKeyValue(stripped));
    }

    @Test
    void mergePreservesExistingEncryptedKeyWhenUnrelatedExtUpdatedAndClearsOnBlank() {
        String existingEncrypted = ChatContextExtUtils.encryptImageApiKey(
                ChatContextExtUtils.withImageApiKey("{\"note\":\"hi\"}", "my-img-key", "sk-img-999"), PREFIX_CRYPTO);

        // Updating unrelated ext without touching image keys preserves existing encrypted value & name
        String unrelatedUpdate = ChatContextExtUtils.mergeAndEncryptForUpdate(
                existingEncrypted, "{\"note\":\"updated\"}", PREFIX_CRYPTO);
        assertEquals("my-img-key", ChatContextExtUtils.getImageApiKeyName(unrelatedUpdate));
        assertEquals("ENC:sk-img-999", ChatContextExtUtils.getImageApiKeyValue(unrelatedUpdate));
        assertTrue(unrelatedUpdate.contains("\"note\":\"updated\""));

        // Explicitly clearing image key via blank string removes only the cleared key
        String clearValIncoming = ChatContextExtUtils.withImageApiKey(null, "", "");
        String afterClear =
                ChatContextExtUtils.mergeAndEncryptForUpdate(unrelatedUpdate, clearValIncoming, PREFIX_CRYPTO);
        assertNull(ChatContextExtUtils.getImageApiKeyName(afterClear));
        assertNull(ChatContextExtUtils.getImageApiKeyValue(afterClear));
        assertTrue(afterClear.contains("\"note\":\"updated\""));
    }

    @Test
    void stripReturnsNullWhenExtOnlyContainedImageKeyFields() {
        String onlyKey = ChatContextExtUtils.withImageApiKey(null, null, "sk-only");
        assertNull(ChatContextExtUtils.stripImageApiKey(onlyKey));
    }
}
