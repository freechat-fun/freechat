package fun.freechat.service.chat.prompt;

public enum PromptChannel {
    TEXT("text-v1"),
    VOICE_LIVE("voice-live-v1"),
    BACKGROUND_TASK("background-task-v1");

    private final String version;

    PromptChannel(String version) {
        this.version = version;
    }

    public String version() {
        return version;
    }
}
