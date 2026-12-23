package fun.freechat.api.dto;

import fun.freechat.model.ChatRunRecord;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "Durable chat run admission response (HTTP 202)")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RunAdmissionDTO {
    private String runId;
    private String chatId;
    private Long generation;
    private String driver;
    private String state;
    private Long targetVersion;

    @Schema(description = "Latest committed durable event sequence as a decimal string")
    private String lastSeq;

    private boolean created;

    public static RunAdmissionDTO from(ChatRunRecord run, boolean created) {
        return RunAdmissionDTO.builder()
                .runId(run.getRunId())
                .chatId(run.getChatId())
                .generation(run.getGeneration())
                .driver(run.getDriver())
                .state(run.getState())
                .targetVersion(run.getTargetVersion())
                .lastSeq(String.valueOf(run.getLastSeq() == null ? 0L : run.getLastSeq()))
                .created(created)
                .build();
    }
}
