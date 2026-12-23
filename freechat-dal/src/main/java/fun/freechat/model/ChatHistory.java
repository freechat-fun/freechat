package fun.freechat.model;

import java.io.Serializable;
import java.time.LocalDateTime;

public class ChatHistory implements Serializable {
    private Long id;

    private String memoryId;

    private LocalDateTime gmtCreate;

    private LocalDateTime gmtModified;

    private Byte enabled;

    private Long tgMessageId;

    private String turnId;

    private String recordKind;

    private String messageOrigin;

    private String systemMessageRef;

    private Long episode;

    private String runId;

    private String message;

    private String ext;

    private String sourceMessage;

    private static final long serialVersionUID = 1L;

    public Long getId() {
        return id;
    }

    public ChatHistory withId(Long id) {
        this.setId(id);
        return this;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getMemoryId() {
        return memoryId;
    }

    public ChatHistory withMemoryId(String memoryId) {
        this.setMemoryId(memoryId);
        return this;
    }

    public void setMemoryId(String memoryId) {
        this.memoryId = memoryId;
    }

    public LocalDateTime getGmtCreate() {
        return gmtCreate;
    }

    public ChatHistory withGmtCreate(LocalDateTime gmtCreate) {
        this.setGmtCreate(gmtCreate);
        return this;
    }

    public void setGmtCreate(LocalDateTime gmtCreate) {
        this.gmtCreate = gmtCreate;
    }

    public LocalDateTime getGmtModified() {
        return gmtModified;
    }

    public ChatHistory withGmtModified(LocalDateTime gmtModified) {
        this.setGmtModified(gmtModified);
        return this;
    }

    public void setGmtModified(LocalDateTime gmtModified) {
        this.gmtModified = gmtModified;
    }

    public Byte getEnabled() {
        return enabled;
    }

    public ChatHistory withEnabled(Byte enabled) {
        this.setEnabled(enabled);
        return this;
    }

    public void setEnabled(Byte enabled) {
        this.enabled = enabled;
    }

    public Long getTgMessageId() {
        return tgMessageId;
    }

    public ChatHistory withTgMessageId(Long tgMessageId) {
        this.setTgMessageId(tgMessageId);
        return this;
    }

    public void setTgMessageId(Long tgMessageId) {
        this.tgMessageId = tgMessageId;
    }

    public String getTurnId() {
        return turnId;
    }

    public ChatHistory withTurnId(String turnId) {
        this.setTurnId(turnId);
        return this;
    }

    public void setTurnId(String turnId) {
        this.turnId = turnId;
    }

    public String getRecordKind() {
        return recordKind;
    }

    public ChatHistory withRecordKind(String recordKind) {
        this.setRecordKind(recordKind);
        return this;
    }

    public void setRecordKind(String recordKind) {
        this.recordKind = recordKind;
    }

    public String getMessageOrigin() {
        return messageOrigin;
    }

    public ChatHistory withMessageOrigin(String messageOrigin) {
        this.setMessageOrigin(messageOrigin);
        return this;
    }

    public void setMessageOrigin(String messageOrigin) {
        this.messageOrigin = messageOrigin;
    }

    public String getSystemMessageRef() {
        return systemMessageRef;
    }

    public ChatHistory withSystemMessageRef(String systemMessageRef) {
        this.setSystemMessageRef(systemMessageRef);
        return this;
    }

    public void setSystemMessageRef(String systemMessageRef) {
        this.systemMessageRef = systemMessageRef;
    }

    public Long getEpisode() {
        return episode;
    }

    public ChatHistory withEpisode(Long episode) {
        this.setEpisode(episode);
        return this;
    }

    public void setEpisode(Long episode) {
        this.episode = episode;
    }

    public String getRunId() {
        return runId;
    }

    public ChatHistory withRunId(String runId) {
        this.setRunId(runId);
        return this;
    }

    public void setRunId(String runId) {
        this.runId = runId;
    }

    public String getMessage() {
        return message;
    }

    public ChatHistory withMessage(String message) {
        this.setMessage(message);
        return this;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getExt() {
        return ext;
    }

    public ChatHistory withExt(String ext) {
        this.setExt(ext);
        return this;
    }

    public void setExt(String ext) {
        this.ext = ext;
    }

    public String getSourceMessage() {
        return sourceMessage;
    }

    public ChatHistory withSourceMessage(String sourceMessage) {
        this.setSourceMessage(sourceMessage);
        return this;
    }

    public void setSourceMessage(String sourceMessage) {
        this.sourceMessage = sourceMessage;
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
        ChatHistory other = (ChatHistory) that;
        return (this.getId() == null ? other.getId() == null : this.getId().equals(other.getId()))
            && (this.getMemoryId() == null ? other.getMemoryId() == null : this.getMemoryId().equals(other.getMemoryId()))
            && (this.getGmtCreate() == null ? other.getGmtCreate() == null : this.getGmtCreate().equals(other.getGmtCreate()))
            && (this.getGmtModified() == null ? other.getGmtModified() == null : this.getGmtModified().equals(other.getGmtModified()))
            && (this.getEnabled() == null ? other.getEnabled() == null : this.getEnabled().equals(other.getEnabled()))
            && (this.getTgMessageId() == null ? other.getTgMessageId() == null : this.getTgMessageId().equals(other.getTgMessageId()))
            && (this.getTurnId() == null ? other.getTurnId() == null : this.getTurnId().equals(other.getTurnId()))
            && (this.getRecordKind() == null ? other.getRecordKind() == null : this.getRecordKind().equals(other.getRecordKind()))
            && (this.getMessageOrigin() == null ? other.getMessageOrigin() == null : this.getMessageOrigin().equals(other.getMessageOrigin()))
            && (this.getSystemMessageRef() == null ? other.getSystemMessageRef() == null : this.getSystemMessageRef().equals(other.getSystemMessageRef()))
            && (this.getEpisode() == null ? other.getEpisode() == null : this.getEpisode().equals(other.getEpisode()))
            && (this.getRunId() == null ? other.getRunId() == null : this.getRunId().equals(other.getRunId()))
            && (this.getMessage() == null ? other.getMessage() == null : this.getMessage().equals(other.getMessage()))
            && (this.getExt() == null ? other.getExt() == null : this.getExt().equals(other.getExt()))
            && (this.getSourceMessage() == null ? other.getSourceMessage() == null : this.getSourceMessage().equals(other.getSourceMessage()));
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((getId() == null) ? 0 : getId().hashCode());
        result = prime * result + ((getMemoryId() == null) ? 0 : getMemoryId().hashCode());
        result = prime * result + ((getGmtCreate() == null) ? 0 : getGmtCreate().hashCode());
        result = prime * result + ((getGmtModified() == null) ? 0 : getGmtModified().hashCode());
        result = prime * result + ((getEnabled() == null) ? 0 : getEnabled().hashCode());
        result = prime * result + ((getTgMessageId() == null) ? 0 : getTgMessageId().hashCode());
        result = prime * result + ((getTurnId() == null) ? 0 : getTurnId().hashCode());
        result = prime * result + ((getRecordKind() == null) ? 0 : getRecordKind().hashCode());
        result = prime * result + ((getMessageOrigin() == null) ? 0 : getMessageOrigin().hashCode());
        result = prime * result + ((getSystemMessageRef() == null) ? 0 : getSystemMessageRef().hashCode());
        result = prime * result + ((getEpisode() == null) ? 0 : getEpisode().hashCode());
        result = prime * result + ((getRunId() == null) ? 0 : getRunId().hashCode());
        result = prime * result + ((getMessage() == null) ? 0 : getMessage().hashCode());
        result = prime * result + ((getExt() == null) ? 0 : getExt().hashCode());
        result = prime * result + ((getSourceMessage() == null) ? 0 : getSourceMessage().hashCode());
        return result;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append(getClass().getSimpleName());
        sb.append(" [");
        sb.append("Hash = ").append(hashCode());
        sb.append(", id=").append(id);
        sb.append(", memoryId=").append(memoryId);
        sb.append(", gmtCreate=").append(gmtCreate);
        sb.append(", gmtModified=").append(gmtModified);
        sb.append(", enabled=").append(enabled);
        sb.append(", tgMessageId=").append(tgMessageId);
        sb.append(", turnId=").append(turnId);
        sb.append(", recordKind=").append(recordKind);
        sb.append(", messageOrigin=").append(messageOrigin);
        sb.append(", systemMessageRef=").append(systemMessageRef);
        sb.append(", episode=").append(episode);
        sb.append(", runId=").append(runId);
        sb.append(", message=").append(message);
        sb.append(", ext=").append(ext);
        sb.append(", sourceMessage=").append(sourceMessage);
        sb.append(", serialVersionUID=").append(serialVersionUID);
        sb.append("]");
        return sb.toString();
    }
}