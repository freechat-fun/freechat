package fun.freechat.service.chat.live;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import fun.freechat.service.util.InfoUtils;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;

/**
 * Controlled schema for {@code character_backend.live_params} JSON (§5 / §13).
 * {@code videoRequiresByok} defaults to {@code true} to isolate creator trial cost from high-cost video/screen input.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record LiveParams(
        String baseUrl,
        String voice,
        String speechEagerness,
        Boolean enableVideoInput,
        Boolean enableScreenShare,
        Boolean videoRequiresByok,
        Integer idleTimeoutSeconds) {

    public static final Set<String> VALID_SPEECH_EAGERNESS = Set.of("low", "medium", "high");
    public static final String DEFAULT_SPEECH_EAGERNESS = "medium";
    public static final int DEFAULT_IDLE_TIMEOUT_SECONDS = 120;

    public static LiveParams empty() {
        return new LiveParams(null, null, DEFAULT_SPEECH_EAGERNESS, false, false, true, DEFAULT_IDLE_TIMEOUT_SECONDS);
    }

    public static LiveParams parse(String json) {
        if (StringUtils.isBlank(json)) {
            return empty();
        }
        try {
            LiveParams raw = InfoUtils.defaultMapper().readValue(json, LiveParams.class);
            if (raw == null) {
                return empty();
            }
            return raw.normalized();
        } catch (Exception e) {
            throw LiveException.badRequest("LIVE_PARAMS_INVALID", "Invalid liveParams JSON: " + e.getMessage());
        }
    }

    public LiveParams normalized() {
        String eagerness = StringUtils.isBlank(speechEagerness)
                ? DEFAULT_SPEECH_EAGERNESS
                : speechEagerness.trim().toLowerCase();
        if (!VALID_SPEECH_EAGERNESS.contains(eagerness)) {
            throw LiveException.badRequest("LIVE_PARAMS_INVALID", "speechEagerness must be one of low, medium, high");
        }
        int idle = idleTimeoutSeconds == null ? DEFAULT_IDLE_TIMEOUT_SECONDS : idleTimeoutSeconds;
        if (idle < 10 || idle > 900) {
            throw LiveException.badRequest("LIVE_PARAMS_INVALID", "idleTimeoutSeconds must be between 10 and 900");
        }
        return new LiveParams(
                StringUtils.trimToNull(baseUrl),
                StringUtils.trimToNull(voice),
                eagerness,
                Boolean.TRUE.equals(enableVideoInput),
                Boolean.TRUE.equals(enableScreenShare),
                videoRequiresByok == null || Boolean.TRUE.equals(videoRequiresByok),
                idle);
    }

    public boolean videoInputAllowed() {
        return Boolean.TRUE.equals(enableVideoInput);
    }

    public boolean screenShareAllowed() {
        return Boolean.TRUE.equals(enableScreenShare);
    }

    public boolean videoRequiresByokEffective() {
        return videoRequiresByok == null || Boolean.TRUE.equals(videoRequiresByok);
    }

    public String toJson() {
        return InfoUtils.toJsonString(this);
    }
}
