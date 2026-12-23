package fun.freechat.api.dto;

import fun.freechat.model.ChatRunRecord;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "Detached background task snapshot (HTTP 202)")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskDTO {
    private String runId;
    private String chatId;
    private Long generation;
    private String state;
    private String phase;
    private Long targetVersion;
    private String lastSeq;
    private boolean created;

    public static TaskDTO from(ChatRunRecord run, boolean created) {
        return TaskDTO.builder()
                .runId(run.getRunId())
                .chatId(run.getChatId())
                .generation(run.getGeneration())
                .state(run.getState())
                .phase(run.getPhase())
                .targetVersion(run.getTargetVersion())
                .lastSeq(String.valueOf(run.getLastSeq() == null ? 0L : run.getLastSeq()))
                .created(created)
                .build();
    }
}
