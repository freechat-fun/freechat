package fun.freechat.service.chat;

import dev.langchain4j.data.message.ChatMessageSerializer;
import dev.langchain4j.data.message.SystemMessage;
import fun.freechat.service.common.FileStore;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.Collections;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class SystemPromptSnapshotStore {
    private static final String HOME = "private/messages/snapshots/";
    private static final int MAX_BYTES = 1024 * 1024;
    private static final int DEFAULT_DEDUP_CACHE_CAPACITY = 4096;
    private final FileStore files;
    private final Map<String, String> dedupCache;

    @Autowired
    public SystemPromptSnapshotStore(FileStore files) {
        this(files, DEFAULT_DEDUP_CACHE_CAPACITY);
    }

    public SystemPromptSnapshotStore(FileStore files, int dedupCacheCapacity) {
        this.files = Objects.requireNonNull(files);
        int capacity = Math.max(1, dedupCacheCapacity);
        this.dedupCache = Collections.synchronizedMap(new LinkedHashMap<>(Math.min(capacity, 256), 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
                return size() > capacity;
            }
        });
    }

    /**
     * Persists the snapshot if no verified reference for the same (chatId, SHA-256 content) is cached in-process,
     * avoiding redundant FileStore writes when static system prompts repeat across turns.
     */
    public String saveDeduplicated(String chatId, SystemMessage snapshot) {
        if (snapshot == null) {
            return null;
        }
        String cacheKey;
        try {
            byte[] body = ChatMessageSerializer.messageToJson(snapshot).getBytes(StandardCharsets.UTF_8);
            if (body.length > MAX_BYTES) {
                throw new IOException();
            }
            cacheKey = scope(chatId) + "/" + contentHash(body);
        } catch (Exception ignored) {
            throw new IllegalStateException("System prompt snapshot persistence failed");
        }
        String cached = dedupCache.get(cacheKey);
        if (cached != null) {
            return cached;
        }
        String reference = save(chatId, snapshot);
        dedupCache.put(cacheKey, reference);
        return reference;
    }

    public void evictChat(String chatId) {
        if (chatId == null || chatId.isBlank() || chatId.length() > 64) {
            return;
        }
        String prefix = scope(chatId) + "/";
        synchronized (dedupCache) {
            dedupCache.keySet().removeIf(key -> key.startsWith(prefix));
        }
    }

    public String save(String chatId, SystemMessage snapshot) {
        if (snapshot == null) {
            return null;
        }
        try {
            String directory = scope(chatId);
            byte[] body = ChatMessageSerializer.messageToJson(snapshot).getBytes(StandardCharsets.UTF_8);
            if (body.length > MAX_BYTES) {
                throw new IOException();
            }
            // Unique names keep generic, overwrite-capable stores from modifying a referenced snapshot.
            String reference = directory + "/" + contentHash(body) + "-"
                    + UUID.randomUUID().toString().replace("-", "");
            files.createDirectories(HOME + directory);
            if (files.write(path(reference), body) != body.length
                    || !MessageDigest.isEqual(body, readBytes(reference))) {
                throw new IOException();
            }
            return reference;
        } catch (Exception ignored) {
            throw new IllegalStateException("System prompt snapshot persistence failed");
        }
    }

    public String read(String chatId, String reference) {
        try {
            if (reference == null
                    || !reference.matches("[0-9a-f]{64}/[A-Za-z0-9_-]{43}-[0-9a-f]{32}")
                    || !reference.startsWith(scope(chatId) + "/")) {
                throw new IOException();
            }
            byte[] body = readBytes(reference);
            String expected = reference.substring(reference.indexOf('/') + 1, reference.lastIndexOf('-'));
            if (!expected.equals(contentHash(body))) {
                throw new IOException();
            }
            return new String(body, StandardCharsets.UTF_8);
        } catch (Exception ignored) {
            throw new IllegalStateException("System prompt snapshot unavailable");
        }
    }

    private static String path(String reference) {
        return HOME + reference + ".json";
    }

    private byte[] readBytes(String reference) throws IOException {
        String path = path(reference);
        if (files.size(path) > MAX_BYTES) {
            throw new IOException();
        }
        try (InputStream input = files.newInputStream(path)) {
            byte[] body = input.readNBytes(MAX_BYTES + 1);
            if (body.length > MAX_BYTES) {
                throw new IOException();
            }
            return body;
        }
    }

    private static String scope(String chatId) {
        if (chatId == null || chatId.isBlank() || chatId.length() > 64) {
            throw new IllegalArgumentException();
        }
        return HexFormat.of().formatHex(digest(chatId.getBytes(StandardCharsets.UTF_8)));
    }

    private static String contentHash(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(digest(bytes));
    }

    private static byte[] digest(byte[] bytes) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(bytes);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException();
        }
    }
}
