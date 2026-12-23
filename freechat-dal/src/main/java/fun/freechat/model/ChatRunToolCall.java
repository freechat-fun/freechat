package fun.freechat.model;

import java.io.Serializable;
import java.time.LocalDateTime;

public class ChatRunToolCall implements Serializable {
    private static final long serialVersionUID = 1L;

    private String toolCallId;
    private String runId;
    private Long targetVersion;
    private Integer stepNo;
    private Integer ordinal;
    private String providerToolId;
    private String toolName;
    private String capabilityHash;
    private String argumentsHash;
    private String argumentsRef;
    private String effect;
    private String state;
    private String idempotencyKey;
    private String receiptRef;
    private String resultRef;
    private String approvalHash;
    private LocalDateTime approvalExpiresAt;
    private String approvalState;
    private String decisionUserId;
    private LocalDateTime decisionAt;
    private String errorCode;
    private LocalDateTime startedAt;
    private LocalDateTime settledAt;
    private LocalDateTime gmtCreate;
    private LocalDateTime gmtModified;

    public String getToolCallId() {
        return toolCallId;
    }

    public void setToolCallId(String toolCallId) {
        this.toolCallId = toolCallId;
    }

    public ChatRunToolCall withToolCallId(String toolCallId) {
        this.toolCallId = toolCallId;
        return this;
    }

    public String getRunId() {
        return runId;
    }

    public void setRunId(String runId) {
        this.runId = runId;
    }

    public ChatRunToolCall withRunId(String runId) {
        this.runId = runId;
        return this;
    }

    public Long getTargetVersion() {
        return targetVersion;
    }

    public void setTargetVersion(Long targetVersion) {
        this.targetVersion = targetVersion;
    }

    public ChatRunToolCall withTargetVersion(Long targetVersion) {
        this.targetVersion = targetVersion;
        return this;
    }

    public Integer getStepNo() {
        return stepNo;
    }

    public void setStepNo(Integer stepNo) {
        this.stepNo = stepNo;
    }

    public ChatRunToolCall withStepNo(Integer stepNo) {
        this.stepNo = stepNo;
        return this;
    }

    public Integer getOrdinal() {
        return ordinal;
    }

    public void setOrdinal(Integer ordinal) {
        this.ordinal = ordinal;
    }

    public ChatRunToolCall withOrdinal(Integer ordinal) {
        this.ordinal = ordinal;
        return this;
    }

    public String getProviderToolId() {
        return providerToolId;
    }

    public void setProviderToolId(String providerToolId) {
        this.providerToolId = providerToolId;
    }

    public ChatRunToolCall withProviderToolId(String providerToolId) {
        this.providerToolId = providerToolId;
        return this;
    }

    public String getToolName() {
        return toolName;
    }

    public void setToolName(String toolName) {
        this.toolName = toolName;
    }

    public ChatRunToolCall withToolName(String toolName) {
        this.toolName = toolName;
        return this;
    }

    public String getCapabilityHash() {
        return capabilityHash;
    }

    public void setCapabilityHash(String capabilityHash) {
        this.capabilityHash = capabilityHash;
    }

    public ChatRunToolCall withCapabilityHash(String capabilityHash) {
        this.capabilityHash = capabilityHash;
        return this;
    }

    public String getArgumentsHash() {
        return argumentsHash;
    }

    public void setArgumentsHash(String argumentsHash) {
        this.argumentsHash = argumentsHash;
    }

    public ChatRunToolCall withArgumentsHash(String argumentsHash) {
        this.argumentsHash = argumentsHash;
        return this;
    }

    public String getArgumentsRef() {
        return argumentsRef;
    }

    public void setArgumentsRef(String argumentsRef) {
        this.argumentsRef = argumentsRef;
    }

    public ChatRunToolCall withArgumentsRef(String argumentsRef) {
        this.argumentsRef = argumentsRef;
        return this;
    }

    public String getEffect() {
        return effect;
    }

    public void setEffect(String effect) {
        this.effect = effect;
    }

    public ChatRunToolCall withEffect(String effect) {
        this.effect = effect;
        return this;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public ChatRunToolCall withState(String state) {
        this.state = state;
        return this;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }

    public ChatRunToolCall withIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
        return this;
    }

    public String getReceiptRef() {
        return receiptRef;
    }

    public void setReceiptRef(String receiptRef) {
        this.receiptRef = receiptRef;
    }

    public ChatRunToolCall withReceiptRef(String receiptRef) {
        this.receiptRef = receiptRef;
        return this;
    }

    public String getResultRef() {
        return resultRef;
    }

    public void setResultRef(String resultRef) {
        this.resultRef = resultRef;
    }

    public ChatRunToolCall withResultRef(String resultRef) {
        this.resultRef = resultRef;
        return this;
    }

    public String getApprovalHash() {
        return approvalHash;
    }

    public void setApprovalHash(String approvalHash) {
        this.approvalHash = approvalHash;
    }

    public ChatRunToolCall withApprovalHash(String approvalHash) {
        this.approvalHash = approvalHash;
        return this;
    }

    public LocalDateTime getApprovalExpiresAt() {
        return approvalExpiresAt;
    }

    public void setApprovalExpiresAt(LocalDateTime approvalExpiresAt) {
        this.approvalExpiresAt = approvalExpiresAt;
    }

    public ChatRunToolCall withApprovalExpiresAt(LocalDateTime approvalExpiresAt) {
        this.approvalExpiresAt = approvalExpiresAt;
        return this;
    }

    public String getApprovalState() {
        return approvalState;
    }

    public void setApprovalState(String approvalState) {
        this.approvalState = approvalState;
    }

    public ChatRunToolCall withApprovalState(String approvalState) {
        this.approvalState = approvalState;
        return this;
    }

    public String getDecisionUserId() {
        return decisionUserId;
    }

    public void setDecisionUserId(String decisionUserId) {
        this.decisionUserId = decisionUserId;
    }

    public ChatRunToolCall withDecisionUserId(String decisionUserId) {
        this.decisionUserId = decisionUserId;
        return this;
    }

    public LocalDateTime getDecisionAt() {
        return decisionAt;
    }

    public void setDecisionAt(LocalDateTime decisionAt) {
        this.decisionAt = decisionAt;
    }

    public ChatRunToolCall withDecisionAt(LocalDateTime decisionAt) {
        this.decisionAt = decisionAt;
        return this;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    public ChatRunToolCall withErrorCode(String errorCode) {
        this.errorCode = errorCode;
        return this;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(LocalDateTime startedAt) {
        this.startedAt = startedAt;
    }

    public ChatRunToolCall withStartedAt(LocalDateTime startedAt) {
        this.startedAt = startedAt;
        return this;
    }

    public LocalDateTime getSettledAt() {
        return settledAt;
    }

    public void setSettledAt(LocalDateTime settledAt) {
        this.settledAt = settledAt;
    }

    public ChatRunToolCall withSettledAt(LocalDateTime settledAt) {
        this.settledAt = settledAt;
        return this;
    }

    public LocalDateTime getGmtCreate() {
        return gmtCreate;
    }

    public void setGmtCreate(LocalDateTime gmtCreate) {
        this.gmtCreate = gmtCreate;
    }

    public ChatRunToolCall withGmtCreate(LocalDateTime gmtCreate) {
        this.gmtCreate = gmtCreate;
        return this;
    }

    public LocalDateTime getGmtModified() {
        return gmtModified;
    }

    public void setGmtModified(LocalDateTime gmtModified) {
        this.gmtModified = gmtModified;
    }

    public ChatRunToolCall withGmtModified(LocalDateTime gmtModified) {
        this.gmtModified = gmtModified;
        return this;
    }
}
