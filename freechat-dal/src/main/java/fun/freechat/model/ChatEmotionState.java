package fun.freechat.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ChatEmotionState implements Serializable {
    private String chatId;

    private String backendId;

    private String roleProfileId;

    private Long generation;

    private Long version;

    private Integer turnIndex;

    private Long lastCommittedMessageId;

    private String lastRequestId;

    private LocalDateTime lastTurnAt;

    private BigDecimal postDopamine;

    private BigDecimal postCortisol;

    private BigDecimal postOxytocin;

    private BigDecimal postArousal;

    private BigDecimal postAttachmentGap;

    private BigDecimal postSelfWorth;

    private BigDecimal displayDopamine;

    private BigDecimal displayCortisol;

    private BigDecimal displayOxytocin;

    private BigDecimal displayArousal;

    private BigDecimal displayAttachmentGap;

    private BigDecimal displaySelfWorth;

    private BigDecimal bondIntimacy;

    private BigDecimal guardedness;

    private BigDecimal romanticPull;

    private String primaryImbalanceKey;

    private BigDecimal tensionEnergy;

    private String activeDriveCode;

    private String boundaryGuardLevel;

    private String guidanceLang;

    private String lastEncodeStatus;

    private Byte safetyIntercepted;

    private String interceptReason;

    private LocalDateTime gmtCreate;

    private LocalDateTime gmtModified;

    private String displayExplanation;

    private String stimulusInterpretation;

    private static final long serialVersionUID = 1L;

    public String getChatId() {
        return chatId;
    }

    public ChatEmotionState withChatId(String chatId) {
        this.setChatId(chatId);
        return this;
    }

    public void setChatId(String chatId) {
        this.chatId = chatId;
    }

    public String getBackendId() {
        return backendId;
    }

    public ChatEmotionState withBackendId(String backendId) {
        this.setBackendId(backendId);
        return this;
    }

    public void setBackendId(String backendId) {
        this.backendId = backendId;
    }

    public String getRoleProfileId() {
        return roleProfileId;
    }

    public ChatEmotionState withRoleProfileId(String roleProfileId) {
        this.setRoleProfileId(roleProfileId);
        return this;
    }

    public void setRoleProfileId(String roleProfileId) {
        this.roleProfileId = roleProfileId;
    }

    public Long getGeneration() {
        return generation;
    }

    public ChatEmotionState withGeneration(Long generation) {
        this.setGeneration(generation);
        return this;
    }

    public void setGeneration(Long generation) {
        this.generation = generation;
    }

    public Long getVersion() {
        return version;
    }

    public ChatEmotionState withVersion(Long version) {
        this.setVersion(version);
        return this;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public Integer getTurnIndex() {
        return turnIndex;
    }

    public ChatEmotionState withTurnIndex(Integer turnIndex) {
        this.setTurnIndex(turnIndex);
        return this;
    }

    public void setTurnIndex(Integer turnIndex) {
        this.turnIndex = turnIndex;
    }

    public Long getLastCommittedMessageId() {
        return lastCommittedMessageId;
    }

    public ChatEmotionState withLastCommittedMessageId(Long lastCommittedMessageId) {
        this.setLastCommittedMessageId(lastCommittedMessageId);
        return this;
    }

    public void setLastCommittedMessageId(Long lastCommittedMessageId) {
        this.lastCommittedMessageId = lastCommittedMessageId;
    }

    public String getLastRequestId() {
        return lastRequestId;
    }

    public ChatEmotionState withLastRequestId(String lastRequestId) {
        this.setLastRequestId(lastRequestId);
        return this;
    }

    public void setLastRequestId(String lastRequestId) {
        this.lastRequestId = lastRequestId;
    }

    public LocalDateTime getLastTurnAt() {
        return lastTurnAt;
    }

    public ChatEmotionState withLastTurnAt(LocalDateTime lastTurnAt) {
        this.setLastTurnAt(lastTurnAt);
        return this;
    }

    public void setLastTurnAt(LocalDateTime lastTurnAt) {
        this.lastTurnAt = lastTurnAt;
    }

    public BigDecimal getPostDopamine() {
        return postDopamine;
    }

    public ChatEmotionState withPostDopamine(BigDecimal postDopamine) {
        this.setPostDopamine(postDopamine);
        return this;
    }

    public void setPostDopamine(BigDecimal postDopamine) {
        this.postDopamine = postDopamine;
    }

    public BigDecimal getPostCortisol() {
        return postCortisol;
    }

    public ChatEmotionState withPostCortisol(BigDecimal postCortisol) {
        this.setPostCortisol(postCortisol);
        return this;
    }

    public void setPostCortisol(BigDecimal postCortisol) {
        this.postCortisol = postCortisol;
    }

    public BigDecimal getPostOxytocin() {
        return postOxytocin;
    }

    public ChatEmotionState withPostOxytocin(BigDecimal postOxytocin) {
        this.setPostOxytocin(postOxytocin);
        return this;
    }

    public void setPostOxytocin(BigDecimal postOxytocin) {
        this.postOxytocin = postOxytocin;
    }

    public BigDecimal getPostArousal() {
        return postArousal;
    }

    public ChatEmotionState withPostArousal(BigDecimal postArousal) {
        this.setPostArousal(postArousal);
        return this;
    }

    public void setPostArousal(BigDecimal postArousal) {
        this.postArousal = postArousal;
    }

    public BigDecimal getPostAttachmentGap() {
        return postAttachmentGap;
    }

    public ChatEmotionState withPostAttachmentGap(BigDecimal postAttachmentGap) {
        this.setPostAttachmentGap(postAttachmentGap);
        return this;
    }

    public void setPostAttachmentGap(BigDecimal postAttachmentGap) {
        this.postAttachmentGap = postAttachmentGap;
    }

    public BigDecimal getPostSelfWorth() {
        return postSelfWorth;
    }

    public ChatEmotionState withPostSelfWorth(BigDecimal postSelfWorth) {
        this.setPostSelfWorth(postSelfWorth);
        return this;
    }

    public void setPostSelfWorth(BigDecimal postSelfWorth) {
        this.postSelfWorth = postSelfWorth;
    }

    public BigDecimal getDisplayDopamine() {
        return displayDopamine;
    }

    public ChatEmotionState withDisplayDopamine(BigDecimal displayDopamine) {
        this.setDisplayDopamine(displayDopamine);
        return this;
    }

    public void setDisplayDopamine(BigDecimal displayDopamine) {
        this.displayDopamine = displayDopamine;
    }

    public BigDecimal getDisplayCortisol() {
        return displayCortisol;
    }

    public ChatEmotionState withDisplayCortisol(BigDecimal displayCortisol) {
        this.setDisplayCortisol(displayCortisol);
        return this;
    }

    public void setDisplayCortisol(BigDecimal displayCortisol) {
        this.displayCortisol = displayCortisol;
    }

    public BigDecimal getDisplayOxytocin() {
        return displayOxytocin;
    }

    public ChatEmotionState withDisplayOxytocin(BigDecimal displayOxytocin) {
        this.setDisplayOxytocin(displayOxytocin);
        return this;
    }

    public void setDisplayOxytocin(BigDecimal displayOxytocin) {
        this.displayOxytocin = displayOxytocin;
    }

    public BigDecimal getDisplayArousal() {
        return displayArousal;
    }

    public ChatEmotionState withDisplayArousal(BigDecimal displayArousal) {
        this.setDisplayArousal(displayArousal);
        return this;
    }

    public void setDisplayArousal(BigDecimal displayArousal) {
        this.displayArousal = displayArousal;
    }

    public BigDecimal getDisplayAttachmentGap() {
        return displayAttachmentGap;
    }

    public ChatEmotionState withDisplayAttachmentGap(BigDecimal displayAttachmentGap) {
        this.setDisplayAttachmentGap(displayAttachmentGap);
        return this;
    }

    public void setDisplayAttachmentGap(BigDecimal displayAttachmentGap) {
        this.displayAttachmentGap = displayAttachmentGap;
    }

    public BigDecimal getDisplaySelfWorth() {
        return displaySelfWorth;
    }

    public ChatEmotionState withDisplaySelfWorth(BigDecimal displaySelfWorth) {
        this.setDisplaySelfWorth(displaySelfWorth);
        return this;
    }

    public void setDisplaySelfWorth(BigDecimal displaySelfWorth) {
        this.displaySelfWorth = displaySelfWorth;
    }

    public BigDecimal getBondIntimacy() {
        return bondIntimacy;
    }

    public ChatEmotionState withBondIntimacy(BigDecimal bondIntimacy) {
        this.setBondIntimacy(bondIntimacy);
        return this;
    }

    public void setBondIntimacy(BigDecimal bondIntimacy) {
        this.bondIntimacy = bondIntimacy;
    }

    public BigDecimal getGuardedness() {
        return guardedness;
    }

    public ChatEmotionState withGuardedness(BigDecimal guardedness) {
        this.setGuardedness(guardedness);
        return this;
    }

    public void setGuardedness(BigDecimal guardedness) {
        this.guardedness = guardedness;
    }

    public BigDecimal getRomanticPull() {
        return romanticPull;
    }

    public ChatEmotionState withRomanticPull(BigDecimal romanticPull) {
        this.setRomanticPull(romanticPull);
        return this;
    }

    public void setRomanticPull(BigDecimal romanticPull) {
        this.romanticPull = romanticPull;
    }

    public String getPrimaryImbalanceKey() {
        return primaryImbalanceKey;
    }

    public ChatEmotionState withPrimaryImbalanceKey(String primaryImbalanceKey) {
        this.setPrimaryImbalanceKey(primaryImbalanceKey);
        return this;
    }

    public void setPrimaryImbalanceKey(String primaryImbalanceKey) {
        this.primaryImbalanceKey = primaryImbalanceKey;
    }

    public BigDecimal getTensionEnergy() {
        return tensionEnergy;
    }

    public ChatEmotionState withTensionEnergy(BigDecimal tensionEnergy) {
        this.setTensionEnergy(tensionEnergy);
        return this;
    }

    public void setTensionEnergy(BigDecimal tensionEnergy) {
        this.tensionEnergy = tensionEnergy;
    }

    public String getActiveDriveCode() {
        return activeDriveCode;
    }

    public ChatEmotionState withActiveDriveCode(String activeDriveCode) {
        this.setActiveDriveCode(activeDriveCode);
        return this;
    }

    public void setActiveDriveCode(String activeDriveCode) {
        this.activeDriveCode = activeDriveCode;
    }

    public String getBoundaryGuardLevel() {
        return boundaryGuardLevel;
    }

    public ChatEmotionState withBoundaryGuardLevel(String boundaryGuardLevel) {
        this.setBoundaryGuardLevel(boundaryGuardLevel);
        return this;
    }

    public void setBoundaryGuardLevel(String boundaryGuardLevel) {
        this.boundaryGuardLevel = boundaryGuardLevel;
    }

    public String getGuidanceLang() {
        return guidanceLang;
    }

    public ChatEmotionState withGuidanceLang(String guidanceLang) {
        this.setGuidanceLang(guidanceLang);
        return this;
    }

    public void setGuidanceLang(String guidanceLang) {
        this.guidanceLang = guidanceLang;
    }

    public String getLastEncodeStatus() {
        return lastEncodeStatus;
    }

    public ChatEmotionState withLastEncodeStatus(String lastEncodeStatus) {
        this.setLastEncodeStatus(lastEncodeStatus);
        return this;
    }

    public void setLastEncodeStatus(String lastEncodeStatus) {
        this.lastEncodeStatus = lastEncodeStatus;
    }

    public Byte getSafetyIntercepted() {
        return safetyIntercepted;
    }

    public ChatEmotionState withSafetyIntercepted(Byte safetyIntercepted) {
        this.setSafetyIntercepted(safetyIntercepted);
        return this;
    }

    public void setSafetyIntercepted(Byte safetyIntercepted) {
        this.safetyIntercepted = safetyIntercepted;
    }

    public String getInterceptReason() {
        return interceptReason;
    }

    public ChatEmotionState withInterceptReason(String interceptReason) {
        this.setInterceptReason(interceptReason);
        return this;
    }

    public void setInterceptReason(String interceptReason) {
        this.interceptReason = interceptReason;
    }

    public LocalDateTime getGmtCreate() {
        return gmtCreate;
    }

    public ChatEmotionState withGmtCreate(LocalDateTime gmtCreate) {
        this.setGmtCreate(gmtCreate);
        return this;
    }

    public void setGmtCreate(LocalDateTime gmtCreate) {
        this.gmtCreate = gmtCreate;
    }

    public LocalDateTime getGmtModified() {
        return gmtModified;
    }

    public ChatEmotionState withGmtModified(LocalDateTime gmtModified) {
        this.setGmtModified(gmtModified);
        return this;
    }

    public void setGmtModified(LocalDateTime gmtModified) {
        this.gmtModified = gmtModified;
    }

    public String getDisplayExplanation() {
        return displayExplanation;
    }

    public ChatEmotionState withDisplayExplanation(String displayExplanation) {
        this.setDisplayExplanation(displayExplanation);
        return this;
    }

    public void setDisplayExplanation(String displayExplanation) {
        this.displayExplanation = displayExplanation;
    }

    public String getStimulusInterpretation() {
        return stimulusInterpretation;
    }

    public ChatEmotionState withStimulusInterpretation(String stimulusInterpretation) {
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
        ChatEmotionState other = (ChatEmotionState) that;
        return (this.getChatId() == null ? other.getChatId() == null : this.getChatId().equals(other.getChatId()))
            && (this.getBackendId() == null ? other.getBackendId() == null : this.getBackendId().equals(other.getBackendId()))
            && (this.getRoleProfileId() == null ? other.getRoleProfileId() == null : this.getRoleProfileId().equals(other.getRoleProfileId()))
            && (this.getGeneration() == null ? other.getGeneration() == null : this.getGeneration().equals(other.getGeneration()))
            && (this.getVersion() == null ? other.getVersion() == null : this.getVersion().equals(other.getVersion()))
            && (this.getTurnIndex() == null ? other.getTurnIndex() == null : this.getTurnIndex().equals(other.getTurnIndex()))
            && (this.getLastCommittedMessageId() == null ? other.getLastCommittedMessageId() == null : this.getLastCommittedMessageId().equals(other.getLastCommittedMessageId()))
            && (this.getLastRequestId() == null ? other.getLastRequestId() == null : this.getLastRequestId().equals(other.getLastRequestId()))
            && (this.getLastTurnAt() == null ? other.getLastTurnAt() == null : this.getLastTurnAt().equals(other.getLastTurnAt()))
            && (this.getPostDopamine() == null ? other.getPostDopamine() == null : this.getPostDopamine().equals(other.getPostDopamine()))
            && (this.getPostCortisol() == null ? other.getPostCortisol() == null : this.getPostCortisol().equals(other.getPostCortisol()))
            && (this.getPostOxytocin() == null ? other.getPostOxytocin() == null : this.getPostOxytocin().equals(other.getPostOxytocin()))
            && (this.getPostArousal() == null ? other.getPostArousal() == null : this.getPostArousal().equals(other.getPostArousal()))
            && (this.getPostAttachmentGap() == null ? other.getPostAttachmentGap() == null : this.getPostAttachmentGap().equals(other.getPostAttachmentGap()))
            && (this.getPostSelfWorth() == null ? other.getPostSelfWorth() == null : this.getPostSelfWorth().equals(other.getPostSelfWorth()))
            && (this.getDisplayDopamine() == null ? other.getDisplayDopamine() == null : this.getDisplayDopamine().equals(other.getDisplayDopamine()))
            && (this.getDisplayCortisol() == null ? other.getDisplayCortisol() == null : this.getDisplayCortisol().equals(other.getDisplayCortisol()))
            && (this.getDisplayOxytocin() == null ? other.getDisplayOxytocin() == null : this.getDisplayOxytocin().equals(other.getDisplayOxytocin()))
            && (this.getDisplayArousal() == null ? other.getDisplayArousal() == null : this.getDisplayArousal().equals(other.getDisplayArousal()))
            && (this.getDisplayAttachmentGap() == null ? other.getDisplayAttachmentGap() == null : this.getDisplayAttachmentGap().equals(other.getDisplayAttachmentGap()))
            && (this.getDisplaySelfWorth() == null ? other.getDisplaySelfWorth() == null : this.getDisplaySelfWorth().equals(other.getDisplaySelfWorth()))
            && (this.getBondIntimacy() == null ? other.getBondIntimacy() == null : this.getBondIntimacy().equals(other.getBondIntimacy()))
            && (this.getGuardedness() == null ? other.getGuardedness() == null : this.getGuardedness().equals(other.getGuardedness()))
            && (this.getRomanticPull() == null ? other.getRomanticPull() == null : this.getRomanticPull().equals(other.getRomanticPull()))
            && (this.getPrimaryImbalanceKey() == null ? other.getPrimaryImbalanceKey() == null : this.getPrimaryImbalanceKey().equals(other.getPrimaryImbalanceKey()))
            && (this.getTensionEnergy() == null ? other.getTensionEnergy() == null : this.getTensionEnergy().equals(other.getTensionEnergy()))
            && (this.getActiveDriveCode() == null ? other.getActiveDriveCode() == null : this.getActiveDriveCode().equals(other.getActiveDriveCode()))
            && (this.getBoundaryGuardLevel() == null ? other.getBoundaryGuardLevel() == null : this.getBoundaryGuardLevel().equals(other.getBoundaryGuardLevel()))
            && (this.getGuidanceLang() == null ? other.getGuidanceLang() == null : this.getGuidanceLang().equals(other.getGuidanceLang()))
            && (this.getLastEncodeStatus() == null ? other.getLastEncodeStatus() == null : this.getLastEncodeStatus().equals(other.getLastEncodeStatus()))
            && (this.getSafetyIntercepted() == null ? other.getSafetyIntercepted() == null : this.getSafetyIntercepted().equals(other.getSafetyIntercepted()))
            && (this.getInterceptReason() == null ? other.getInterceptReason() == null : this.getInterceptReason().equals(other.getInterceptReason()))
            && (this.getGmtCreate() == null ? other.getGmtCreate() == null : this.getGmtCreate().equals(other.getGmtCreate()))
            && (this.getGmtModified() == null ? other.getGmtModified() == null : this.getGmtModified().equals(other.getGmtModified()))
            && (this.getDisplayExplanation() == null ? other.getDisplayExplanation() == null : this.getDisplayExplanation().equals(other.getDisplayExplanation()))
            && (this.getStimulusInterpretation() == null ? other.getStimulusInterpretation() == null : this.getStimulusInterpretation().equals(other.getStimulusInterpretation()));
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((getChatId() == null) ? 0 : getChatId().hashCode());
        result = prime * result + ((getBackendId() == null) ? 0 : getBackendId().hashCode());
        result = prime * result + ((getRoleProfileId() == null) ? 0 : getRoleProfileId().hashCode());
        result = prime * result + ((getGeneration() == null) ? 0 : getGeneration().hashCode());
        result = prime * result + ((getVersion() == null) ? 0 : getVersion().hashCode());
        result = prime * result + ((getTurnIndex() == null) ? 0 : getTurnIndex().hashCode());
        result = prime * result + ((getLastCommittedMessageId() == null) ? 0 : getLastCommittedMessageId().hashCode());
        result = prime * result + ((getLastRequestId() == null) ? 0 : getLastRequestId().hashCode());
        result = prime * result + ((getLastTurnAt() == null) ? 0 : getLastTurnAt().hashCode());
        result = prime * result + ((getPostDopamine() == null) ? 0 : getPostDopamine().hashCode());
        result = prime * result + ((getPostCortisol() == null) ? 0 : getPostCortisol().hashCode());
        result = prime * result + ((getPostOxytocin() == null) ? 0 : getPostOxytocin().hashCode());
        result = prime * result + ((getPostArousal() == null) ? 0 : getPostArousal().hashCode());
        result = prime * result + ((getPostAttachmentGap() == null) ? 0 : getPostAttachmentGap().hashCode());
        result = prime * result + ((getPostSelfWorth() == null) ? 0 : getPostSelfWorth().hashCode());
        result = prime * result + ((getDisplayDopamine() == null) ? 0 : getDisplayDopamine().hashCode());
        result = prime * result + ((getDisplayCortisol() == null) ? 0 : getDisplayCortisol().hashCode());
        result = prime * result + ((getDisplayOxytocin() == null) ? 0 : getDisplayOxytocin().hashCode());
        result = prime * result + ((getDisplayArousal() == null) ? 0 : getDisplayArousal().hashCode());
        result = prime * result + ((getDisplayAttachmentGap() == null) ? 0 : getDisplayAttachmentGap().hashCode());
        result = prime * result + ((getDisplaySelfWorth() == null) ? 0 : getDisplaySelfWorth().hashCode());
        result = prime * result + ((getBondIntimacy() == null) ? 0 : getBondIntimacy().hashCode());
        result = prime * result + ((getGuardedness() == null) ? 0 : getGuardedness().hashCode());
        result = prime * result + ((getRomanticPull() == null) ? 0 : getRomanticPull().hashCode());
        result = prime * result + ((getPrimaryImbalanceKey() == null) ? 0 : getPrimaryImbalanceKey().hashCode());
        result = prime * result + ((getTensionEnergy() == null) ? 0 : getTensionEnergy().hashCode());
        result = prime * result + ((getActiveDriveCode() == null) ? 0 : getActiveDriveCode().hashCode());
        result = prime * result + ((getBoundaryGuardLevel() == null) ? 0 : getBoundaryGuardLevel().hashCode());
        result = prime * result + ((getGuidanceLang() == null) ? 0 : getGuidanceLang().hashCode());
        result = prime * result + ((getLastEncodeStatus() == null) ? 0 : getLastEncodeStatus().hashCode());
        result = prime * result + ((getSafetyIntercepted() == null) ? 0 : getSafetyIntercepted().hashCode());
        result = prime * result + ((getInterceptReason() == null) ? 0 : getInterceptReason().hashCode());
        result = prime * result + ((getGmtCreate() == null) ? 0 : getGmtCreate().hashCode());
        result = prime * result + ((getGmtModified() == null) ? 0 : getGmtModified().hashCode());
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
        sb.append(", chatId=").append(chatId);
        sb.append(", backendId=").append(backendId);
        sb.append(", roleProfileId=").append(roleProfileId);
        sb.append(", generation=").append(generation);
        sb.append(", version=").append(version);
        sb.append(", turnIndex=").append(turnIndex);
        sb.append(", lastCommittedMessageId=").append(lastCommittedMessageId);
        sb.append(", lastRequestId=").append(lastRequestId);
        sb.append(", lastTurnAt=").append(lastTurnAt);
        sb.append(", postDopamine=").append(postDopamine);
        sb.append(", postCortisol=").append(postCortisol);
        sb.append(", postOxytocin=").append(postOxytocin);
        sb.append(", postArousal=").append(postArousal);
        sb.append(", postAttachmentGap=").append(postAttachmentGap);
        sb.append(", postSelfWorth=").append(postSelfWorth);
        sb.append(", displayDopamine=").append(displayDopamine);
        sb.append(", displayCortisol=").append(displayCortisol);
        sb.append(", displayOxytocin=").append(displayOxytocin);
        sb.append(", displayArousal=").append(displayArousal);
        sb.append(", displayAttachmentGap=").append(displayAttachmentGap);
        sb.append(", displaySelfWorth=").append(displaySelfWorth);
        sb.append(", bondIntimacy=").append(bondIntimacy);
        sb.append(", guardedness=").append(guardedness);
        sb.append(", romanticPull=").append(romanticPull);
        sb.append(", primaryImbalanceKey=").append(primaryImbalanceKey);
        sb.append(", tensionEnergy=").append(tensionEnergy);
        sb.append(", activeDriveCode=").append(activeDriveCode);
        sb.append(", boundaryGuardLevel=").append(boundaryGuardLevel);
        sb.append(", guidanceLang=").append(guidanceLang);
        sb.append(", lastEncodeStatus=").append(lastEncodeStatus);
        sb.append(", safetyIntercepted=").append(safetyIntercepted);
        sb.append(", interceptReason=").append(interceptReason);
        sb.append(", gmtCreate=").append(gmtCreate);
        sb.append(", gmtModified=").append(gmtModified);
        sb.append(", displayExplanation=").append(displayExplanation);
        sb.append(", stimulusInterpretation=").append(stimulusInterpretation);
        sb.append(", serialVersionUID=").append(serialVersionUID);
        sb.append("]");
        return sb.toString();
    }
}