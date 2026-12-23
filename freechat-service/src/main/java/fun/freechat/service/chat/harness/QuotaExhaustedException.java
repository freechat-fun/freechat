package fun.freechat.service.chat.harness;

public class QuotaExhaustedException extends IllegalStateException {
    private final String errorCode;

    public QuotaExhaustedException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public String errorCode() {
        return errorCode;
    }
}
