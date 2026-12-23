package fun.freechat.model;

import java.io.Serializable;
import java.time.LocalDateTime;

public class ChatRunScope implements Serializable {
    private static final long serialVersionUID = 1L;

    private String chatId;
    private String userId;
    private String characterUid;
    private Long generation;
    private String status;
    private Long revision;
    private String activeRunId;
    private LocalDateTime activeLeaseUntil;
    private LocalDateTime gmtCreate;
    private LocalDateTime gmtModified;

    public String getChatId() {
        return chatId;
    }

    public void setChatId(String chatId) {
        this.chatId = chatId;
    }

    public ChatRunScope withChatId(String chatId) {
        this.chatId = chatId;
        return this;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public ChatRunScope withUserId(String userId) {
        this.userId = userId;
        return this;
    }

    public String getCharacterUid() {
        return characterUid;
    }

    public void setCharacterUid(String characterUid) {
        this.characterUid = characterUid;
    }

    public ChatRunScope withCharacterUid(String characterUid) {
        this.characterUid = characterUid;
        return this;
    }

    public Long getGeneration() {
        return generation;
    }

    public void setGeneration(Long generation) {
        this.generation = generation;
    }

    public ChatRunScope withGeneration(Long generation) {
        this.generation = generation;
        return this;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public ChatRunScope withStatus(String status) {
        this.status = status;
        return this;
    }

    public Long getRevision() {
        return revision;
    }

    public void setRevision(Long revision) {
        this.revision = revision;
    }

    public ChatRunScope withRevision(Long revision) {
        this.revision = revision;
        return this;
    }

    public String getActiveRunId() {
        return activeRunId;
    }

    public void setActiveRunId(String activeRunId) {
        this.activeRunId = activeRunId;
    }

    public ChatRunScope withActiveRunId(String activeRunId) {
        this.activeRunId = activeRunId;
        return this;
    }

    public LocalDateTime getActiveLeaseUntil() {
        return activeLeaseUntil;
    }

    public void setActiveLeaseUntil(LocalDateTime activeLeaseUntil) {
        this.activeLeaseUntil = activeLeaseUntil;
    }

    public ChatRunScope withActiveLeaseUntil(LocalDateTime activeLeaseUntil) {
        this.activeLeaseUntil = activeLeaseUntil;
        return this;
    }

    public LocalDateTime getGmtCreate() {
        return gmtCreate;
    }

    public void setGmtCreate(LocalDateTime gmtCreate) {
        this.gmtCreate = gmtCreate;
    }

    public ChatRunScope withGmtCreate(LocalDateTime gmtCreate) {
        this.gmtCreate = gmtCreate;
        return this;
    }

    public LocalDateTime getGmtModified() {
        return gmtModified;
    }

    public void setGmtModified(LocalDateTime gmtModified) {
        this.gmtModified = gmtModified;
    }

    public ChatRunScope withGmtModified(LocalDateTime gmtModified) {
        this.gmtModified = gmtModified;
        return this;
    }
}
