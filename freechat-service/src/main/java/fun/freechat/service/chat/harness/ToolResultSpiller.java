package fun.freechat.service.chat.harness;

import com.fasterxml.jackson.databind.ObjectMapper;
import fun.freechat.service.chat.prompt.PromptCompiler;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Dual byte + estimated-token budget guard & {@link RunArtifactStore} spiller for oversized task tool
 * results (§10 / T07). Never leaks host filesystem paths in returned references.
 */
@Service
public class ToolResultSpiller {
    public static final int DEFAULT_MAX_INLINE_BYTES = 16 * 1024;
    public static final int DEFAULT_MAX_INLINE_ESTIMATED_TOKENS = 4096;
    public static final int PREVIEW_MAX_CHARS = 512;
    public static final int MAX_READ_LIMIT = 16 * 1024;

    private static final ObjectMapper MAPPER = new ObjectMapper();

    public record SpillOutcome(boolean spilled, String inlinePayload, String artifactRef, int bytes, String sha256) {}

    private final RunArtifactStore artifacts;
    private final int maxInlineBytes;
    private final int maxInlineTokens;

    @Autowired
    public ToolResultSpiller(RunArtifactStore artifacts) {
        this(artifacts, DEFAULT_MAX_INLINE_BYTES, DEFAULT_MAX_INLINE_ESTIMATED_TOKENS);
    }

    public ToolResultSpiller(RunArtifactStore artifacts, int maxInlineBytes, int maxInlineTokens) {
        this.artifacts = Objects.requireNonNull(artifacts);
        this.maxInlineBytes = Math.max(256, maxInlineBytes);
        this.maxInlineTokens = Math.max(64, maxInlineTokens);
    }

    public SpillOutcome boundForTask(String chatId, String runId, String sourceToolName, String rawResult) {
        String text = rawResult == null ? "" : rawResult;
        byte[] utf8 = text.getBytes(StandardCharsets.UTF_8);
        String hash = PromptCompiler.sha256(text);
        int estimatedTokens = estimateTokens(text);

        if (utf8.length <= maxInlineBytes && estimatedTokens <= maxInlineTokens) {
            return new SpillOutcome(false, text, null, utf8.length, hash);
        }

        String ref = artifacts.writeBytes(chatId, runId, utf8);
        String preview = truncateCodePoints(text, PREVIEW_MAX_CHARS);
        var envelope = MAPPER.createObjectNode();
        envelope.put("untrusted", true);
        envelope.put("source", sourceToolName == null ? "tool" : sourceToolName);
        envelope.put("preview", preview);
        envelope.put("resultRef", ref);
        envelope.put("bytes", utf8.length);
        envelope.put("sha256", hash);
        envelope.put("truncated", true);
        return new SpillOutcome(true, envelope.toString(), ref, utf8.length, hash);
    }

    /** Bounded authorized read of a spilled task artifact by UTF-8 code-point offset and limit. */
    public String readSpilled(
            String chatId, String runId, String resultRef, int offsetCodePoints, int limitCodePoints) {
        if (offsetCodePoints < 0 || limitCodePoints <= 0 || limitCodePoints > MAX_READ_LIMIT) {
            throw new IllegalArgumentException("Invalid spilled result read bounds");
        }
        String full = artifacts.readUtf8(chatId, runId, resultRef);
        int totalCp = full.codePointCount(0, full.length());
        if (offsetCodePoints >= totalCp) {
            return "";
        }
        int startIdx = full.offsetByCodePoints(0, offsetCodePoints);
        int endCp = Math.min(totalCp, offsetCodePoints + limitCodePoints);
        int endIdx = full.offsetByCodePoints(0, endCp);
        return full.substring(startIdx, endIdx);
    }

    /** Conservative bilingual (CJK + Latin) token estimator: ~1 token per CJK char or per 3.5 Latin bytes. */
    public static int estimateTokens(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        int cjk = 0;
        int other = 0;
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            i += Character.charCount(cp);
            if (Character.UnicodeScript.of(cp) == Character.UnicodeScript.HAN
                    || Character.UnicodeScript.of(cp) == Character.UnicodeScript.HIRAGANA
                    || Character.UnicodeScript.of(cp) == Character.UnicodeScript.KATAKANA
                    || Character.UnicodeScript.of(cp) == Character.UnicodeScript.HANGUL) {
                cjk++;
            } else {
                other++;
            }
        }
        return cjk + (other + 3) / 4;
    }

    private static String truncateCodePoints(String text, int maxCodePoints) {
        int total = text.codePointCount(0, text.length());
        if (total <= maxCodePoints) {
            return text;
        }
        return text.substring(0, text.offsetByCodePoints(0, maxCodePoints));
    }
}
