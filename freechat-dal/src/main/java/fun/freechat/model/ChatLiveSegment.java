package fun.freechat.model;

import java.io.Serializable;
import java.time.LocalDateTime;

public class ChatLiveSegment implements Serializable {
    private static final long serialVersionUID = 1L;

    private String liveId;
    private Long segmentSeq;
    private String direction;
    private Long startMs;
    private Long endMs;
    private String textRef;
    private String textHash;
    private String segmentState;
    private String confirmationKind;
    private Long transcriptRevision;
    private Long confirmedMessageId;
    private String playbackState;
    private String playbackEvidence;
    private LocalDateTime gmtCreate;
    private LocalDateTime gmtModified;

    public String getLiveId() {
        return liveId;
    }

    public ChatLiveSegment withLiveId(String liveId) {
        this.liveId = liveId;
        return this;
    }

    public void setLiveId(String liveId) {
        this.liveId = liveId;
    }

    public Long getSegmentSeq() {
        return segmentSeq;
    }

    public ChatLiveSegment withSegmentSeq(Long segmentSeq) {
        this.segmentSeq = segmentSeq;
        return this;
    }

    public void setSegmentSeq(Long segmentSeq) {
        this.segmentSeq = segmentSeq;
    }

    public String getDirection() {
        return direction;
    }

    public ChatLiveSegment withDirection(String direction) {
        this.direction = direction;
        return this;
    }

    public void setDirection(String direction) {
        this.direction = direction;
    }

    public Long getStartMs() {
        return startMs;
    }

    public ChatLiveSegment withStartMs(Long startMs) {
        this.startMs = startMs;
        return this;
    }

    public void setStartMs(Long startMs) {
        this.startMs = startMs;
    }

    public Long getEndMs() {
        return endMs;
    }

    public ChatLiveSegment withEndMs(Long endMs) {
        this.endMs = endMs;
        return this;
    }

    public void setEndMs(Long endMs) {
        this.endMs = endMs;
    }

    public String getTextRef() {
        return textRef;
    }

    public ChatLiveSegment withTextRef(String textRef) {
        this.textRef = textRef;
        return this;
    }

    public void setTextRef(String textRef) {
        this.textRef = textRef;
    }

    public String getTextHash() {
        return textHash;
    }

    public ChatLiveSegment withTextHash(String textHash) {
        this.textHash = textHash;
        return this;
    }

    public void setTextHash(String textHash) {
        this.textHash = textHash;
    }

    public String getSegmentState() {
        return segmentState;
    }

    public ChatLiveSegment withSegmentState(String segmentState) {
        this.segmentState = segmentState;
        return this;
    }

    public void setSegmentState(String segmentState) {
        this.segmentState = segmentState;
    }

    public String getConfirmationKind() {
        return confirmationKind;
    }

    public ChatLiveSegment withConfirmationKind(String confirmationKind) {
        this.confirmationKind = confirmationKind;
        return this;
    }

    public void setConfirmationKind(String confirmationKind) {
        this.confirmationKind = confirmationKind;
    }

    public Long getTranscriptRevision() {
        return transcriptRevision;
    }

    public ChatLiveSegment withTranscriptRevision(Long transcriptRevision) {
        this.transcriptRevision = transcriptRevision;
        return this;
    }

    public void setTranscriptRevision(Long transcriptRevision) {
        this.transcriptRevision = transcriptRevision;
    }

    public Long getConfirmedMessageId() {
        return confirmedMessageId;
    }

    public ChatLiveSegment withConfirmedMessageId(Long confirmedMessageId) {
        this.confirmedMessageId = confirmedMessageId;
        return this;
    }

    public void setConfirmedMessageId(Long confirmedMessageId) {
        this.confirmedMessageId = confirmedMessageId;
    }

    public String getPlaybackState() {
        return playbackState;
    }

    public ChatLiveSegment withPlaybackState(String playbackState) {
        this.playbackState = playbackState;
        return this;
    }

    public void setPlaybackState(String playbackState) {
        this.playbackState = playbackState;
    }

    public String getPlaybackEvidence() {
        return playbackEvidence;
    }

    public ChatLiveSegment withPlaybackEvidence(String playbackEvidence) {
        this.playbackEvidence = playbackEvidence;
        return this;
    }

    public void setPlaybackEvidence(String playbackEvidence) {
        this.playbackEvidence = playbackEvidence;
    }

    public LocalDateTime getGmtCreate() {
        return gmtCreate;
    }

    public ChatLiveSegment withGmtCreate(LocalDateTime gmtCreate) {
        this.gmtCreate = gmtCreate;
        return this;
    }

    public void setGmtCreate(LocalDateTime gmtCreate) {
        this.gmtCreate = gmtCreate;
    }

    public LocalDateTime getGmtModified() {
        return gmtModified;
    }

    public ChatLiveSegment withGmtModified(LocalDateTime gmtModified) {
        this.gmtModified = gmtModified;
        return this;
    }

    public void setGmtModified(LocalDateTime gmtModified) {
        this.gmtModified = gmtModified;
    }
}
