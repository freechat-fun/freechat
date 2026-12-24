package fun.freechat.api.dto;

import fun.freechat.service.chat.MemoryUsage;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import lombok.*;

@Schema(description = "Memory usage information")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true)
public class MemoryUsageDTO extends TraceableDTO {
    @Schema(description = "Messages usage information")
    private Long messageUsage;

    @Schema(description = "Token usage information")
    private TokenUsageDTO tokenUsage;

    @Schema(description = "Realtime Live usage in seconds for this chat")
    private BigDecimal liveUsageSeconds;

    public static MemoryUsageDTO from(MemoryUsage memoryUsage) {
        return from(memoryUsage, null);
    }

    public static MemoryUsageDTO from(MemoryUsage memoryUsage, BigDecimal liveUsageSeconds) {
        var builder = MemoryUsageDTO.builder().liveUsageSeconds(liveUsageSeconds);
        return memoryUsage == null
                ? builder.build()
                : builder.messageUsage(memoryUsage.messageUsage())
                        .tokenUsage(TokenUsageDTO.from(memoryUsage.tokenUsage()))
                        .build();
    }
}
