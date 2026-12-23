package fun.freechat.model;

import java.io.Serializable;
import java.time.LocalDateTime;

public class ChatRunRecord implements Serializable {
    private static final long serialVersionUID = 1L;

    private String runId;
    private String chatId;
    private String userId;
    private String characterUid;
    private String backendId;
    private Long generation;
    private String driver;
    private String causalRunId;
    private String rootRunId;
    private String clientRequestId;
    private String requestHash;
    private String requestRef;
    private String sourceLiveId;
    private Long connectionGeneration;
    private String delegationId;
    private Long targetVersion;
    private String state;
    private String phase;
    private Long revision;
    private Long lastSeq;
    private String claimToken;
    private Long claimEpoch;
    private LocalDateTime leaseUntil;
    private LocalDateTime deadline;
    private LocalDateTime nextWakeAt;
    private LocalDateTime retryAt;
    private Integer retryCount;
    private LocalDateTime cancelRequestedAt;
    private String memoryTurnId;
    private Long sourceMessageId;
    private Long resultMessageId;
    private String promptBinding;
    private String budgetLimits;
    private String budgetReserved;
    private String budgetReported;
    private String checkpointRef;
    private String resultRef;
    private String errorCode;
    private LocalDateTime completedAt;
    private LocalDateTime gcAfter;
    private LocalDateTime gmtCreate;
    private LocalDateTime gmtModified;

    public String getRunId() {
        return runId;
    }

    public void setRunId(String runId) {
        this.runId = runId;
    }

    public ChatRunRecord withRunId(String runId) {
        this.runId = runId;
        return this;
    }

    public String getChatId() {
        return chatId;
    }

    public void setChatId(String chatId) {
        this.chatId = chatId;
    }

    public ChatRunRecord withChatId(String chatId) {
        this.chatId = chatId;
        return this;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public ChatRunRecord withUserId(String userId) {
        this.userId = userId;
        return this;
    }

    public String getCharacterUid() {
        return characterUid;
    }

    public void setCharacterUid(String characterUid) {
        this.characterUid = characterUid;
    }

    public ChatRunRecord withCharacterUid(String characterUid) {
        this.characterUid = characterUid;
        return this;
    }

    public String getBackendId() {
        return backendId;
    }

    public void setBackendId(String backendId) {
        this.backendId = backendId;
    }

    public ChatRunRecord withBackendId(String backendId) {
        this.backendId = backendId;
        return this;
    }

    public Long getGeneration() {
        return generation;
    }

    public void setGeneration(Long generation) {
        this.generation = generation;
    }

    public ChatRunRecord withGeneration(Long generation) {
        this.generation = generation;
        return this;
    }

    public String getDriver() {
        return driver;
    }

    public void setDriver(String driver) {
        this.driver = driver;
    }

    public ChatRunRecord withDriver(String driver) {
        this.driver = driver;
        return this;
    }

    public String getCausalRunId() {
        return causalRunId;
    }

    public void setCausalRunId(String causalRunId) {
        this.causalRunId = causalRunId;
    }

    public ChatRunRecord withCausalRunId(String causalRunId) {
        this.causalRunId = causalRunId;
        return this;
    }

    public String getRootRunId() {
        return rootRunId;
    }

    public void setRootRunId(String rootRunId) {
        this.rootRunId = rootRunId;
    }

    public ChatRunRecord withRootRunId(String rootRunId) {
        this.rootRunId = rootRunId;
        return this;
    }

    public String getClientRequestId() {
        return clientRequestId;
    }

    public void setClientRequestId(String clientRequestId) {
        this.clientRequestId = clientRequestId;
    }

    public ChatRunRecord withClientRequestId(String clientRequestId) {
        this.clientRequestId = clientRequestId;
        return this;
    }

    public String getRequestHash() {
        return requestHash;
    }

    public void setRequestHash(String requestHash) {
        this.requestHash = requestHash;
    }

    public ChatRunRecord withRequestHash(String requestHash) {
        this.requestHash = requestHash;
        return this;
    }

    public String getRequestRef() {
        return requestRef;
    }

    public void setRequestRef(String requestRef) {
        this.requestRef = requestRef;
    }

    public ChatRunRecord withRequestRef(String requestRef) {
        this.requestRef = requestRef;
        return this;
    }

    public String getSourceLiveId() {
        return sourceLiveId;
    }

    public void setSourceLiveId(String sourceLiveId) {
        this.sourceLiveId = sourceLiveId;
    }

    public ChatRunRecord withSourceLiveId(String sourceLiveId) {
        this.sourceLiveId = sourceLiveId;
        return this;
    }

    public Long getConnectionGeneration() {
        return connectionGeneration;
    }

    public void setConnectionGeneration(Long connectionGeneration) {
        this.connectionGeneration = connectionGeneration;
    }

    public ChatRunRecord withConnectionGeneration(Long connectionGeneration) {
        this.connectionGeneration = connectionGeneration;
        return this;
    }

    public String getDelegationId() {
        return delegationId;
    }

    public void setDelegationId(String delegationId) {
        this.delegationId = delegationId;
    }

    public ChatRunRecord withDelegationId(String delegationId) {
        this.delegationId = delegationId;
        return this;
    }

    public Long getTargetVersion() {
        return targetVersion;
    }

    public void setTargetVersion(Long targetVersion) {
        this.targetVersion = targetVersion;
    }

    public ChatRunRecord withTargetVersion(Long targetVersion) {
        this.targetVersion = targetVersion;
        return this;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public ChatRunRecord withState(String state) {
        this.state = state;
        return this;
    }

    public String getPhase() {
        return phase;
    }

    public void setPhase(String phase) {
        this.phase = phase;
    }

    public ChatRunRecord withPhase(String phase) {
        this.phase = phase;
        return this;
    }

    public Long getRevision() {
        return revision;
    }

    public void setRevision(Long revision) {
        this.revision = revision;
    }

    public ChatRunRecord withRevision(Long revision) {
        this.revision = revision;
        return this;
    }

    public Long getLastSeq() {
        return lastSeq;
    }

    public void setLastSeq(Long lastSeq) {
        this.lastSeq = lastSeq;
    }

    public ChatRunRecord withLastSeq(Long lastSeq) {
        this.lastSeq = lastSeq;
        return this;
    }

    public String getClaimToken() {
        return claimToken;
    }

    public void setClaimToken(String claimToken) {
        this.claimToken = claimToken;
    }

    public ChatRunRecord withClaimToken(String claimToken) {
        this.claimToken = claimToken;
        return this;
    }

    public Long getClaimEpoch() {
        return claimEpoch;
    }

    public void setClaimEpoch(Long claimEpoch) {
        this.claimEpoch = claimEpoch;
    }

    public ChatRunRecord withClaimEpoch(Long claimEpoch) {
        this.claimEpoch = claimEpoch;
        return this;
    }

    public LocalDateTime getLeaseUntil() {
        return leaseUntil;
    }

    public void setLeaseUntil(LocalDateTime leaseUntil) {
        this.leaseUntil = leaseUntil;
    }

    public ChatRunRecord withLeaseUntil(LocalDateTime leaseUntil) {
        this.leaseUntil = leaseUntil;
        return this;
    }

    public LocalDateTime getDeadline() {
        return deadline;
    }

    public void setDeadline(LocalDateTime deadline) {
        this.deadline = deadline;
    }

    public ChatRunRecord withDeadline(LocalDateTime deadline) {
        this.deadline = deadline;
        return this;
    }

    public LocalDateTime getNextWakeAt() {
        return nextWakeAt;
    }

    public void setNextWakeAt(LocalDateTime nextWakeAt) {
        this.nextWakeAt = nextWakeAt;
    }

    public ChatRunRecord withNextWakeAt(LocalDateTime nextWakeAt) {
        this.nextWakeAt = nextWakeAt;
        return this;
    }

    public LocalDateTime getRetryAt() {
        return retryAt;
    }

    public void setRetryAt(LocalDateTime retryAt) {
        this.retryAt = retryAt;
    }

    public ChatRunRecord withRetryAt(LocalDateTime retryAt) {
        this.retryAt = retryAt;
        return this;
    }

    public Integer getRetryCount() {
        return retryCount;
    }

    public void setRetryCount(Integer retryCount) {
        this.retryCount = retryCount;
    }

    public ChatRunRecord withRetryCount(Integer retryCount) {
        this.retryCount = retryCount;
        return this;
    }

    public LocalDateTime getCancelRequestedAt() {
        return cancelRequestedAt;
    }

    public void setCancelRequestedAt(LocalDateTime cancelRequestedAt) {
        this.cancelRequestedAt = cancelRequestedAt;
    }

    public ChatRunRecord withCancelRequestedAt(LocalDateTime cancelRequestedAt) {
        this.cancelRequestedAt = cancelRequestedAt;
        return this;
    }

    public String getMemoryTurnId() {
        return memoryTurnId;
    }

    public void setMemoryTurnId(String memoryTurnId) {
        this.memoryTurnId = memoryTurnId;
    }

    public ChatRunRecord withMemoryTurnId(String memoryTurnId) {
        this.memoryTurnId = memoryTurnId;
        return this;
    }

    public Long getSourceMessageId() {
        return sourceMessageId;
    }

    public void setSourceMessageId(Long sourceMessageId) {
        this.sourceMessageId = sourceMessageId;
    }

    public ChatRunRecord withSourceMessageId(Long sourceMessageId) {
        this.sourceMessageId = sourceMessageId;
        return this;
    }

    public Long getResultMessageId() {
        return resultMessageId;
    }

    public void setResultMessageId(Long resultMessageId) {
        this.resultMessageId = resultMessageId;
    }

    public ChatRunRecord withResultMessageId(Long resultMessageId) {
        this.resultMessageId = resultMessageId;
        return this;
    }

    public String getPromptBinding() {
        return promptBinding;
    }

    public void setPromptBinding(String promptBinding) {
        this.promptBinding = promptBinding;
    }

    public ChatRunRecord withPromptBinding(String promptBinding) {
        this.promptBinding = promptBinding;
        return this;
    }

    public String getBudgetLimits() {
        return budgetLimits;
    }

    public void setBudgetLimits(String budgetLimits) {
        this.budgetLimits = budgetLimits;
    }

    public ChatRunRecord withBudgetLimits(String budgetLimits) {
        this.budgetLimits = budgetLimits;
        return this;
    }

    public String getBudgetReserved() {
        return budgetReserved;
    }

    public void setBudgetReserved(String budgetReserved) {
        this.budgetReserved = budgetReserved;
    }

    public ChatRunRecord withBudgetReserved(String budgetReserved) {
        this.budgetReserved = budgetReserved;
        return this;
    }

    public String getBudgetReported() {
        return budgetReported;
    }

    public void setBudgetReported(String budgetReported) {
        this.budgetReported = budgetReported;
    }

    public ChatRunRecord withBudgetReported(String budgetReported) {
        this.budgetReported = budgetReported;
        return this;
    }

    public String getCheckpointRef() {
        return checkpointRef;
    }

    public void setCheckpointRef(String checkpointRef) {
        this.checkpointRef = checkpointRef;
    }

    public ChatRunRecord withCheckpointRef(String checkpointRef) {
        this.checkpointRef = checkpointRef;
        return this;
    }

    public String getResultRef() {
        return resultRef;
    }

    public void setResultRef(String resultRef) {
        this.resultRef = resultRef;
    }

    public ChatRunRecord withResultRef(String resultRef) {
        this.resultRef = resultRef;
        return this;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    public ChatRunRecord withErrorCode(String errorCode) {
        this.errorCode = errorCode;
        return this;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    public ChatRunRecord withCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
        return this;
    }

    public LocalDateTime getGcAfter() {
        return gcAfter;
    }

    public void setGcAfter(LocalDateTime gcAfter) {
        this.gcAfter = gcAfter;
    }

    public ChatRunRecord withGcAfter(LocalDateTime gcAfter) {
        this.gcAfter = gcAfter;
        return this;
    }

    public LocalDateTime getGmtCreate() {
        return gmtCreate;
    }

    public void setGmtCreate(LocalDateTime gmtCreate) {
        this.gmtCreate = gmtCreate;
    }

    public ChatRunRecord withGmtCreate(LocalDateTime gmtCreate) {
        this.gmtCreate = gmtCreate;
        return this;
    }

    public LocalDateTime getGmtModified() {
        return gmtModified;
    }

    public void setGmtModified(LocalDateTime gmtModified) {
        this.gmtModified = gmtModified;
    }

    public ChatRunRecord withGmtModified(LocalDateTime gmtModified) {
        this.gmtModified = gmtModified;
        return this;
    }
}
