package fun.freechat.api.dto;

import fun.freechat.model.ChatEmotionState;
import fun.freechat.service.chat.emotion.BondStage;
import fun.freechat.service.chat.emotion.BoundaryGuardLevel;
import fun.freechat.service.chat.emotion.DriveCode;
import fun.freechat.service.chat.emotion.EmotionGuidanceLang;
import fun.freechat.service.chat.emotion.EmotionVector;
import fun.freechat.service.chat.emotion.EncodeStatus;
import fun.freechat.service.chat.emotion.HormoneKey;
import fun.freechat.service.chat.emotion.RelationalLedgerVector;
import fun.freechat.service.chat.emotion.RoleProfileConfig;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.time.ZoneOffset;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Schema(description = "Public virtual character emotion state snapshot for a chat session")
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatEmotionStateDTO extends TraceableDTO {

    @Schema(description = "Chat session identifier")
    private String chatId;

    @Schema(description = "Emotion state lifecycle status: INITIAL | READY | DEGRADED")
    private String status;

    @Schema(description = "State generation counter incremented on reset or rollback")
    private Long generation;

    @Schema(description = "Optimistic lock version")
    private Long version;

    @Schema(description = "Active role personality preset identifier")
    private String roleProfileId;

    @Schema(description = "Completed emotion turn index")
    private Integer turnIndex;

    @Schema(description = "Last committed assistant chat_history id")
    private Long lastCommittedMessageId;

    @Schema(description = "ISO-8601 UTC timestamp of the last emotion turn")
    private String lastTurnAt;

    @Schema(description = "Display dopamine level [0, 1]")
    private Double dopamine;

    @Schema(description = "Display cortisol (stress) level [0, 1]")
    private Double cortisol;

    @Schema(description = "Display oxytocin (warmth/closeness) level [0, 1]")
    private Double oxytocin;

    @Schema(description = "Display arousal (emotional energy) level [0, 1]")
    private Double arousal;

    @Schema(description = "Display attachment gap (felt distance) level [0, 1]")
    private Double attachmentGap;

    @Schema(description = "Display self-worth level [0, 1]")
    private Double selfWorth;

    @Schema(description = "Long-term relationship stage: EARLY_ACQUAINTANCE | FAMILIAR_CLOSENESS | DEEP_BOND")
    private String bondStage;

    @Schema(description = "Primary imbalanced hormone key")
    private String primaryImbalanceKey;

    @Schema(description = "Active internal drive code")
    private String activeDriveCode;

    @Schema(description = "Active boundary guard level")
    private String boundaryGuardLevel;

    @Schema(description = "Language code of displayExplanation (en | zh | ja | ta)")
    private String guidanceLang;

    @Schema(description = "Sanitized user-facing natural-language explanation (no internal prompt instructions)")
    private String displayExplanation;

    @Schema(description = "Overall stimulus summary for the latest turn")
    private String stimulusInterpretation;

    @Schema(
            description =
                    "Last stimulus encode status: OK | FALLBACK_TIMEOUT | FALLBACK_ERROR | FALLBACK_INVALID | SKIPPED")
    private String lastEncodeStatus;

    @Schema(description = "Whether the latest turn was intercepted by the safety gate")
    private Boolean safetyIntercepted;

    public static ChatEmotionStateDTO initial(
            String chatId, RoleProfileConfig role, EmotionGuidanceLang lang, String initialExplanation) {
        EmotionVector base = role.baseline();
        RelationalLedgerVector rel = role.initialRelational();
        return ChatEmotionStateDTO.builder()
                .chatId(chatId)
                .status("INITIAL")
                .generation(0L)
                .version(0L)
                .roleProfileId(role.roleId())
                .turnIndex(0)
                .lastCommittedMessageId(null)
                .lastTurnAt(null)
                .dopamine(base.dopamine())
                .cortisol(base.cortisol())
                .oxytocin(base.oxytocin())
                .arousal(base.arousal())
                .attachmentGap(base.attachmentGap())
                .selfWorth(base.selfWorth())
                .bondStage(rel.bondStage().name())
                .primaryImbalanceKey(HormoneKey.DOPAMINE.code())
                .activeDriveCode(DriveCode.BASELINE_EASY.name())
                .boundaryGuardLevel(BoundaryGuardLevel.OPEN.name())
                .guidanceLang(lang.code())
                .displayExplanation(initialExplanation)
                .stimulusInterpretation(null)
                .lastEncodeStatus(EncodeStatus.OK.name())
                .safetyIntercepted(false)
                .build();
    }

    public static ChatEmotionStateDTO from(ChatEmotionState state, RoleProfileConfig role) {
        int turnIdx = state.getTurnIndex() != null ? state.getTurnIndex() : 0;
        EncodeStatus encStatus = EncodeStatus.fromCode(state.getLastEncodeStatus());
        String status = turnIdx <= 0 ? "INITIAL" : (encStatus.isDegraded() ? "DEGRADED" : "READY");
        double bondIntimacy = state.getBondIntimacy() != null
                ? state.getBondIntimacy().doubleValue()
                : role.initialRelational().bondIntimacy();
        Instant lastTurn = state.getLastTurnAt() != null ? state.getLastTurnAt().toInstant(ZoneOffset.UTC) : null;
        return ChatEmotionStateDTO.builder()
                .chatId(state.getChatId())
                .status(status)
                .generation(state.getGeneration())
                .version(state.getVersion())
                .roleProfileId(state.getRoleProfileId())
                .turnIndex(turnIdx)
                .lastCommittedMessageId(state.getLastCommittedMessageId())
                .lastTurnAt(lastTurn != null ? lastTurn.toString() : null)
                .dopamine(val(state.getDisplayDopamine(), role.baseline().dopamine()))
                .cortisol(val(state.getDisplayCortisol(), role.baseline().cortisol()))
                .oxytocin(val(state.getDisplayOxytocin(), role.baseline().oxytocin()))
                .arousal(val(state.getDisplayArousal(), role.baseline().arousal()))
                .attachmentGap(
                        val(state.getDisplayAttachmentGap(), role.baseline().attachmentGap()))
                .selfWorth(val(state.getDisplaySelfWorth(), role.baseline().selfWorth()))
                .bondStage(BondStage.fromBondIntimacy(bondIntimacy).name())
                .primaryImbalanceKey(state.getPrimaryImbalanceKey())
                .activeDriveCode(state.getActiveDriveCode())
                .boundaryGuardLevel(state.getBoundaryGuardLevel())
                .guidanceLang(state.getGuidanceLang())
                .displayExplanation(state.getDisplayExplanation())
                .stimulusInterpretation(state.getStimulusInterpretation())
                .lastEncodeStatus(encStatus.name())
                .safetyIntercepted(state.getSafetyIntercepted() != null && state.getSafetyIntercepted() == (byte) 1)
                .build();
    }

    private static double val(java.math.BigDecimal bd, double fallback) {
        return bd != null ? bd.doubleValue() : fallback;
    }
}
