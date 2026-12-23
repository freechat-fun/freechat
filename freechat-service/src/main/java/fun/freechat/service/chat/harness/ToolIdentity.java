package fun.freechat.service.chat.harness;

public record ToolIdentity(String runId, long targetVersion, int stepNo, int ordinal) {
    public ToolIdentity {
        if (runId == null || runId.isBlank() || stepNo <= 0 || ordinal < 0) {
            throw new IllegalArgumentException("Invalid tool identity");
        }
    }

    public String stableKey() {
        return runId + ":" + targetVersion + ":" + stepNo + ":" + ordinal;
    }
}
