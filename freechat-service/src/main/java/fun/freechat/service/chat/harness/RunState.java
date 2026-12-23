package fun.freechat.service.chat.harness;

public enum RunState {
    QUEUED(false),
    RUNNING(false),
    WAITING_APPROVAL(false),
    WAITING_EXTERNAL(false),
    RETRY_WAIT(false),
    SUCCEEDED(true),
    PARTIAL(true),
    FAILED(true),
    CANCELLED(true),
    TIMED_OUT(true),
    UNKNOWN(true),
    NEEDS_RESTART(true);

    private final boolean terminal;

    RunState(boolean terminal) {
        this.terminal = terminal;
    }

    public boolean isTerminal() {
        return terminal;
    }

    public static RunState fromText(String text) {
        return RunState.valueOf(text);
    }
}
