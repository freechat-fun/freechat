package fun.freechat.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Schema(description = "Cooperative run cancellation request")
@Data
public class RunCancelDTO {
    @Schema(description = "Expected run targetVersion for optimistic fencing")
    @Positive
    private Long expectedTargetVersion;
}
