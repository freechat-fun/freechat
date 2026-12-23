package fun.freechat.model;

import java.io.Serializable;
import java.time.LocalDateTime;

public class ChatRunEventRecord implements Serializable {
    private static final long serialVersionUID = 1L;

    private String runId;
    private Long seq;
    private String eventKey;
    private String eventType;
    private Integer schemaVersion;
    private String visibility;
    private String payload;
    private LocalDateTime timestamp;
    private LocalDateTime gmtCreate;
    private LocalDateTime gmtModified;

    public String getRunId() {
        return runId;
    }

    public void setRunId(String runId) {
        this.runId = runId;
    }

    public ChatRunEventRecord withRunId(String runId) {
        this.runId = runId;
        return this;
    }

    public Long getSeq() {
        return seq;
    }

    public void setSeq(Long seq) {
        this.seq = seq;
    }

    public ChatRunEventRecord withSeq(Long seq) {
        this.seq = seq;
        return this;
    }

    public String getEventKey() {
        return eventKey;
    }

    public void setEventKey(String eventKey) {
        this.eventKey = eventKey;
    }

    public ChatRunEventRecord withEventKey(String eventKey) {
        this.eventKey = eventKey;
        return this;
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    public ChatRunEventRecord withEventType(String eventType) {
        this.eventType = eventType;
        return this;
    }

    public Integer getSchemaVersion() {
        return schemaVersion;
    }

    public void setSchemaVersion(Integer schemaVersion) {
        this.schemaVersion = schemaVersion;
    }

    public ChatRunEventRecord withSchemaVersion(Integer schemaVersion) {
        this.schemaVersion = schemaVersion;
        return this;
    }

    public String getVisibility() {
        return visibility;
    }

    public void setVisibility(String visibility) {
        this.visibility = visibility;
    }

    public ChatRunEventRecord withVisibility(String visibility) {
        this.visibility = visibility;
        return this;
    }

    public String getPayload() {
        return payload;
    }

    public void setPayload(String payload) {
        this.payload = payload;
    }

    public ChatRunEventRecord withPayload(String payload) {
        this.payload = payload;
        return this;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public ChatRunEventRecord withTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
        return this;
    }

    public LocalDateTime getGmtCreate() {
        return gmtCreate;
    }

    public void setGmtCreate(LocalDateTime gmtCreate) {
        this.gmtCreate = gmtCreate;
    }

    public ChatRunEventRecord withGmtCreate(LocalDateTime gmtCreate) {
        this.gmtCreate = gmtCreate;
        return this;
    }

    public LocalDateTime getGmtModified() {
        return gmtModified;
    }

    public void setGmtModified(LocalDateTime gmtModified) {
        this.gmtModified = gmtModified;
    }

    public ChatRunEventRecord withGmtModified(LocalDateTime gmtModified) {
        this.gmtModified = gmtModified;
        return this;
    }
}
