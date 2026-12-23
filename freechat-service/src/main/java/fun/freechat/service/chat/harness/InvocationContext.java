package fun.freechat.service.chat.harness;

import fun.freechat.service.chat.prompt.PromptBinding;

public record InvocationContext(
        String chatId,
        String userId,
        String characterUid,
        String backendId,
        long generation,
        String runId,
        String rootRunId,
        long targetVersion,
        DriverKind driver,
        PromptBinding promptBinding,
        RunLease lease,
        int maxToolRounds) {}
