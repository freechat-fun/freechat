package fun.freechat.service.chat.harness;

public class RunGoneException extends IllegalStateException {
    private final String errorCode;

    public RunGoneException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public String errorCode() {
        return errorCode;
    }
}
