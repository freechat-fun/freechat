package fun.freechat.service.chat.harness;

import static org.junit.jupiter.api.Assertions.*;

import fun.freechat.service.common.FileStore;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

@Timeout(10)
class RunArtifactStoreTest {

    private static FileStore inMemoryStore(Map<String, byte[]> backing) {
        return (FileStore) Proxy.newProxyInstance(
                FileStore.class.getClassLoader(),
                new Class<?>[] {FileStore.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "createDirectories" -> null;
                    case "write" -> {
                        String path = (String) args[0];
                        byte[] content = (byte[]) args[1];
                        backing.put(path, content.clone());
                        yield (long) content.length;
                    }
                    case "size" -> {
                        byte[] data = backing.get((String) args[0]);
                        if (data == null) {
                            throw new IOException("missing");
                        }
                        yield (long) data.length;
                    }
                    case "newInputStream" -> {
                        byte[] data = backing.get((String) args[0]);
                        if (data == null) {
                            throw new IOException("missing");
                        }
                        yield new ByteArrayInputStream(data);
                    }
                    default -> throw new UnsupportedOperationException("Unexpected method: " + method.getName());
                });
    }

    @Test
    void writesContentAddressedScopedArtifactsAndEnforcesIsolationAndIntegrity() {
        Map<String, byte[]> backing = new ConcurrentHashMap<>();
        RunArtifactStore store = new RunArtifactStore(inMemoryStore(backing), 2048);

        String chatId = "chat-artifact-1";
        String runId = UUID.randomUUID().toString();
        String otherRunId = UUID.randomUUID().toString();

        String ref = store.writeUtf8(chatId, runId, "{\"result\":\"hello world\"}");
        assertTrue(ref.contains("/" + runId + "/"));
        assertTrue(backing.containsKey(RunArtifactStore.HOME + ref));
        assertEquals("{\"result\":\"hello world\"}", store.readUtf8(chatId, runId, ref));

        // Cross-chat and cross-run reads are rejected.
        assertThrows(IllegalArgumentException.class, () -> store.readUtf8("other-chat", runId, ref));
        assertThrows(IllegalArgumentException.class, () -> store.readUtf8(chatId, otherRunId, ref));
        assertThrows(IllegalArgumentException.class, () -> store.readUtf8(chatId, runId, "../escape"));

        // Oversized payloads are rejected.
        assertThrows(IllegalArgumentException.class, () -> store.writeBytes(chatId, runId, new byte[2049]));

        // Tampered backing bytes fail integrity verification.
        backing.put(RunArtifactStore.HOME + ref, "tampered".getBytes(StandardCharsets.UTF_8));
        assertThrows(IllegalStateException.class, () -> store.readUtf8(chatId, runId, ref));
    }
}
