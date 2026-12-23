package fun.freechat.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Schema(description = "Explicit approval/rejection decision for a paused task tool call")
@Data
public class ToolApprovalDecisionDTO {
    @Schema(
            description = "SHA-256 approval hash binding tool arguments, identity, and expiry",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank
    @Size(min = 64, max = 64)
    private String approvalHash;

    @Schema(description = "true to approve, false to reject", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull
    private Boolean approved;
}
