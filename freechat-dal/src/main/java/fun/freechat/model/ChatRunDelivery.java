package fun.freechat.model;

import java.io.Serializable;
import java.time.LocalDateTime;

public class ChatRunDelivery implements Serializable {
    private static final long serialVersionUID = 1L;

    private String deliveryId;
    private String sourceRunId;
    private Long targetVersion;
    private String chatId;
    private Long generation;
    private String destination;
    private String liveId;
    private Long connectionGeneration;
    private String resultHash;
    private String payloadRef;
    private String state;
    private LocalDateTime dueAt;
    private String claimToken;
    private LocalDateTime leaseUntil;
    private String destinationRunId;
    private Long destinationMessageId;
    private String providerEventId;
    private String delegationId;
    private String errorCode;
    private LocalDateTime gcAfter;
    private LocalDateTime gmtCreate;
    private LocalDateTime gmtModified;

    public String getDeliveryId() {
        return deliveryId;
    }

    public void setDeliveryId(String deliveryId) {
        this.deliveryId = deliveryId;
    }

    public ChatRunDelivery withDeliveryId(String deliveryId) {
        this.deliveryId = deliveryId;
        return this;
    }

    public String getSourceRunId() {
        return sourceRunId;
    }

    public void setSourceRunId(String sourceRunId) {
        this.sourceRunId = sourceRunId;
    }

    public ChatRunDelivery withSourceRunId(String sourceRunId) {
        this.sourceRunId = sourceRunId;
        return this;
    }

    public Long getTargetVersion() {
        return targetVersion;
    }

    public void setTargetVersion(Long targetVersion) {
        this.targetVersion = targetVersion;
    }

    public ChatRunDelivery withTargetVersion(Long targetVersion) {
        this.targetVersion = targetVersion;
        return this;
    }

    public String getChatId() {
        return chatId;
    }

    public void setChatId(String chatId) {
        this.chatId = chatId;
    }

    public ChatRunDelivery withChatId(String chatId) {
        this.chatId = chatId;
        return this;
    }

    public Long getGeneration() {
        return generation;
    }

    public void setGeneration(Long generation) {
        this.generation = generation;
    }

    public ChatRunDelivery withGeneration(Long generation) {
        this.generation = generation;
        return this;
    }

    public String getDestination() {
        return destination;
    }

    public void setDestination(String destination) {
        this.destination = destination;
    }

    public ChatRunDelivery withDestination(String destination) {
        this.destination = destination;
        return this;
    }

    public String getLiveId() {
        return liveId;
    }

    public void setLiveId(String liveId) {
        this.liveId = liveId;
    }

    public ChatRunDelivery withLiveId(String liveId) {
        this.liveId = liveId;
        return this;
    }

    public Long getConnectionGeneration() {
        return connectionGeneration;
    }

    public void setConnectionGeneration(Long connectionGeneration) {
        this.connectionGeneration = connectionGeneration;
    }

    public ChatRunDelivery withConnectionGeneration(Long connectionGeneration) {
        this.connectionGeneration = connectionGeneration;
        return this;
    }

    public String getResultHash() {
        return resultHash;
    }

    public void setResultHash(String resultHash) {
        this.resultHash = resultHash;
    }

    public ChatRunDelivery withResultHash(String resultHash) {
        this.resultHash = resultHash;
        return this;
    }

    public String getPayloadRef() {
        return payloadRef;
    }

    public void setPayloadRef(String payloadRef) {
        this.payloadRef = payloadRef;
    }

    public ChatRunDelivery withPayloadRef(String payloadRef) {
        this.payloadRef = payloadRef;
        return this;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public ChatRunDelivery withState(String state) {
        this.state = state;
        return this;
    }

    public LocalDateTime getDueAt() {
        return dueAt;
    }

    public void setDueAt(LocalDateTime dueAt) {
        this.dueAt = dueAt;
    }

    public ChatRunDelivery withDueAt(LocalDateTime dueAt) {
        this.dueAt = dueAt;
        return this;
    }

    public String getClaimToken() {
        return claimToken;
    }

    public void setClaimToken(String claimToken) {
        this.claimToken = claimToken;
    }

    public ChatRunDelivery withClaimToken(String claimToken) {
        this.claimToken = claimToken;
        return this;
    }

    public LocalDateTime getLeaseUntil() {
        return leaseUntil;
    }

    public void setLeaseUntil(LocalDateTime leaseUntil) {
        this.leaseUntil = leaseUntil;
    }

    public ChatRunDelivery withLeaseUntil(LocalDateTime leaseUntil) {
        this.leaseUntil = leaseUntil;
        return this;
    }

    public String getDestinationRunId() {
        return destinationRunId;
    }

    public void setDestinationRunId(String destinationRunId) {
        this.destinationRunId = destinationRunId;
    }

    public ChatRunDelivery withDestinationRunId(String destinationRunId) {
        this.destinationRunId = destinationRunId;
        return this;
    }

    public Long getDestinationMessageId() {
        return destinationMessageId;
    }

    public void setDestinationMessageId(Long destinationMessageId) {
        this.destinationMessageId = destinationMessageId;
    }

    public ChatRunDelivery withDestinationMessageId(Long destinationMessageId) {
        this.destinationMessageId = destinationMessageId;
        return this;
    }

    public String getProviderEventId() {
        return providerEventId;
    }

    public void setProviderEventId(String providerEventId) {
        this.providerEventId = providerEventId;
    }

    public ChatRunDelivery withProviderEventId(String providerEventId) {
        this.providerEventId = providerEventId;
        return this;
    }

    public String getDelegationId() {
        return delegationId;
    }

    public void setDelegationId(String delegationId) {
        this.delegationId = delegationId;
    }

    public ChatRunDelivery withDelegationId(String delegationId) {
        this.delegationId = delegationId;
        return this;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    public ChatRunDelivery withErrorCode(String errorCode) {
        this.errorCode = errorCode;
        return this;
    }

    public LocalDateTime getGcAfter() {
        return gcAfter;
    }

    public void setGcAfter(LocalDateTime gcAfter) {
        this.gcAfter = gcAfter;
    }

    public ChatRunDelivery withGcAfter(LocalDateTime gcAfter) {
        this.gcAfter = gcAfter;
        return this;
    }

    public LocalDateTime getGmtCreate() {
        return gmtCreate;
    }

    public void setGmtCreate(LocalDateTime gmtCreate) {
        this.gmtCreate = gmtCreate;
    }

    public ChatRunDelivery withGmtCreate(LocalDateTime gmtCreate) {
        this.gmtCreate = gmtCreate;
        return this;
    }

    public LocalDateTime getGmtModified() {
        return gmtModified;
    }

    public void setGmtModified(LocalDateTime gmtModified) {
        this.gmtModified = gmtModified;
    }

    public ChatRunDelivery withGmtModified(LocalDateTime gmtModified) {
        this.gmtModified = gmtModified;
        return this;
    }
}
