package fun.freechat.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ChatLiveSession implements Serializable {
    private static final long serialVersionUID = 1L;

    private String liveId;
    private String runId;
    private String chatId;
    private Long generation;
    private Long connectionGeneration;
    private String clientRequestId;
    private String requestHash;
    private String provider;
    private String modelId;
    private String providerSessionId;
    private String state;
    private String capabilityHash;
    private String promptBinding;
    private String consentVersion;
    private Byte audioInput;
    private Byte videoInput;
    private Byte screenInput;
    private String billingMode;
    private BigDecimal usageSeconds;
    private String usageStatus;
    private BigDecimal reservedSliceSeconds;
    private String quotaSubject;
    private String chatQuotaSubject;
    private Byte quotaReleased;
    private Long lastProviderSeq;
    private String claimToken;
    private LocalDateTime leaseUntil;
    private LocalDateTime deadline;
    private LocalDateTime closeRequestedAt;
    private LocalDateTime closedAt;
    private String errorCode;
    private LocalDateTime gmtCreate;
    private LocalDateTime gmtModified;

    public String getLiveId() {
        return liveId;
    }

    public ChatLiveSession withLiveId(String liveId) {
        this.liveId = liveId;
        return this;
    }

    public void setLiveId(String liveId) {
        this.liveId = liveId;
    }

    public String getRunId() {
        return runId;
    }

    public ChatLiveSession withRunId(String runId) {
        this.runId = runId;
        return this;
    }

    public void setRunId(String runId) {
        this.runId = runId;
    }

    public String getChatId() {
        return chatId;
    }

    public ChatLiveSession withChatId(String chatId) {
        this.chatId = chatId;
        return this;
    }

    public void setChatId(String chatId) {
        this.chatId = chatId;
    }

    public Long getGeneration() {
        return generation;
    }

    public ChatLiveSession withGeneration(Long generation) {
        this.generation = generation;
        return this;
    }

    public void setGeneration(Long generation) {
        this.generation = generation;
    }

    public Long getConnectionGeneration() {
        return connectionGeneration;
    }

    public ChatLiveSession withConnectionGeneration(Long connectionGeneration) {
        this.connectionGeneration = connectionGeneration;
        return this;
    }

    public void setConnectionGeneration(Long connectionGeneration) {
        this.connectionGeneration = connectionGeneration;
    }

    public String getClientRequestId() {
        return clientRequestId;
    }

    public ChatLiveSession withClientRequestId(String clientRequestId) {
        this.clientRequestId = clientRequestId;
        return this;
    }

    public void setClientRequestId(String clientRequestId) {
        this.clientRequestId = clientRequestId;
    }

    public String getRequestHash() {
        return requestHash;
    }

    public ChatLiveSession withRequestHash(String requestHash) {
        this.requestHash = requestHash;
        return this;
    }

    public void setRequestHash(String requestHash) {
        this.requestHash = requestHash;
    }

    public String getProvider() {
        return provider;
    }

    public ChatLiveSession withProvider(String provider) {
        this.provider = provider;
        return this;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getModelId() {
        return modelId;
    }

    public ChatLiveSession withModelId(String modelId) {
        this.modelId = modelId;
        return this;
    }

    public void setModelId(String modelId) {
        this.modelId = modelId;
    }

    public String getProviderSessionId() {
        return providerSessionId;
    }

    public ChatLiveSession withProviderSessionId(String providerSessionId) {
        this.providerSessionId = providerSessionId;
        return this;
    }

    public void setProviderSessionId(String providerSessionId) {
        this.providerSessionId = providerSessionId;
    }

    public String getState() {
        return state;
    }

    public ChatLiveSession withState(String state) {
        this.state = state;
        return this;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getCapabilityHash() {
        return capabilityHash;
    }

    public ChatLiveSession withCapabilityHash(String capabilityHash) {
        this.capabilityHash = capabilityHash;
        return this;
    }

    public void setCapabilityHash(String capabilityHash) {
        this.capabilityHash = capabilityHash;
    }

    public String getPromptBinding() {
        return promptBinding;
    }

    public ChatLiveSession withPromptBinding(String promptBinding) {
        this.promptBinding = promptBinding;
        return this;
    }

    public void setPromptBinding(String promptBinding) {
        this.promptBinding = promptBinding;
    }

    public String getConsentVersion() {
        return consentVersion;
    }

    public ChatLiveSession withConsentVersion(String consentVersion) {
        this.consentVersion = consentVersion;
        return this;
    }

    public void setConsentVersion(String consentVersion) {
        this.consentVersion = consentVersion;
    }

    public Byte getAudioInput() {
        return audioInput;
    }

    public ChatLiveSession withAudioInput(Byte audioInput) {
        this.audioInput = audioInput;
        return this;
    }

    public void setAudioInput(Byte audioInput) {
        this.audioInput = audioInput;
    }

    public Byte getVideoInput() {
        return videoInput;
    }

    public ChatLiveSession withVideoInput(Byte videoInput) {
        this.videoInput = videoInput;
        return this;
    }

    public void setVideoInput(Byte videoInput) {
        this.videoInput = videoInput;
    }

    public Byte getScreenInput() {
        return screenInput;
    }

    public ChatLiveSession withScreenInput(Byte screenInput) {
        this.screenInput = screenInput;
        return this;
    }

    public void setScreenInput(Byte screenInput) {
        this.screenInput = screenInput;
    }

    public String getBillingMode() {
        return billingMode;
    }

    public ChatLiveSession withBillingMode(String billingMode) {
        this.billingMode = billingMode;
        return this;
    }

    public void setBillingMode(String billingMode) {
        this.billingMode = billingMode;
    }

    public BigDecimal getUsageSeconds() {
        return usageSeconds;
    }

    public ChatLiveSession withUsageSeconds(BigDecimal usageSeconds) {
        this.usageSeconds = usageSeconds;
        return this;
    }

    public void setUsageSeconds(BigDecimal usageSeconds) {
        this.usageSeconds = usageSeconds;
    }

    public String getUsageStatus() {
        return usageStatus;
    }

    public ChatLiveSession withUsageStatus(String usageStatus) {
        this.usageStatus = usageStatus;
        return this;
    }

    public void setUsageStatus(String usageStatus) {
        this.usageStatus = usageStatus;
    }

    public BigDecimal getReservedSliceSeconds() {
        return reservedSliceSeconds;
    }

    public ChatLiveSession withReservedSliceSeconds(BigDecimal reservedSliceSeconds) {
        this.reservedSliceSeconds = reservedSliceSeconds;
        return this;
    }

    public void setReservedSliceSeconds(BigDecimal reservedSliceSeconds) {
        this.reservedSliceSeconds = reservedSliceSeconds;
    }

    public String getQuotaSubject() {
        return quotaSubject;
    }

    public ChatLiveSession withQuotaSubject(String quotaSubject) {
        this.quotaSubject = quotaSubject;
        return this;
    }

    public void setQuotaSubject(String quotaSubject) {
        this.quotaSubject = quotaSubject;
    }

    public String getChatQuotaSubject() {
        return chatQuotaSubject;
    }

    public ChatLiveSession withChatQuotaSubject(String chatQuotaSubject) {
        this.chatQuotaSubject = chatQuotaSubject;
        return this;
    }

    public void setChatQuotaSubject(String chatQuotaSubject) {
        this.chatQuotaSubject = chatQuotaSubject;
    }

    public Byte getQuotaReleased() {
        return quotaReleased;
    }

    public ChatLiveSession withQuotaReleased(Byte quotaReleased) {
        this.quotaReleased = quotaReleased;
        return this;
    }

    public void setQuotaReleased(Byte quotaReleased) {
        this.quotaReleased = quotaReleased;
    }

    public Long getLastProviderSeq() {
        return lastProviderSeq;
    }

    public ChatLiveSession withLastProviderSeq(Long lastProviderSeq) {
        this.lastProviderSeq = lastProviderSeq;
        return this;
    }

    public void setLastProviderSeq(Long lastProviderSeq) {
        this.lastProviderSeq = lastProviderSeq;
    }

    public String getClaimToken() {
        return claimToken;
    }

    public ChatLiveSession withClaimToken(String claimToken) {
        this.claimToken = claimToken;
        return this;
    }

    public void setClaimToken(String claimToken) {
        this.claimToken = claimToken;
    }

    public LocalDateTime getLeaseUntil() {
        return leaseUntil;
    }

    public ChatLiveSession withLeaseUntil(LocalDateTime leaseUntil) {
        this.leaseUntil = leaseUntil;
        return this;
    }

    public void setLeaseUntil(LocalDateTime leaseUntil) {
        this.leaseUntil = leaseUntil;
    }

    public LocalDateTime getDeadline() {
        return deadline;
    }

    public ChatLiveSession withDeadline(LocalDateTime deadline) {
        this.deadline = deadline;
        return this;
    }

    public void setDeadline(LocalDateTime deadline) {
        this.deadline = deadline;
    }

    public LocalDateTime getCloseRequestedAt() {
        return closeRequestedAt;
    }

    public ChatLiveSession withCloseRequestedAt(LocalDateTime closeRequestedAt) {
        this.closeRequestedAt = closeRequestedAt;
        return this;
    }

    public void setCloseRequestedAt(LocalDateTime closeRequestedAt) {
        this.closeRequestedAt = closeRequestedAt;
    }

    public LocalDateTime getClosedAt() {
        return closedAt;
    }

    public ChatLiveSession withClosedAt(LocalDateTime closedAt) {
        this.closedAt = closedAt;
        return this;
    }

    public void setClosedAt(LocalDateTime closedAt) {
        this.closedAt = closedAt;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public ChatLiveSession withErrorCode(String errorCode) {
        this.errorCode = errorCode;
        return this;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    public LocalDateTime getGmtCreate() {
        return gmtCreate;
    }

    public ChatLiveSession withGmtCreate(LocalDateTime gmtCreate) {
        this.gmtCreate = gmtCreate;
        return this;
    }

    public void setGmtCreate(LocalDateTime gmtCreate) {
        this.gmtCreate = gmtCreate;
    }

    public LocalDateTime getGmtModified() {
        return gmtModified;
    }

    public ChatLiveSession withGmtModified(LocalDateTime gmtModified) {
        this.gmtModified = gmtModified;
        return this;
    }

    public void setGmtModified(LocalDateTime gmtModified) {
        this.gmtModified = gmtModified;
    }
}
