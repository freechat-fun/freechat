package fun.freechat.service.chat.harness;

import java.time.LocalDateTime;

public record RunLease(
        String runId,
        String chatId,
        long generation,
        long targetVersion,
        String claimToken,
        long claimEpoch,
        LocalDateTime leaseUntil,
        LocalDateTime deadline) {
    public RunLease {
        if (runId == null
                || runId.isBlank()
                || chatId == null
                || chatId.isBlank()
                || claimToken == null
                || claimToken.isBlank()
                || claimEpoch <= 0
                || leaseUntil == null
                || deadline == null) {
            throw new IllegalArgumentException("Invalid run lease");
        }
    }
}
