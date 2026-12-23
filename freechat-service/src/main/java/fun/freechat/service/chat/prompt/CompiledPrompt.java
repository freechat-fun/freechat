package fun.freechat.service.chat.prompt;

import dev.langchain4j.data.message.SystemMessage;

public record CompiledPrompt(
        String staticPrefix, String dynamicContext, SystemMessage systemMessage, PromptBinding binding) {}
