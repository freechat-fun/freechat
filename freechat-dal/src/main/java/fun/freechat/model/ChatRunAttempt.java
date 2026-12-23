package fun.freechat.model;

import java.io.Serializable;
import java.time.LocalDateTime;

public class ChatRunAttempt implements Serializable {
    private static final long serialVersionUID = 1L;

    private String attemptId;
    private String runId;
    private Long targetVersion;
    private Integer stepNo;
    private Integer attemptNo;
    private String state;
    private String modelId;
    private String capabilityHash;
    private String requestHash;
    private String requestRef;
    private String providerRequestId;
    private String quotaSubject;
    private String reservation;
    private String reportedUsage;
    private String usageStatus;
    private String errorCode;
    private String diagnosticRef;
    private LocalDateTime dispatchAt;
    private LocalDateTime completedAt;
    private LocalDateTime gmtCreate;
    private LocalDateTime gmtModified;

    public String getAttemptId() {
        return attemptId;
    }

    public void setAttemptId(String attemptId) {
        this.attemptId = attemptId;
    }

    public ChatRunAttempt withAttemptId(String attemptId) {
        this.attemptId = attemptId;
        return this;
    }

    public String getRunId() {
        return runId;
    }

    public void setRunId(String runId) {
        this.runId = runId;
    }

    public ChatRunAttempt withRunId(String runId) {
        this.runId = runId;
        return this;
    }

    public Long getTargetVersion() {
        return targetVersion;
    }

    public void setTargetVersion(Long targetVersion) {
        this.targetVersion = targetVersion;
    }

    public ChatRunAttempt withTargetVersion(Long targetVersion) {
        this.targetVersion = targetVersion;
        return this;
    }

    public Integer getStepNo() {
        return stepNo;
    }

    public void setStepNo(Integer stepNo) {
        this.stepNo = stepNo;
    }

    public ChatRunAttempt withStepNo(Integer stepNo) {
        this.stepNo = stepNo;
        return this;
    }

    public Integer getAttemptNo() {
        return attemptNo;
    }

    public void setAttemptNo(Integer attemptNo) {
        this.attemptNo = attemptNo;
    }

    public ChatRunAttempt withAttemptNo(Integer attemptNo) {
        this.attemptNo = attemptNo;
        return this;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public ChatRunAttempt withState(String state) {
        this.state = state;
        return this;
    }

    public String getModelId() {
        return modelId;
    }

    public void setModelId(String modelId) {
        this.modelId = modelId;
    }

    public ChatRunAttempt withModelId(String modelId) {
        this.modelId = modelId;
        return this;
    }

    public String getCapabilityHash() {
        return capabilityHash;
    }

    public void setCapabilityHash(String capabilityHash) {
        this.capabilityHash = capabilityHash;
    }

    public ChatRunAttempt withCapabilityHash(String capabilityHash) {
        this.capabilityHash = capabilityHash;
        return this;
    }

    public String getRequestHash() {
        return requestHash;
    }

    public void setRequestHash(String requestHash) {
        this.requestHash = requestHash;
    }

    public ChatRunAttempt withRequestHash(String requestHash) {
        this.requestHash = requestHash;
        return this;
    }

    public String getRequestRef() {
        return requestRef;
    }

    public void setRequestRef(String requestRef) {
        this.requestRef = requestRef;
    }

    public ChatRunAttempt withRequestRef(String requestRef) {
        this.requestRef = requestRef;
        return this;
    }

    public String getProviderRequestId() {
        return providerRequestId;
    }

    public void setProviderRequestId(String providerRequestId) {
        this.providerRequestId = providerRequestId;
    }

    public ChatRunAttempt withProviderRequestId(String providerRequestId) {
        this.providerRequestId = providerRequestId;
        return this;
    }

    public String getQuotaSubject() {
        return quotaSubject;
    }

    public void setQuotaSubject(String quotaSubject) {
        this.quotaSubject = quotaSubject;
    }

    public ChatRunAttempt withQuotaSubject(String quotaSubject) {
        this.quotaSubject = quotaSubject;
        return this;
    }

    public String getReservation() {
        return reservation;
    }

    public void setReservation(String reservation) {
        this.reservation = reservation;
    }

    public ChatRunAttempt withReservation(String reservation) {
        this.reservation = reservation;
        return this;
    }

    public String getReportedUsage() {
        return reportedUsage;
    }

    public void setReportedUsage(String reportedUsage) {
        this.reportedUsage = reportedUsage;
    }

    public ChatRunAttempt withReportedUsage(String reportedUsage) {
        this.reportedUsage = reportedUsage;
        return this;
    }

    public String getUsageStatus() {
        return usageStatus;
    }

    public void setUsageStatus(String usageStatus) {
        this.usageStatus = usageStatus;
    }

    public ChatRunAttempt withUsageStatus(String usageStatus) {
        this.usageStatus = usageStatus;
        return this;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    public ChatRunAttempt withErrorCode(String errorCode) {
        this.errorCode = errorCode;
        return this;
    }

    public String getDiagnosticRef() {
        return diagnosticRef;
    }

    public void setDiagnosticRef(String diagnosticRef) {
        this.diagnosticRef = diagnosticRef;
    }

    public ChatRunAttempt withDiagnosticRef(String diagnosticRef) {
        this.diagnosticRef = diagnosticRef;
        return this;
    }

    public LocalDateTime getDispatchAt() {
        return dispatchAt;
    }

    public void setDispatchAt(LocalDateTime dispatchAt) {
        this.dispatchAt = dispatchAt;
    }

    public ChatRunAttempt withDispatchAt(LocalDateTime dispatchAt) {
        this.dispatchAt = dispatchAt;
        return this;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    public ChatRunAttempt withCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
        return this;
    }

    public LocalDateTime getGmtCreate() {
        return gmtCreate;
    }

    public void setGmtCreate(LocalDateTime gmtCreate) {
        this.gmtCreate = gmtCreate;
    }

    public ChatRunAttempt withGmtCreate(LocalDateTime gmtCreate) {
        this.gmtCreate = gmtCreate;
        return this;
    }

    public LocalDateTime getGmtModified() {
        return gmtModified;
    }

    public void setGmtModified(LocalDateTime gmtModified) {
        this.gmtModified = gmtModified;
    }

    public ChatRunAttempt withGmtModified(LocalDateTime gmtModified) {
        this.gmtModified = gmtModified;
        return this;
    }
}
