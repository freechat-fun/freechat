package fun.freechat.service.chat.harness;

public record ModelAttemptIdentity(String runId, long targetVersion, int stepNo, int attemptNo) {
    public ModelAttemptIdentity {
        if (runId == null || runId.isBlank() || stepNo <= 0 || attemptNo <= 0) {
            throw new IllegalArgumentException("Invalid model attempt identity");
        }
    }
}
