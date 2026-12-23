package fun.freechat.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Schema(description = "Create detached background task request")
@Data
public class TaskCreateDTO {
    @Schema(description = "Idempotency key scoped by (chatId, generation)", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank
    @Size(max = 64)
    private String clientRequestId;

    @Schema(description = "Task goal description", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank
    @Size(max = 8192)
    private String goal;

    @Schema(description = "Optional causal foreground run UUID")
    @Size(max = 36)
    private String causalRunId;
}
