package fun.freechat.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "Independent realtime Live control command")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LiveControlRequestDTO {
    @Schema(description = "Idempotent command identifier")
    private String commandId;

    @Schema(description = "Expected Live connection generation")
    private long connectionGeneration;

    @Schema(
            description = "Independent action: stopPlayback | cancelTask | modifyTask | mute | video | screen | close",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank
    private String action;

    @Schema(description = "Toggle flag for mute / video / screen")
    private Boolean enabled;

    @Schema(description = "Target background task runId for cancelTask / modifyTask / close(CANCEL)")
    private String targetTaskRunId;

    @Schema(description = "Expected targetVersion for cancelTask / modifyTask")
    private Long expectedTargetVersion;

    @Schema(description = "New goal text for modifyTask")
    private String newGoal;

    @Schema(description = "Background task policy on close: CONTINUE | CANCEL")
    private String backgroundPolicy;
}
