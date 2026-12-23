package fun.freechat.api.dto;

import fun.freechat.service.chat.harness.ConversationCoordinator;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.ZoneOffset;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "Durable chat run snapshot")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RunSnapshotDTO {
    private String runId;
    private String chatId;
    private Long generation;
    private String driver;
    private String state;
    private String phase;
    private Long targetVersion;

    @Schema(description = "Latest committed durable event sequence as a decimal string")
    private String lastSeq;

    private Long resultMessageId;
    private String errorCode;
    private boolean streamBufferUnavailable;
    private Long completedAtMs;

    public static RunSnapshotDTO from(ConversationCoordinator.RunSnapshot snapshot) {
        return RunSnapshotDTO.builder()
                .runId(snapshot.runId())
                .chatId(snapshot.chatId())
                .generation(snapshot.generation())
                .driver(snapshot.driver())
                .state(snapshot.state())
                .phase(snapshot.phase())
                .targetVersion(snapshot.targetVersion())
                .lastSeq(String.valueOf(snapshot.lastSeq()))
                .resultMessageId(snapshot.resultMessageId())
                .errorCode(snapshot.errorCode())
                .streamBufferUnavailable(snapshot.streamBufferUnavailable())
                .completedAtMs(
                        snapshot.completedAt() == null
                                ? null
                                : snapshot.completedAt()
                                        .toInstant(ZoneOffset.UTC)
                                        .toEpochMilli())
                .build();
    }
}
