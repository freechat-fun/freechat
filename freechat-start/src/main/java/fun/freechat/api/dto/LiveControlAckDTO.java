package fun.freechat.api.dto;

import fun.freechat.service.chat.live.LiveCoordinator;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "Live control command acknowledgement")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LiveControlAckDTO {
    private String liveId;
    private long connectionGeneration;
    private String action;
    private boolean accepted;
    private String state;
    private String detail;

    public static LiveControlAckDTO from(LiveCoordinator.ControlResult result) {
        return LiveControlAckDTO.builder()
                .liveId(result.liveId())
                .connectionGeneration(result.connectionGeneration())
                .action(result.action().name())
                .accepted(result.accepted())
                .state(result.state())
                .detail(result.detail())
                .build();
    }
}
