package fun.freechat.service.chat.prompt;

public record PromptBinding(
        String platformVersion,
        String characterVersion,
        String channelVersion,
        String capabilityHash,
        PromptCacheMode cacheMode,
        String staticPrefixHash,
        String renderedHash,
        String snapshotRef) {}
