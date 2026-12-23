package fun.freechat.service.chat.harness;

public class RunNotFoundException extends IllegalStateException {
    private final String errorCode;

    public RunNotFoundException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public String errorCode() {
        return errorCode;
    }
}
