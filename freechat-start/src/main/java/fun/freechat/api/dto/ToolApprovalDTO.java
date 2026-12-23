package fun.freechat.api.dto;

import fun.freechat.service.chat.harness.TaskCoordinator;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "Tool approval decision result")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ToolApprovalDTO {
    private String toolCallId;
    private String runId;
    private Long targetVersion;
    private String approvalState;
    private String toolCallState;
    private boolean runResumed;

    public static ToolApprovalDTO from(TaskCoordinator.ApprovalOutcome outcome) {
        return ToolApprovalDTO.builder()
                .toolCallId(outcome.toolCallId())
                .runId(outcome.runId())
                .targetVersion(outcome.targetVersion())
                .approvalState(outcome.approvalState())
                .toolCallState(outcome.toolCallState())
                .runResumed(outcome.runResumed())
                .build();
    }
}
