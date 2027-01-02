package fun.freechat.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ChatEmotionHistory implements Serializable {
    private Long id;

    private String chatId;

    private Long generation;

    private Integer turnIndex;

    private Long chatHistoryId;

    private String requestId;

    private Byte active;

    private String roleProfileId;

    private LocalDateTime turnAt;

    private BigDecimal hoursSinceLast;

    private String encodeStatus;

    private BigDecimal relationalOxytocinBoost;

    private String primaryImbalanceKey;

    private BigDecimal tensionEnergy;

    private String activeDriveCode;

    private String boundaryGuardLevel;

    private BigDecimal catharsisRelief;

    private Byte safetyIntercepted;

    private String interceptReason;

    private String decisionModelId;

    private Integer decisionLatencyMs;

    private String guidanceLang;

    private LocalDateTime gmtCreate;

    private String stateBeforeJson;

    private String stateDecayJson;

    private String stimulusJson;

    private String stateFastAfterJson;

    private String stateAfterJson;

    private String statePostReplyJson;

    private String driftJson;

    private String relationalBeforeJson;

    private String relationalAfterJson;

    private String displayExplanation;

    private String stimulusInterpretation;

    private static final long serialVersionUID = 1L;

    public Long getId() {
        return id;
    }

    public ChatEmotionHistory withId(Long id) {
        this.setId(id);
        return this;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getChatId() {
        return chatId;
    }

    public ChatEmotionHistory withChatId(String chatId) {
        this.setChatId(chatId);
        return this;
    }

    public void setChatId(String chatId) {
        this.chatId = chatId;
    }

    public Long getGeneration() {
        return generation;
    }

    public ChatEmotionHistory withGeneration(Long generation) {
        this.setGeneration(generation);
        return this;
    }

    public void setGeneration(Long generation) {
        this.generation = generation;
    }

    public Integer getTurnIndex() {
        return turnIndex;
    }

    public ChatEmotionHistory withTurnIndex(Integer turnIndex) {
        this.setTurnIndex(turnIndex);
        return this;
    }

    public void setTurnIndex(Integer turnIndex) {
        this.turnIndex = turnIndex;
    }

    public Long getChatHistoryId() {
        return chatHistoryId;
    }

    public ChatEmotionHistory withChatHistoryId(Long chatHistoryId) {
        this.setChatHistoryId(chatHistoryId);
        return this;
    }

    public void setChatHistoryId(Long chatHistoryId) {
        this.chatHistoryId = chatHistoryId;
    }

    public String getRequestId() {
        return requestId;
    }

    public ChatEmotionHistory withRequestId(String requestId) {
        this.setRequestId(requestId);
        return this;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    public Byte getActive() {
        return active;
    }

    public ChatEmotionHistory withActive(Byte active) {
        this.setActive(active);
        return this;
    }

    public void setActive(Byte active) {
        this.active = active;
    }

    public String getRoleProfileId() {
        return roleProfileId;
    }

    public ChatEmotionHistory withRoleProfileId(String roleProfileId) {
        this.setRoleProfileId(roleProfileId);
        return this;
    }

    public void setRoleProfileId(String roleProfileId) {
        this.roleProfileId = roleProfileId;
    }

    public LocalDateTime getTurnAt() {
        return turnAt;
    }

    public ChatEmotionHistory withTurnAt(LocalDateTime turnAt) {
        this.setTurnAt(turnAt);
        return this;
    }

    public void setTurnAt(LocalDateTime turnAt) {
        this.turnAt = turnAt;
    }

    public BigDecimal getHoursSinceLast() {
        return hoursSinceLast;
    }

    public ChatEmotionHistory withHoursSinceLast(BigDecimal hoursSinceLast) {
        this.setHoursSinceLast(hoursSinceLast);
        return this;
    }

    public void setHoursSinceLast(BigDecimal hoursSinceLast) {
        this.hoursSinceLast = hoursSinceLast;
    }

    public String getEncodeStatus() {
        return encodeStatus;
    }

    public ChatEmotionHistory withEncodeStatus(String encodeStatus) {
        this.setEncodeStatus(encodeStatus);
        return this;
    }

    public void setEncodeStatus(String encodeStatus) {
        this.encodeStatus = encodeStatus;
    }

    public BigDecimal getRelationalOxytocinBoost() {
        return relationalOxytocinBoost;
    }

    public ChatEmotionHistory withRelationalOxytocinBoost(BigDecimal relationalOxytocinBoost) {
        this.setRelationalOxytocinBoost(relationalOxytocinBoost);
        return this;
    }

    public void setRelationalOxytocinBoost(BigDecimal relationalOxytocinBoost) {
        this.relationalOxytocinBoost = relationalOxytocinBoost;
    }

    public String getPrimaryImbalanceKey() {
        return primaryImbalanceKey;
    }

    public ChatEmotionHistory withPrimaryImbalanceKey(String primaryImbalanceKey) {
        this.setPrimaryImbalanceKey(primaryImbalanceKey);
        return this;
    }

    public void setPrimaryImbalanceKey(String primaryImbalanceKey) {
        this.primaryImbalanceKey = primaryImbalanceKey;
    }

    public BigDecimal getTensionEnergy() {
        return tensionEnergy;
    }

    public ChatEmotionHistory withTensionEnergy(BigDecimal tensionEnergy) {
        this.setTensionEnergy(tensionEnergy);
        return this;
    }

    public void setTensionEnergy(BigDecimal tensionEnergy) {
        this.tensionEnergy = tensionEnergy;
    }

    public String getActiveDriveCode() {
        return activeDriveCode;
    }

    public ChatEmotionHistory withActiveDriveCode(String activeDriveCode) {
        this.setActiveDriveCode(activeDriveCode);
        return this;
    }

    public void setActiveDriveCode(String activeDriveCode) {
        this.activeDriveCode = activeDriveCode;
    }

    public String getBoundaryGuardLevel() {
        return boundaryGuardLevel;
    }

    public ChatEmotionHistory withBoundaryGuardLevel(String boundaryGuardLevel) {
        this.setBoundaryGuardLevel(boundaryGuardLevel);
        return this;
    }

    public void setBoundaryGuardLevel(String boundaryGuardLevel) {
        this.boundaryGuardLevel = boundaryGuardLevel;
    }

    public BigDecimal getCatharsisRelief() {
        return catharsisRelief;
    }

    public ChatEmotionHistory withCatharsisRelief(BigDecimal catharsisRelief) {
        this.setCatharsisRelief(catharsisRelief);
        return this;
    }

    public void setCatharsisRelief(BigDecimal catharsisRelief) {
        this.catharsisRelief = catharsisRelief;
    }

    public Byte getSafetyIntercepted() {
        return safetyIntercepted;
    }

    public ChatEmotionHistory withSafetyIntercepted(Byte safetyIntercepted) {
        this.setSafetyIntercepted(safetyIntercepted);
        return this;
    }

    public void setSafetyIntercepted(Byte safetyIntercepted) {
        this.safetyIntercepted = safetyIntercepted;
    }

    public String getInterceptReason() {
        return interceptReason;
    }

    public ChatEmotionHistory withInterceptReason(String interceptReason) {
        this.setInterceptReason(interceptReason);
        return this;
    }

    public void setInterceptReason(String interceptReason) {
        this.interceptReason = interceptReason;
    }

    public String getDecisionModelId() {
        return decisionModelId;
    }

    public ChatEmotionHistory withDecisionModelId(String decisionModelId) {
        this.setDecisionModelId(decisionModelId);
        return this;
    }

    public void setDecisionModelId(String decisionModelId) {
        this.decisionModelId = decisionModelId;
    }

    public Integer getDecisionLatencyMs() {
        return decisionLatencyMs;
    }

    public ChatEmotionHistory withDecisionLatencyMs(Integer decisionLatencyMs) {
        this.setDecisionLatencyMs(decisionLatencyMs);
        return this;
    }

    public void setDecisionLatencyMs(Integer decisionLatencyMs) {
        this.decisionLatencyMs = decisionLatencyMs;
    }

    public String getGuidanceLang() {
        return guidanceLang;
    }

    public ChatEmotionHistory withGuidanceLang(String guidanceLang) {
        this.setGuidanceLang(guidanceLang);
        return this;
    }

    public void setGuidanceLang(String guidanceLang) {
        this.guidanceLang = guidanceLang;
    }

    public LocalDateTime getGmtCreate() {
        return gmtCreate;
    }

    public ChatEmotionHistory withGmtCreate(LocalDateTime gmtCreate) {
        this.setGmtCreate(gmtCreate);
        return this;
    }

    public void setGmtCreate(LocalDateTime gmtCreate) {
        this.gmtCreate = gmtCreate;
    }

    public String getStateBeforeJson() {
        return stateBeforeJson;
    }

    public ChatEmotionHistory withStateBeforeJson(String stateBeforeJson) {
        this.setStateBeforeJson(stateBeforeJson);
        return this;
    }

    public void setStateBeforeJson(String stateBeforeJson) {
        this.stateBeforeJson = stateBeforeJson;
    }

    public String getStateDecayJson() {
        return stateDecayJson;
    }

    public ChatEmotionHistory withStateDecayJson(String stateDecayJson) {
        this.setStateDecayJson(stateDecayJson);
        return this;
    }

    public void setStateDecayJson(String stateDecayJson) {
        this.stateDecayJson = stateDecayJson;
    }

    public String getStimulusJson() {
        return stimulusJson;
    }

    public ChatEmotionHistory withStimulusJson(String stimulusJson) {
        this.setStimulusJson(stimulusJson);
        return this;
    }

    public void setStimulusJson(String stimulusJson) {
        this.stimulusJson = stimulusJson;
    }

    public String getStateFastAfterJson() {
        return stateFastAfterJson;
    }

    public ChatEmotionHistory withStateFastAfterJson(String stateFastAfterJson) {
        this.setStateFastAfterJson(stateFastAfterJson);
        return this;
    }

    public void setStateFastAfterJson(String stateFastAfterJson) {
        this.stateFastAfterJson = stateFastAfterJson;
    }

    public String getStateAfterJson() {
        return stateAfterJson;
    }

    public ChatEmotionHistory withStateAfterJson(String stateAfterJson) {
        this.setStateAfterJson(stateAfterJson);
        return this;
    }

    public void setStateAfterJson(String stateAfterJson) {
        this.stateAfterJson = stateAfterJson;
    }

    public String getStatePostReplyJson() {
        return statePostReplyJson;
    }

    public ChatEmotionHistory withStatePostReplyJson(String statePostReplyJson) {
        this.setStatePostReplyJson(statePostReplyJson);
        return this;
    }

    public void setStatePostReplyJson(String statePostReplyJson) {
        this.statePostReplyJson = statePostReplyJson;
    }

    public String getDriftJson() {
        return driftJson;
    }

    public ChatEmotionHistory withDriftJson(String driftJson) {
        this.setDriftJson(driftJson);
        return this;
    }

    public void setDriftJson(String driftJson) {
        this.driftJson = driftJson;
    }

    public String getRelationalBeforeJson() {
        return relationalBeforeJson;
    }

    public ChatEmotionHistory withRelationalBeforeJson(String relationalBeforeJson) {
        this.setRelationalBeforeJson(relationalBeforeJson);
        return this;
    }

    public void setRelationalBeforeJson(String relationalBeforeJson) {
        this.relationalBeforeJson = relationalBeforeJson;
    }

    public String getRelationalAfterJson() {
        return relationalAfterJson;
    }

    public ChatEmotionHistory withRelationalAfterJson(String relationalAfterJson) {
        this.setRelationalAfterJson(relationalAfterJson);
        return this;
    }

    public void setRelationalAfterJson(String relationalAfterJson) {
        this.relationalAfterJson = relationalAfterJson;
    }

    public String getDisplayExplanation() {
        return displayExplanation;
    }

    public ChatEmotionHistory withDisplayExplanation(String displayExplanation) {
        this.setDisplayExplanation(displayExplanation);
        return this;
    }

    public void setDisplayExplanation(String displayExplanation) {
        this.displayExplanation = displayExplanation;
    }

    public String getStimulusInterpretation() {
        return stimulusInterpretation;
    }

    public ChatEmotionHistory withStimulusInterpretation(String stimulusInterpretation) {
        this.setStimulusInterpretation(stimulusInterpretation);
        return this;
    }

    public void setStimulusInterpretation(String stimulusInterpretation) {
        this.stimulusInterpretation = stimulusInterpretation;
    }

    @Override
    public boolean equals(Object that) {
        if (this == that) {
            return true;
        }
        if (that == null) {
            return false;
        }
        if (getClass() != that.getClass()) {
            return false;
        }
        ChatEmotionHistory other = (ChatEmotionHistory) that;
        return (this.getId() == null ? other.getId() == null : this.getId().equals(other.getId()))
            && (this.getChatId() == null ? other.getChatId() == null : this.getChatId().equals(other.getChatId()))
            && (this.getGeneration() == null ? other.getGeneration() == null : this.getGeneration().equals(other.getGeneration()))
            && (this.getTurnIndex() == null ? other.getTurnIndex() == null : this.getTurnIndex().equals(other.getTurnIndex()))
            && (this.getChatHistoryId() == null ? other.getChatHistoryId() == null : this.getChatHistoryId().equals(other.getChatHistoryId()))
            && (this.getRequestId() == null ? other.getRequestId() == null : this.getRequestId().equals(other.getRequestId()))
            && (this.getActive() == null ? other.getActive() == null : this.getActive().equals(other.getActive()))
            && (this.getRoleProfileId() == null ? other.getRoleProfileId() == null : this.getRoleProfileId().equals(other.getRoleProfileId()))
            && (this.getTurnAt() == null ? other.getTurnAt() == null : this.getTurnAt().equals(other.getTurnAt()))
            && (this.getHoursSinceLast() == null ? other.getHoursSinceLast() == null : this.getHoursSinceLast().equals(other.getHoursSinceLast()))
            && (this.getEncodeStatus() == null ? other.getEncodeStatus() == null : this.getEncodeStatus().equals(other.getEncodeStatus()))
            && (this.getRelationalOxytocinBoost() == null ? other.getRelationalOxytocinBoost() == null : this.getRelationalOxytocinBoost().equals(other.getRelationalOxytocinBoost()))
            && (this.getPrimaryImbalanceKey() == null ? other.getPrimaryImbalanceKey() == null : this.getPrimaryImbalanceKey().equals(other.getPrimaryImbalanceKey()))
            && (this.getTensionEnergy() == null ? other.getTensionEnergy() == null : this.getTensionEnergy().equals(other.getTensionEnergy()))
            && (this.getActiveDriveCode() == null ? other.getActiveDriveCode() == null : this.getActiveDriveCode().equals(other.getActiveDriveCode()))
            && (this.getBoundaryGuardLevel() == null ? other.getBoundaryGuardLevel() == null : this.getBoundaryGuardLevel().equals(other.getBoundaryGuardLevel()))
            && (this.getCatharsisRelief() == null ? other.getCatharsisRelief() == null : this.getCatharsisRelief().equals(other.getCatharsisRelief()))
            && (this.getSafetyIntercepted() == null ? other.getSafetyIntercepted() == null : this.getSafetyIntercepted().equals(other.getSafetyIntercepted()))
            && (this.getInterceptReason() == null ? other.getInterceptReason() == null : this.getInterceptReason().equals(other.getInterceptReason()))
            && (this.getDecisionModelId() == null ? other.getDecisionModelId() == null : this.getDecisionModelId().equals(other.getDecisionModelId()))
            && (this.getDecisionLatencyMs() == null ? other.getDecisionLatencyMs() == null : this.getDecisionLatencyMs().equals(other.getDecisionLatencyMs()))
            && (this.getGuidanceLang() == null ? other.getGuidanceLang() == null : this.getGuidanceLang().equals(other.getGuidanceLang()))
            && (this.getGmtCreate() == null ? other.getGmtCreate() == null : this.getGmtCreate().equals(other.getGmtCreate()))
            && (this.getStateBeforeJson() == null ? other.getStateBeforeJson() == null : this.getStateBeforeJson().equals(other.getStateBeforeJson()))
            && (this.getStateDecayJson() == null ? other.getStateDecayJson() == null : this.getStateDecayJson().equals(other.getStateDecayJson()))
            && (this.getStimulusJson() == null ? other.getStimulusJson() == null : this.getStimulusJson().equals(other.getStimulusJson()))
            && (this.getStateFastAfterJson() == null ? other.getStateFastAfterJson() == null : this.getStateFastAfterJson().equals(other.getStateFastAfterJson()))
            && (this.getStateAfterJson() == null ? other.getStateAfterJson() == null : this.getStateAfterJson().equals(other.getStateAfterJson()))
            && (this.getStatePostReplyJson() == null ? other.getStatePostReplyJson() == null : this.getStatePostReplyJson().equals(other.getStatePostReplyJson()))
            && (this.getDriftJson() == null ? other.getDriftJson() == null : this.getDriftJson().equals(other.getDriftJson()))
            && (this.getRelationalBeforeJson() == null ? other.getRelationalBeforeJson() == null : this.getRelationalBeforeJson().equals(other.getRelationalBeforeJson()))
            && (this.getRelationalAfterJson() == null ? other.getRelationalAfterJson() == null : this.getRelationalAfterJson().equals(other.getRelationalAfterJson()))
            && (this.getDisplayExplanation() == null ? other.getDisplayExplanation() == null : this.getDisplayExplanation().equals(other.getDisplayExplanation()))
            && (this.getStimulusInterpretation() == null ? other.getStimulusInterpretation() == null : this.getStimulusInterpretation().equals(other.getStimulusInterpretation()));
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((getId() == null) ? 0 : getId().hashCode());
        result = prime * result + ((getChatId() == null) ? 0 : getChatId().hashCode());
        result = prime * result + ((getGeneration() == null) ? 0 : getGeneration().hashCode());
        result = prime * result + ((getTurnIndex() == null) ? 0 : getTurnIndex().hashCode());
        result = prime * result + ((getChatHistoryId() == null) ? 0 : getChatHistoryId().hashCode());
        result = prime * result + ((getRequestId() == null) ? 0 : getRequestId().hashCode());
        result = prime * result + ((getActive() == null) ? 0 : getActive().hashCode());
        result = prime * result + ((getRoleProfileId() == null) ? 0 : getRoleProfileId().hashCode());
        result = prime * result + ((getTurnAt() == null) ? 0 : getTurnAt().hashCode());
        result = prime * result + ((getHoursSinceLast() == null) ? 0 : getHoursSinceLast().hashCode());
        result = prime * result + ((getEncodeStatus() == null) ? 0 : getEncodeStatus().hashCode());
        result = prime * result + ((getRelationalOxytocinBoost() == null) ? 0 : getRelationalOxytocinBoost().hashCode());
        result = prime * result + ((getPrimaryImbalanceKey() == null) ? 0 : getPrimaryImbalanceKey().hashCode());
        result = prime * result + ((getTensionEnergy() == null) ? 0 : getTensionEnergy().hashCode());
        result = prime * result + ((getActiveDriveCode() == null) ? 0 : getActiveDriveCode().hashCode());
        result = prime * result + ((getBoundaryGuardLevel() == null) ? 0 : getBoundaryGuardLevel().hashCode());
        result = prime * result + ((getCatharsisRelief() == null) ? 0 : getCatharsisRelief().hashCode());
        result = prime * result + ((getSafetyIntercepted() == null) ? 0 : getSafetyIntercepted().hashCode());
        result = prime * result + ((getInterceptReason() == null) ? 0 : getInterceptReason().hashCode());
        result = prime * result + ((getDecisionModelId() == null) ? 0 : getDecisionModelId().hashCode());
        result = prime * result + ((getDecisionLatencyMs() == null) ? 0 : getDecisionLatencyMs().hashCode());
        result = prime * result + ((getGuidanceLang() == null) ? 0 : getGuidanceLang().hashCode());
        result = prime * result + ((getGmtCreate() == null) ? 0 : getGmtCreate().hashCode());
        result = prime * result + ((getStateBeforeJson() == null) ? 0 : getStateBeforeJson().hashCode());
        result = prime * result + ((getStateDecayJson() == null) ? 0 : getStateDecayJson().hashCode());
        result = prime * result + ((getStimulusJson() == null) ? 0 : getStimulusJson().hashCode());
        result = prime * result + ((getStateFastAfterJson() == null) ? 0 : getStateFastAfterJson().hashCode());
        result = prime * result + ((getStateAfterJson() == null) ? 0 : getStateAfterJson().hashCode());
        result = prime * result + ((getStatePostReplyJson() == null) ? 0 : getStatePostReplyJson().hashCode());
        result = prime * result + ((getDriftJson() == null) ? 0 : getDriftJson().hashCode());
        result = prime * result + ((getRelationalBeforeJson() == null) ? 0 : getRelationalBeforeJson().hashCode());
        result = prime * result + ((getRelationalAfterJson() == null) ? 0 : getRelationalAfterJson().hashCode());
        result = prime * result + ((getDisplayExplanation() == null) ? 0 : getDisplayExplanation().hashCode());
        result = prime * result + ((getStimulusInterpretation() == null) ? 0 : getStimulusInterpretation().hashCode());
        return result;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append(getClass().getSimpleName());
        sb.append(" [");
        sb.append("Hash = ").append(hashCode());
        sb.append(", id=").append(id);
        sb.append(", chatId=").append(chatId);
        sb.append(", generation=").append(generation);
        sb.append(", turnIndex=").append(turnIndex);
        sb.append(", chatHistoryId=").append(chatHistoryId);
        sb.append(", requestId=").append(requestId);
        sb.append(", active=").append(active);
        sb.append(", roleProfileId=").append(roleProfileId);
        sb.append(", turnAt=").append(turnAt);
        sb.append(", hoursSinceLast=").append(hoursSinceLast);
        sb.append(", encodeStatus=").append(encodeStatus);
        sb.append(", relationalOxytocinBoost=").append(relationalOxytocinBoost);
        sb.append(", primaryImbalanceKey=").append(primaryImbalanceKey);
        sb.append(", tensionEnergy=").append(tensionEnergy);
        sb.append(", activeDriveCode=").append(activeDriveCode);
        sb.append(", boundaryGuardLevel=").append(boundaryGuardLevel);
        sb.append(", catharsisRelief=").append(catharsisRelief);
        sb.append(", safetyIntercepted=").append(safetyIntercepted);
        sb.append(", interceptReason=").append(interceptReason);
        sb.append(", decisionModelId=").append(decisionModelId);
        sb.append(", decisionLatencyMs=").append(decisionLatencyMs);
        sb.append(", guidanceLang=").append(guidanceLang);
        sb.append(", gmtCreate=").append(gmtCreate);
        sb.append(", stateBeforeJson=").append(stateBeforeJson);
        sb.append(", stateDecayJson=").append(stateDecayJson);
        sb.append(", stimulusJson=").append(stimulusJson);
        sb.append(", stateFastAfterJson=").append(stateFastAfterJson);
        sb.append(", stateAfterJson=").append(stateAfterJson);
        sb.append(", statePostReplyJson=").append(statePostReplyJson);
        sb.append(", driftJson=").append(driftJson);
        sb.append(", relationalBeforeJson=").append(relationalBeforeJson);
        sb.append(", relationalAfterJson=").append(relationalAfterJson);
        sb.append(", displayExplanation=").append(displayExplanation);
        sb.append(", stimulusInterpretation=").append(stimulusInterpretation);
        sb.append(", serialVersionUID=").append(serialVersionUID);
        sb.append("]");
        return sb.toString();
    }
}