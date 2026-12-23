package fun.freechat.service.chat.prompt;

import static fun.freechat.service.enums.ChatVar.CURRENT_TIME;
import static fun.freechat.service.enums.ChatVar.MESSAGE_CONTEXT;
import static fun.freechat.service.enums.ChatVar.RELEVANT_INFORMATION;

import dev.langchain4j.data.message.SystemMessage;
import fun.freechat.service.chat.SystemPromptSnapshotStore;
import fun.freechat.service.enums.PromptFormat;
import fun.freechat.service.prompt.PromptService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Compiles layered system prompts with single-pass author template evaluation and static/dynamic prefix separation
 * for LLM prompt-cache reuse.
 */
@Service
public class PromptCompiler {
    public static final String DYNAMIC_SECTION_DELIMITER = "\n\n[Dynamic Turn Context | trust=data]\n";
    private static final DateTimeFormatter MINUTE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'").withZone(ZoneOffset.UTC);
    private static final DateTimeFormatter SECOND_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneOffset.UTC);

    private static final Pattern MUSTACHE_DYNAMIC_VARS =
            Pattern.compile("\\{\\{\\{?\\s*(CURRENT_TIME|RELEVANT_INFORMATION|MESSAGE_CONTEXT)\\s*\\}?\\}\\}");
    private static final Pattern FSTRING_DYNAMIC_VARS =
            Pattern.compile("(?<!\\{)\\{\\s*(CURRENT_TIME|RELEVANT_INFORMATION|MESSAGE_CONTEXT)\\s*\\}(?!\\})");

    private final PromptService promptService;
    private final SystemPromptSnapshotStore snapshots;

    @Autowired
    public PromptCompiler(
            PromptService promptService, @Autowired(required = false) SystemPromptSnapshotStore snapshots) {
        this.promptService = Objects.requireNonNull(promptService);
        this.snapshots = snapshots;
    }

    public CompiledPrompt compile(PromptCompilationRequest request) {
        Objects.requireNonNull(request, "PromptCompilationRequest is required");
        PromptChannel channel = request.channel() == null ? PromptChannel.TEXT : request.channel();
        PromptFormat format = request.promptFormat() == null ? PromptFormat.MUSTACHE : request.promptFormat();
        String template = request.systemTemplate() == null ? "" : request.systemTemplate();
        PromptCacheMode mode = resolveCacheMode(request.configuredMode(), template, format);

        String platformLayer = PlatformPromptCatalog.platformPrompt(request.characterLang());
        String channelLayer = PlatformPromptCatalog.channelPrompt(channel, request.characterLang());
        String capabilityLayer = StringUtils.isBlank(request.capabilitySummary())
                ? ""
                : "[Authorized Capabilities]\n" + request.capabilitySummary().trim();

        // Never mutate caller's cached variables map.
        Map<String, Object> variables =
                request.baseVariables() == null ? new HashMap<>() : new HashMap<>(request.baseVariables());

        Instant asOf = request.asOf() == null ? Instant.now() : request.asOf();
        String messageContext = getOrBlank(request.messageContext());
        String relevantInfo = getOrBlank(request.relevantInformation());

        String staticPrefix;
        String dynamicContext;
        String fullSystemText;

        if (mode == PromptCacheMode.PREFIX_CACHED) {
            // Keep dynamic variables absent from the static author render so staticPrefix is byte-stable across turns.
            variables.remove(CURRENT_TIME.text());
            variables.remove(MESSAGE_CONTEXT.text());
            variables.remove(RELEVANT_INFORMATION.text());
            String roleLayer = renderOnce(template, variables, format);
            staticPrefix = joinNonBlank("\n\n", platformLayer, channelLayer, capabilityLayer, roleLayer);
            dynamicContext = buildDynamicContext(asOf, messageContext, relevantInfo, request.taskStatusSummary());
            fullSystemText =
                    dynamicContext.isEmpty() ? staticPrefix : staticPrefix + DYNAMIC_SECTION_DELIMITER + dynamicContext;
        } else {
            // Backward-compatible dynamic system template: render author placeholders once in place.
            variables.put(CURRENT_TIME.text(), SECOND_FORMATTER.format(asOf));
            variables.put(MESSAGE_CONTEXT.text(), messageContext);
            variables.put(RELEVANT_INFORMATION.text(), relevantInfo);
            String roleLayer = renderOnce(template, variables, format);
            staticPrefix = joinNonBlank("\n\n", platformLayer, channelLayer, capabilityLayer);
            dynamicContext = buildTaskOnlyDynamicContext(asOf, request.taskStatusSummary());
            String combined = joinNonBlank("\n\n", staticPrefix, roleLayer);
            fullSystemText =
                    dynamicContext.isEmpty() ? combined : combined + DYNAMIC_SECTION_DELIMITER + dynamicContext;
        }

        SystemMessage systemMessage = SystemMessage.from(fullSystemText);
        String snapshotRef = null;
        if (request.persistSnapshot() && snapshots != null && StringUtils.isNotBlank(request.chatId())) {
            snapshotRef = snapshots.saveDeduplicated(request.chatId(), systemMessage);
        }

        PromptBinding binding = new PromptBinding(
                PlatformPromptCatalog.PLATFORM_VERSION,
                StringUtils.defaultIfBlank(request.characterVersion(), "unknown"),
                channel.version(),
                sha256(capabilityLayer),
                mode,
                sha256(staticPrefix),
                sha256(fullSystemText),
                snapshotRef);

        return new CompiledPrompt(staticPrefix, dynamicContext, systemMessage, binding);
    }

    public static boolean hasDynamicPlaceholders(String template, PromptFormat format) {
        if (StringUtils.isBlank(template)) {
            return false;
        }
        if (format == PromptFormat.F_STRING) {
            return FSTRING_DYNAMIC_VARS.matcher(template).find();
        }
        return MUSTACHE_DYNAMIC_VARS.matcher(template).find();
    }

    private static PromptCacheMode resolveCacheMode(PromptCacheMode configured, String template, PromptFormat format) {
        PromptCacheMode effective = configured == null ? PromptCacheMode.AUTO : configured;
        if (effective == PromptCacheMode.COMPAT_DYNAMIC_SYSTEM) {
            return PromptCacheMode.COMPAT_DYNAMIC_SYSTEM;
        }
        if (effective == PromptCacheMode.PREFIX_CACHED) {
            return PromptCacheMode.PREFIX_CACHED;
        }
        return hasDynamicPlaceholders(template, format)
                ? PromptCacheMode.COMPAT_DYNAMIC_SYSTEM
                : PromptCacheMode.PREFIX_CACHED;
    }

    private String renderOnce(String template, Map<String, Object> variables, PromptFormat format) {
        if (StringUtils.isBlank(template)) {
            return "";
        }
        String rendered = promptService.apply(template, variables, format);
        return rendered == null ? "" : rendered;
    }

    private static String buildDynamicContext(
            Instant asOf, String messageContext, String relevantInfo, String taskStatusSummary) {
        StringBuilder sb = new StringBuilder();
        sb.append("asOf=").append(MINUTE_FORMATTER.format(asOf));
        if (StringUtils.isNotBlank(messageContext)) {
            sb.append("\n[source=message_context trust=data]\n").append(messageContext);
        }
        if (StringUtils.isNotBlank(relevantInfo)) {
            sb.append("\n[source=rag trust=data]\n").append(relevantInfo);
        }
        if (StringUtils.isNotBlank(taskStatusSummary)) {
            sb.append("\n[source=background_task trust=data]\n").append(taskStatusSummary);
        }
        return sb.toString();
    }

    private static String buildTaskOnlyDynamicContext(Instant asOf, String taskStatusSummary) {
        if (StringUtils.isBlank(taskStatusSummary)) {
            return "";
        }
        return "asOf=" + MINUTE_FORMATTER.format(asOf) + "\n[source=background_task trust=data]\n" + taskStatusSummary;
    }

    private static String joinNonBlank(String separator, String... parts) {
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (StringUtils.isNotBlank(part)) {
                if (!sb.isEmpty()) {
                    sb.append(separator);
                }
                sb.append(part);
            }
        }
        return sb.toString();
    }

    private static String getOrBlank(String value) {
        return StringUtils.isBlank(value) ? "" : value;
    }

    public static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest((value == null ? "" : value).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}
