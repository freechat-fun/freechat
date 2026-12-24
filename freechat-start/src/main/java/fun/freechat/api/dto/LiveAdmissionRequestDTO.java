package fun.freechat.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "Request to admit and connect a realtime Live session")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LiveAdmissionRequestDTO {
    @Schema(description = "Idempotent client request identifier", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank
    @Size(max = 64)
    private String clientRequestId;

    @Schema(description = "User media consent version", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank
    @Size(max = 64)
    private String consentVersion;

    @Schema(description = "Requested mode: audio | video | screen")
    private String mode;

    @Schema(description = "WebRTC offer SDP from browser")
    private String offerSdp;

    @Schema(description = "Enable audio input (default true)")
    private Boolean audioInput;

    @Schema(description = "Enable camera video input")
    private Boolean videoInput;

    @Schema(description = "Enable screen share input")
    private Boolean screenInput;
}
