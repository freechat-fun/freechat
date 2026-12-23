package fun.freechat.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ChatRunQuota implements Serializable {
    private static final long serialVersionUID = 1L;

    private String quotaSubject;
    private Byte seeded;
    private Long settledTokens;
    private Long settledMessages;
    private Long reservedTokens;
    private Long reservedMessages;
    private BigDecimal settledLiveSeconds;
    private BigDecimal reservedLiveSeconds;
    private Integer activeLiveConnections;
    private Long revision;
    private LocalDateTime gmtCreate;
    private LocalDateTime gmtModified;

    public String getQuotaSubject() {
        return quotaSubject;
    }

    public void setQuotaSubject(String quotaSubject) {
        this.quotaSubject = quotaSubject;
    }

    public ChatRunQuota withQuotaSubject(String quotaSubject) {
        this.quotaSubject = quotaSubject;
        return this;
    }

    public Byte getSeeded() {
        return seeded;
    }

    public void setSeeded(Byte seeded) {
        this.seeded = seeded;
    }

    public ChatRunQuota withSeeded(Byte seeded) {
        this.seeded = seeded;
        return this;
    }

    public Long getSettledTokens() {
        return settledTokens;
    }

    public void setSettledTokens(Long settledTokens) {
        this.settledTokens = settledTokens;
    }

    public ChatRunQuota withSettledTokens(Long settledTokens) {
        this.settledTokens = settledTokens;
        return this;
    }

    public Long getSettledMessages() {
        return settledMessages;
    }

    public void setSettledMessages(Long settledMessages) {
        this.settledMessages = settledMessages;
    }

    public ChatRunQuota withSettledMessages(Long settledMessages) {
        this.settledMessages = settledMessages;
        return this;
    }

    public Long getReservedTokens() {
        return reservedTokens;
    }

    public void setReservedTokens(Long reservedTokens) {
        this.reservedTokens = reservedTokens;
    }

    public ChatRunQuota withReservedTokens(Long reservedTokens) {
        this.reservedTokens = reservedTokens;
        return this;
    }

    public Long getReservedMessages() {
        return reservedMessages;
    }

    public void setReservedMessages(Long reservedMessages) {
        this.reservedMessages = reservedMessages;
    }

    public ChatRunQuota withReservedMessages(Long reservedMessages) {
        this.reservedMessages = reservedMessages;
        return this;
    }

    public BigDecimal getSettledLiveSeconds() {
        return settledLiveSeconds;
    }

    public void setSettledLiveSeconds(BigDecimal settledLiveSeconds) {
        this.settledLiveSeconds = settledLiveSeconds;
    }

    public ChatRunQuota withSettledLiveSeconds(BigDecimal settledLiveSeconds) {
        this.settledLiveSeconds = settledLiveSeconds;
        return this;
    }

    public BigDecimal getReservedLiveSeconds() {
        return reservedLiveSeconds;
    }

    public void setReservedLiveSeconds(BigDecimal reservedLiveSeconds) {
        this.reservedLiveSeconds = reservedLiveSeconds;
    }

    public ChatRunQuota withReservedLiveSeconds(BigDecimal reservedLiveSeconds) {
        this.reservedLiveSeconds = reservedLiveSeconds;
        return this;
    }

    public Integer getActiveLiveConnections() {
        return activeLiveConnections;
    }

    public void setActiveLiveConnections(Integer activeLiveConnections) {
        this.activeLiveConnections = activeLiveConnections;
    }

    public ChatRunQuota withActiveLiveConnections(Integer activeLiveConnections) {
        this.activeLiveConnections = activeLiveConnections;
        return this;
    }

    public Long getRevision() {
        return revision;
    }

    public void setRevision(Long revision) {
        this.revision = revision;
    }

    public ChatRunQuota withRevision(Long revision) {
        this.revision = revision;
        return this;
    }

    public LocalDateTime getGmtCreate() {
        return gmtCreate;
    }

    public void setGmtCreate(LocalDateTime gmtCreate) {
        this.gmtCreate = gmtCreate;
    }

    public ChatRunQuota withGmtCreate(LocalDateTime gmtCreate) {
        this.gmtCreate = gmtCreate;
        return this;
    }

    public LocalDateTime getGmtModified() {
        return gmtModified;
    }

    public void setGmtModified(LocalDateTime gmtModified) {
        this.gmtModified = gmtModified;
    }

    public ChatRunQuota withGmtModified(LocalDateTime gmtModified) {
        this.gmtModified = gmtModified;
        return this;
    }
}
