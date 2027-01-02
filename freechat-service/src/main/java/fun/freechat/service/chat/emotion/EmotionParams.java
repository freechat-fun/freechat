package fun.freechat.service.chat.emotion;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@JsonIgnoreProperties(ignoreUnknown = true)
public record EmotionParams(String baseUrl, String roleProfileId, String protocol, Integer timeoutMs) {

    public static final String PROTOCOL_AUTO = "auto";
    public static final String PROTOCOL_NATIVE_DECISION = "native_decision";
    public static final String PROTOCOL_OPENAI_CHAT_JSON = "openai_chat_json";

    public static EmotionParams empty() {
        return new EmotionParams(null, RoleProfileCatalog.DIRECT_SENSITIVE_ID, PROTOCOL_AUTO, null);
    }

    /**
     * Strict parser for save, import, and runtime readiness validation. Rejects malformed JSON,
     * wrong field types, unknown protocols, and unknown role profiles rather than silently falling
     * back to defaults.
     */
    public static EmotionParams parseStrict(String json, ObjectMapper mapper) {
        if (StringUtils.isBlank(json)) {
            return empty();
        }
        Map<String, Object> raw;
        try {
            raw = mapper.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid emotionParams JSON", e);
        }
        if (raw == null || raw.isEmpty()) {
            return empty();
        }

        String baseUrl = null;
        if (raw.containsKey("baseUrl") && raw.get("baseUrl") != null) {
            if (!(raw.get("baseUrl") instanceof String s)) {
                throw new IllegalArgumentException("emotionParams.baseUrl must be a string");
            }
            baseUrl = StringUtils.trimToNull(s);
        }

        String roleProfileId = RoleProfileCatalog.DIRECT_SENSITIVE_ID;
        if (raw.containsKey("roleProfileId") && raw.get("roleProfileId") != null) {
            if (!(raw.get("roleProfileId") instanceof String s)) {
                throw new IllegalArgumentException("emotionParams.roleProfileId must be a string");
            }
            String trimmed = s.trim();
            if (!trimmed.isEmpty()) {
                if (!RoleProfileCatalog.isSupported(trimmed)) {
                    throw new IllegalArgumentException("Unsupported emotion roleProfileId: " + trimmed);
                }
                roleProfileId = trimmed;
            }
        }

        String protocol = PROTOCOL_AUTO;
        if (raw.containsKey("protocol") && raw.get("protocol") != null) {
            if (!(raw.get("protocol") instanceof String s)) {
                throw new IllegalArgumentException("emotionParams.protocol must be a string");
            }
            protocol = normalizeProtocolStrict(s);
        }

        Integer timeoutMs = null;
        if (raw.containsKey("timeoutMs") && raw.get("timeoutMs") != null) {
            Object rawTimeout = raw.get("timeoutMs");
            if (rawTimeout instanceof Integer i) {
                timeoutMs = i;
            } else if (rawTimeout instanceof Long l && l >= Integer.MIN_VALUE && l <= Integer.MAX_VALUE) {
                timeoutMs = l.intValue();
            } else if (rawTimeout instanceof Number n
                    && Math.floor(n.doubleValue()) == n.doubleValue()
                    && n.doubleValue() >= Integer.MIN_VALUE
                    && n.doubleValue() <= Integer.MAX_VALUE) {
                timeoutMs = n.intValue();
            } else {
                throw new IllegalArgumentException("emotionParams.timeoutMs must be an integer");
            }
        }

        return new EmotionParams(baseUrl, roleProfileId, protocol, timeoutMs);
    }

    public static EmotionParams fromJson(String json, ObjectMapper mapper) {
        if (StringUtils.isBlank(json)) {
            return empty();
        }
        try {
            return parseStrict(json, mapper);
        } catch (Exception e) {
            return empty();
        }
    }

    public static String normalizeProtocolStrict(String raw) {
        if (StringUtils.isBlank(raw)) {
            return PROTOCOL_AUTO;
        }
        String norm = raw.trim().toLowerCase(Locale.ROOT);
        return switch (norm) {
            case PROTOCOL_AUTO -> PROTOCOL_AUTO;
            case PROTOCOL_NATIVE_DECISION, "systemone", "decision" -> PROTOCOL_NATIVE_DECISION;
            case PROTOCOL_OPENAI_CHAT_JSON, "chat_json" -> PROTOCOL_OPENAI_CHAT_JSON;
            default -> throw new IllegalArgumentException("Unsupported emotion protocol: " + raw);
        };
    }

    public static String normalizeProtocol(String raw) {
        if (StringUtils.isBlank(raw)) {
            return PROTOCOL_AUTO;
        }
        try {
            return normalizeProtocolStrict(raw);
        } catch (IllegalArgumentException e) {
            return PROTOCOL_AUTO;
        }
    }

    public String effectiveRoleProfileId() {
        return RoleProfileCatalog.resolve(roleProfileId).roleId();
    }

    public String effectiveProtocol() {
        return normalizeProtocol(protocol);
    }

    public Map<String, Object> asModelParameters() {
        Map<String, Object> map = new LinkedHashMap<>();
        if (StringUtils.isNotBlank(baseUrl)) {
            map.put("baseUrl", baseUrl.trim());
        }
        if (timeoutMs != null) {
            map.put("timeoutMs", timeoutMs);
        }
        return map;
    }

    /**
     * Whitelist-only export projection containing strictly known non-secret fields, with URL
     * userinfo/query/fragment stripped.
     */
    public Map<String, Object> toSafeExportMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        if (StringUtils.isNotBlank(baseUrl)) {
            String cleaned = EmotionEndpointValidator.sanitizeUrlForExport(baseUrl);
            if (StringUtils.isNotBlank(cleaned)) {
                map.put("baseUrl", cleaned);
            }
        }
        if (StringUtils.isNotBlank(roleProfileId)) {
            map.put("roleProfileId", effectiveRoleProfileId());
        }
        if (StringUtils.isNotBlank(protocol)) {
            map.put("protocol", effectiveProtocol());
        }
        if (timeoutMs != null) {
            map.put("timeoutMs", timeoutMs);
        }
        return map;
    }
}
