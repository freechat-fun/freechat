package fun.freechat.service.chat;

import fun.freechat.service.common.EncryptionService;
import fun.freechat.service.util.InfoUtils;
import org.apache.commons.lang3.StringUtils;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * Helper for storing chatter-level Image BYOK credentials inside {@code chat_context.ext} JSON
 * without requiring schema changes, while encrypting values at rest and masking/stripping them in DTOs.
 */
public final class ChatContextExtUtils {
    public static final String KEY_IMAGE_API_KEY_NAME = "imageApiKeyName";
    public static final String KEY_IMAGE_API_KEY_VALUE = "imageApiKeyValue";

    private static final ObjectMapper MAPPER = InfoUtils.defaultMapper();

    private ChatContextExtUtils() {}

    public static String getImageApiKeyName(String ext) {
        return readString(ext, KEY_IMAGE_API_KEY_NAME);
    }

    public static String getImageApiKeyValue(String ext) {
        return readString(ext, KEY_IMAGE_API_KEY_VALUE);
    }

    public static boolean hasImageApiKeyFields(String ext) {
        ObjectNode node = parseObject(ext);
        return node != null && (node.has(KEY_IMAGE_API_KEY_NAME) || node.has(KEY_IMAGE_API_KEY_VALUE));
    }

    /**
     * Merges optional {@code imageApiKeyName} / {@code imageApiKeyValue} updates onto {@code baseExt}.
     * {@code null} leaves that key untouched; empty/blank string removes it; non-blank sets it.
     */
    public static String withImageApiKey(String baseExt, String imageApiKeyName, String imageApiKeyValue) {
        if (imageApiKeyName == null && imageApiKeyValue == null) {
            return baseExt;
        }
        ObjectNode node = parseOrCreateObject(baseExt);
        if (imageApiKeyName != null) {
            if (StringUtils.isBlank(imageApiKeyName)) {
                node.putNull(KEY_IMAGE_API_KEY_NAME);
            } else {
                node.put(KEY_IMAGE_API_KEY_NAME, imageApiKeyName.trim());
            }
        }
        if (imageApiKeyValue != null) {
            if (StringUtils.isBlank(imageApiKeyValue)) {
                node.putNull(KEY_IMAGE_API_KEY_VALUE);
            } else {
                node.put(KEY_IMAGE_API_KEY_VALUE, imageApiKeyValue.trim());
            }
        }
        return node.toString();
    }

    /**
     * Preserves existing encrypted image credential fields from {@code existingExt} when an incoming
     * {@code updateExt} does not touch them, or encrypts newly supplied values when present.
     */
    public static String mergeAndEncryptForUpdate(
            String existingEncryptedExt, String incomingExt, EncryptionService encryptionService) {
        if (incomingExt == null) {
            return null;
        }
        ObjectNode incoming = parseOrCreateObject(incomingExt);
        ObjectNode existing = parseObject(existingEncryptedExt);

        boolean incomingOnlyImageKeys = !incoming.isEmpty()
                && incoming.propertyNames().stream()
                        .allMatch(k -> KEY_IMAGE_API_KEY_NAME.equals(k) || KEY_IMAGE_API_KEY_VALUE.equals(k));
        ObjectNode merged = incomingOnlyImageKeys && existing != null ? existing.deepCopy() : incoming.deepCopy();

        if (incoming.has(KEY_IMAGE_API_KEY_VALUE)) {
            JsonNode valNode = incoming.get(KEY_IMAGE_API_KEY_VALUE);
            if (valNode == null || valNode.isNull() || StringUtils.isBlank(valNode.asText(""))) {
                merged.remove(KEY_IMAGE_API_KEY_VALUE);
            } else {
                merged.put(KEY_IMAGE_API_KEY_VALUE, encryptionService.encrypt(valNode.asText()));
            }
        } else if (existing != null && existing.has(KEY_IMAGE_API_KEY_VALUE)) {
            merged.set(KEY_IMAGE_API_KEY_VALUE, existing.get(KEY_IMAGE_API_KEY_VALUE));
        }

        if (incoming.has(KEY_IMAGE_API_KEY_NAME)) {
            JsonNode nameNode = incoming.get(KEY_IMAGE_API_KEY_NAME);
            if (nameNode == null || nameNode.isNull() || StringUtils.isBlank(nameNode.asText(""))) {
                merged.remove(KEY_IMAGE_API_KEY_NAME);
            } else {
                merged.put(KEY_IMAGE_API_KEY_NAME, nameNode.asText().trim());
            }
        } else if (existing != null && existing.has(KEY_IMAGE_API_KEY_NAME)) {
            merged.set(KEY_IMAGE_API_KEY_NAME, existing.get(KEY_IMAGE_API_KEY_NAME));
        }

        return merged.toString();
    }

    public static String encryptImageApiKey(String ext, EncryptionService encryptionService) {
        if (StringUtils.isBlank(ext)) {
            return ext;
        }
        ObjectNode node = parseObject(ext);
        if (node == null || !node.has(KEY_IMAGE_API_KEY_VALUE)) {
            return ext;
        }
        String raw = readString(node, KEY_IMAGE_API_KEY_VALUE);
        if (StringUtils.isBlank(raw)) {
            node.remove(KEY_IMAGE_API_KEY_VALUE);
        } else {
            node.put(KEY_IMAGE_API_KEY_VALUE, encryptionService.encrypt(raw));
        }
        return node.toString();
    }

    public static String decryptImageApiKey(String ext, EncryptionService encryptionService) {
        if (StringUtils.isBlank(ext)) {
            return ext;
        }
        ObjectNode node = parseObject(ext);
        if (node == null || !node.has(KEY_IMAGE_API_KEY_VALUE)) {
            return ext;
        }
        String encrypted = readString(node, KEY_IMAGE_API_KEY_VALUE);
        if (StringUtils.isBlank(encrypted)) {
            node.remove(KEY_IMAGE_API_KEY_VALUE);
        } else {
            node.put(KEY_IMAGE_API_KEY_VALUE, encryptionService.decrypt(encrypted));
        }
        return node.toString();
    }

    /** Strips internal image API key fields before returning {@code ext} in API DTOs. */
    public static String stripImageApiKey(String ext) {
        if (StringUtils.isBlank(ext)) {
            return ext;
        }
        ObjectNode node = parseObject(ext);
        if (node == null || (!node.has(KEY_IMAGE_API_KEY_NAME) && !node.has(KEY_IMAGE_API_KEY_VALUE))) {
            return ext;
        }
        node.remove(KEY_IMAGE_API_KEY_NAME);
        node.remove(KEY_IMAGE_API_KEY_VALUE);
        return node.isEmpty() ? null : node.toString();
    }

    private static String readString(String ext, String key) {
        ObjectNode node = parseObject(ext);
        return node == null ? null : readString(node, key);
    }

    private static String readString(ObjectNode node, String key) {
        JsonNode value = node.get(key);
        if (value == null || value.isNull() || !value.isTextual()) {
            return null;
        }
        return StringUtils.trimToNull(value.textValue());
    }

    private static ObjectNode parseObject(String json) {
        if (StringUtils.isBlank(json)) {
            return null;
        }
        try {
            JsonNode root = MAPPER.readTree(json);
            return root instanceof ObjectNode obj ? obj : null;
        } catch (JacksonException ignored) {
            return null;
        }
    }

    private static ObjectNode parseOrCreateObject(String json) {
        ObjectNode parsed = parseObject(json);
        return parsed != null ? parsed : MAPPER.createObjectNode();
    }
}
