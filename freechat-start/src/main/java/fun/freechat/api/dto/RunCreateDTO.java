package fun.freechat.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Schema(description = "Durable v3 chat run creation request")
@Data
public class RunCreateDTO {
    @Schema(description = "Idempotency key scoped by (chatId, generation)", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank
    @Size(max = 64)
    private String clientRequestId;

    @Schema(description = "Chat message payload", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull
    @Valid
    private ChatMessageDTO message;
}
