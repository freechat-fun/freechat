package fun.freechat.service.chat.harness;

public enum RunEventVisibility {
    PUBLIC("public"),
    INTERNAL("internal");

    private final String text;

    RunEventVisibility(String text) {
        this.text = text;
    }

    public String text() {
        return text;
    }
}
