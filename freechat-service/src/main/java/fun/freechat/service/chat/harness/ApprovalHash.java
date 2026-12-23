package fun.freechat.service.chat.harness;

import fun.freechat.service.chat.prompt.PromptCompiler;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Deterministic approval hash (§10 / T03 / T04):
 * {@code SHA-256(canonical toolName + argumentsHash + toolIdentity + capabilityHash + targetVersion + generation + expiresAt)}.
 * Any mutation to parameters, version, character/capability catalog, generation, or expiry invalidates the approval.
 */
public final class ApprovalHash {
    private static final DateTimeFormatter ISO_UTC = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private ApprovalHash() {}

    public static String compute(
            String toolName,
            String argumentsHash,
            ToolIdentity identity,
            String capabilityHash,
            long targetVersion,
            long generation,
            LocalDateTime expiresAt) {
        Objects.requireNonNull(toolName, "toolName is required");
        Objects.requireNonNull(argumentsHash, "argumentsHash is required");
        Objects.requireNonNull(identity, "identity is required");
        Objects.requireNonNull(capabilityHash, "capabilityHash is required");
        String exp = expiresAt == null ? "" : ISO_UTC.format(expiresAt);
        String canonical = toolName
                + "\n"
                + argumentsHash
                + "\n"
                + identity.stableKey()
                + "\n"
                + capabilityHash
                + "\n"
                + targetVersion
                + "\n"
                + generation
                + "\n"
                + exp;
        return PromptCompiler.sha256(canonical);
    }
}
