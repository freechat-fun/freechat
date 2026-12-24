package fun.freechat.service.chat.live;

public enum LiveSessionState {
    CREATING,
    ACTIVE,
    IDLE,
    CLOSE_REQUESTED,
    CLOSED_CONFIRMED,
    CLOSED_UNCONFIRMED;

    public boolean isTerminal() {
        return this == CLOSED_CONFIRMED || this == CLOSED_UNCONFIRMED;
    }
}
