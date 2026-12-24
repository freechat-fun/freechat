package fun.freechat.api.dto;

import fun.freechat.service.chat.live.LiveCapabilityCatalog;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "Realtime Live model capability descriptor")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LiveModelCapabilityDTO {
    @Schema(description = "Model identifier (ModelType.LIVE)")
    private String modelId;

    @Schema(description = "Model provider")
    private String provider;

    @Schema(description = "Model display name")
    private String name;

    @Schema(description = "Model type (live)")
    private String type;

    @Schema(description = "Default HTTPS API baseUrl for this provider")
    private String defaultBaseUrl;

    @Schema(description = "Whether audio input is supported")
    private boolean supportsAudioInput;

    @Schema(description = "Whether camera video input is supported")
    private boolean supportsVideoInput;

    @Schema(description = "Whether screen share input is supported")
    private boolean supportsScreenShare;

    @Schema(description = "Whether client delegation is supported")
    private boolean supportsClientDelegation;

    @Schema(description = "Available voices with language tags")
    private List<VoiceOptionDTO> voices;

    @Schema(description = "Supported speechEagerness options: low | medium | high")
    private List<String> speechEagernessOptions;

    @Schema(description = "Default voice identifier")
    private String defaultVoice;

    @Schema(description = "Default speechEagerness")
    private String defaultSpeechEagerness;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class VoiceOptionDTO {
        private String id;
        private String name;
        private List<String> languages;
        private String description;
    }

    public static LiveModelCapabilityDTO from(LiveCapabilityCatalog.LiveModelCapability cap) {
        return LiveModelCapabilityDTO.builder()
                .modelId(cap.modelId())
                .provider(cap.provider())
                .name(cap.name())
                .type(cap.type())
                .defaultBaseUrl(cap.defaultBaseUrl())
                .supportsAudioInput(cap.supportsAudioInput())
                .supportsVideoInput(cap.supportsVideoInput())
                .supportsScreenShare(cap.supportsScreenShare())
                .supportsClientDelegation(cap.supportsClientDelegation())
                .voices(cap.voices().stream()
                        .map(v -> VoiceOptionDTO.builder()
                                .id(v.id())
                                .name(v.name())
                                .languages(v.languages())
                                .description(v.description())
                                .build())
                        .toList())
                .speechEagernessOptions(cap.speechEagernessOptions())
                .defaultVoice(cap.defaultVoice())
                .defaultSpeechEagerness(cap.defaultSpeechEagerness())
                .build();
    }
}
