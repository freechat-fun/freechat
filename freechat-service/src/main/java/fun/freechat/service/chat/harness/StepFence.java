package fun.freechat.service.chat.harness;

public record StepFence(String runId, long targetVersion, int stepNo, String claimToken, long claimEpoch) {
    public StepFence {
        if (runId == null
                || runId.isBlank()
                || stepNo <= 0
                || claimToken == null
                || claimToken.isBlank()
                || claimEpoch <= 0) {
            throw new IllegalArgumentException("Invalid step fence");
        }
    }
}
