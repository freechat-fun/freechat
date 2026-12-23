package fun.freechat.service.chat.harness;

public class RunForbiddenException extends IllegalStateException {
    private final String errorCode;

    public RunForbiddenException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public String errorCode() {
        return errorCode;
    }
}
