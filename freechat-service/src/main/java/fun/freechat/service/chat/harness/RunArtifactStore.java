package fun.freechat.service.chat.harness;

import fun.freechat.service.common.FileStore;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Content-addressed opaque artifact store for large task requests, checkpoints, tool-result spills,
 * and internal diagnostics, scoped by {@code private/runs/<sha256(chatId)>/<runId>/<sha256(bytes)>}.
 */
@Service
public class RunArtifactStore {
    public static final String HOME = "private/runs/";
    public static final int DEFAULT_MAX_BYTES = 4 * 1024 * 1024;
    private static final Pattern UUID_PATTERN =
            Pattern.compile("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$");
    private static final Pattern REF_PATTERN =
            Pattern.compile("^[0-9a-f]{64}/[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}/[0-9a-f]{64}$");

    private final FileStore files;
    private final int maxBytes;

    @Autowired
    public RunArtifactStore(FileStore files) {
        this(files, DEFAULT_MAX_BYTES);
    }

    public RunArtifactStore(FileStore files, int maxBytes) {
        this.files = Objects.requireNonNull(files);
        this.maxBytes = Math.max(1024, maxBytes);
    }

    public String writeUtf8(String chatId, String runId, String text) {
        Objects.requireNonNull(text, "Artifact text is required");
        return writeBytes(chatId, runId, text.getBytes(StandardCharsets.UTF_8));
    }

    public String writeBytes(String chatId, String runId, byte[] body) {
        Objects.requireNonNull(body, "Artifact bytes are required");
        if (body.length > maxBytes) {
            throw new IllegalArgumentException("Run artifact exceeds max size of " + maxBytes + " bytes");
        }
        String scopeDir = scopePrefix(chatId, runId);
        String contentHash = sha256Hex(body);
        String reference = scopeDir + "/" + contentHash;
        String path = HOME + reference;
        try {
            files.createDirectories(HOME + scopeDir);
            if (files.write(path, body) != body.length) {
                throw new IOException("Short write for run artifact");
            }
            byte[] verified = readBytesRaw(path);
            if (!MessageDigest.isEqual(body, verified)) {
                throw new IOException("Run artifact readback mismatch");
            }
            return reference;
        } catch (Exception ex) {
            throw new IllegalStateException("Run artifact persistence failed", ex);
        }
    }

    public String readUtf8(String chatId, String runId, String reference) {
        return new String(readBytes(chatId, runId, reference), StandardCharsets.UTF_8);
    }

    public byte[] readBytes(String chatId, String runId, String reference) {
        String expectedPrefix = scopePrefix(chatId, runId) + "/";
        if (reference == null || !REF_PATTERN.matcher(reference).matches() || !reference.startsWith(expectedPrefix)) {
            throw new IllegalArgumentException("Invalid or out-of-scope run artifact reference");
        }
        String expectedHash = reference.substring(reference.lastIndexOf('/') + 1);
        try {
            byte[] body = readBytesRaw(HOME + reference);
            if (!expectedHash.equals(sha256Hex(body))) {
                throw new IOException("Run artifact integrity check failed");
            }
            return body;
        } catch (Exception ex) {
            throw new IllegalStateException("Run artifact unavailable", ex);
        }
    }

    private byte[] readBytesRaw(String path) throws IOException {
        if (files.size(path) > maxBytes) {
            throw new IOException("Run artifact exceeds max size");
        }
        try (InputStream input = files.newInputStream(path)) {
            byte[] body = input.readNBytes(maxBytes + 1);
            if (body.length > maxBytes) {
                throw new IOException("Run artifact exceeds max size");
            }
            return body;
        }
    }

    private static String scopePrefix(String chatId, String runId) {
        if (chatId == null || chatId.isBlank() || chatId.length() > 64) {
            throw new IllegalArgumentException("Invalid chatId");
        }
        if (runId == null || !UUID_PATTERN.matcher(runId).matches()) {
            throw new IllegalArgumentException("Invalid runId");
        }
        return sha256Hex(chatId.getBytes(StandardCharsets.UTF_8)) + "/" + runId;
    }

    private static String sha256Hex(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}
