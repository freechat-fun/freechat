package fun.freechat.service.chat.harness;

import java.util.function.LongConsumer;

/**
 * Explicit SQL commit hook passed into {@code MemoryTurnRepository} / {@code RunBoundChatMemory} so
 * {@code chat_run_quota}, {@code chat_memory_state}, {@code chat_run_scope}, {@code chat_run},
 * {@code chat_history.run_id}, and {@code chat_run_event} commit atomically in a single short transaction
 * following T02 lock ordering.
 */
public record RunCommitBinding(String runId, Runnable beforeMemoryLock, LongConsumer afterMessageInserted) {
    public RunCommitBinding {
        if (runId == null || runId.isBlank()) {
            throw new IllegalArgumentException("runId is required");
        }
    }

    public static RunCommitBinding runOnly(String runId) {
        return new RunCommitBinding(runId, null, null);
    }

    public void runBeforeMemoryLock() {
        if (beforeMemoryLock != null) {
            beforeMemoryLock.run();
        }
    }

    public void runAfterMessageInserted(long messageId) {
        if (afterMessageInserted != null) {
            afterMessageInserted.accept(messageId);
        }
    }
}
