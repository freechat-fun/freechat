package fun.freechat.service.chat.harness;

public class RunConflictException extends IllegalStateException {
    private final String errorCode;

    public RunConflictException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public String errorCode() {
        return errorCode;
    }
}
