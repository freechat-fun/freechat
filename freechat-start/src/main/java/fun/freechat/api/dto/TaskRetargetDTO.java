package fun.freechat.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Schema(description = "Retarget an active background task with optimistic targetVersion fencing")
@Data
public class TaskRetargetDTO {
    @Schema(description = "Expected current targetVersion", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull
    @Positive
    private Long expectedTargetVersion;

    @Schema(description = "Updated task goal", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank
    @Size(max = 8192)
    private String goal;
}
