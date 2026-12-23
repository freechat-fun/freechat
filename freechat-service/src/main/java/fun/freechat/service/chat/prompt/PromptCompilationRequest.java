package fun.freechat.service.chat.prompt;

import fun.freechat.service.enums.PromptFormat;
import java.time.Instant;
import java.util.Map;
import lombok.Builder;

@Builder(toBuilder = true)
public record PromptCompilationRequest(
        String chatId,
        String characterLang,
        String characterVersion,
        PromptChannel channel,
        String systemTemplate,
        PromptFormat promptFormat,
        Map<String, Object> baseVariables,
        String messageContext,
        String relevantInformation,
        String taskStatusSummary,
        Instant asOf,
        String capabilitySummary,
        PromptCacheMode configuredMode,
        boolean persistSnapshot) {}
