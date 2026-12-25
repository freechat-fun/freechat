package fun.freechat.api.dto;

import fun.freechat.service.chat.live.LiveCoordinator;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(
        description =
                "Admitted realtime Live session and short-lived connection material (never contains long-lived API keys)")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LiveAdmissionDTO {
    private String liveId;
    private String runId;
    private String chatId;
    private long generation;
    private long connectionGeneration;
    private String provider;
    private String modelId;
    private String state;
    private String billingMode;
    private BigDecimal reservedSliceSeconds;
    private Instant deadline;
    private String answerSdp;
    private String ephemeralToken;
    private String wsUrl;
    private Map<String, Object> sessionConfig;
    private Instant tokenExpiresAt;
    private boolean sidebandActive;
    private boolean reused;

    public static LiveAdmissionDTO from(LiveCoordinator.LiveAdmissionResult result) {
        var material = result.clientMaterial();
        return LiveAdmissionDTO.builder()
                .liveId(result.liveId())
                .runId(result.runId())
                .chatId(result.chatId())
                .generation(result.generation())
                .connectionGeneration(result.connectionGeneration())
                .provider(result.provider())
                .modelId(result.modelId())
                .state(result.state().name())
                .billingMode(result.billingMode().name())
                .reservedSliceSeconds(result.reservedSliceSeconds())
                .deadline(result.deadline())
                .answerSdp(material == null ? null : material.answerSdp())
                .ephemeralToken(material == null ? null : material.ephemeralToken())
                .wsUrl(material == null ? null : material.wsUrl())
                .sessionConfig(material == null ? null : material.sessionConfig())
                .tokenExpiresAt(material == null ? null : material.expiresAt())
                .sidebandActive(material != null && material.sidebandActive())
                .reused(result.reused())
                .build();
    }
}
