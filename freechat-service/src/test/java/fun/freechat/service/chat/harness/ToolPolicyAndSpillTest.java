package fun.freechat.service.chat.harness;

import static org.junit.jupiter.api.Assertions.*;

import fun.freechat.service.common.FileStore;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

@Timeout(10)
class ToolPolicyAndSpillTest {

    private static FileStore inMemoryStore() {
        Map<String, byte[]> backing = new ConcurrentHashMap<>();
        return (FileStore) Proxy.newProxyInstance(
                FileStore.class.getClassLoader(),
                new Class<?>[] {FileStore.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "createDirectories" -> null;
                    case "write" -> {
                        byte[] data = (byte[]) args[1];
                        backing.put((String) args[0], data.clone());
                        yield (long) data.length;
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
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    @Test
    void t05ReceiptRecoveryMatrixNeverBlindlyReplaysNonIdempotentWrites() {
        assertEquals(
                ToolReceiptRecovery.Action.RETRY_READ_ONLY,
                ToolReceiptRecovery.decide(ToolExecutionPolicy.readOnly(), null));
        assertEquals(
                ToolReceiptRecovery.Action.RETRY_WITH_SAME_IDEMPOTENCY_KEY,
                ToolReceiptRecovery.decide(ToolExecutionPolicy.externalWrite(true, false), "idem-key-1"));
        assertEquals(
                ToolReceiptRecovery.Action.QUERY_RECEIPT_READ_ONLY,
                ToolReceiptRecovery.decide(ToolExecutionPolicy.externalWrite(false, true), "idem-key-1"));
        assertEquals(
                ToolReceiptRecovery.Action.MARK_UNKNOWN,
                ToolReceiptRecovery.decide(ToolExecutionPolicy.externalWrite(false, false), "idem-key-1"));
        assertEquals(
                ToolReceiptRecovery.Action.MARK_UNKNOWN,
                ToolReceiptRecovery.decide(ToolExecutionPolicy.unknownDefault(), "idem-key-1"));
    }

    @Test
    void t07SpillerHandlesOversizedCjkAndLatinUtf8WithoutHostPathLeakage() {
        RunArtifactStore artifacts = new RunArtifactStore(inMemoryStore());
        ToolResultSpiller spiller = new ToolResultSpiller(artifacts, 512, 128);
        String chatId = "chat-t07";
        String runId = UUID.randomUUID().toString();

        // Small result stays inline.
        var small = spiller.boundForTask(chatId, runId, "search", "short result");
        assertFalse(small.spilled());
        assertEquals("short result", small.inlinePayload());
        assertNull(small.artifactRef());

        // Oversized bilingual CJK + emoji UTF-8 payload spills to RunArtifactStore.
        String huge = "中文测试内容🚀".repeat(120);
        var spilled = spiller.boundForTask(chatId, runId, "mcp_fetch", huge);
        assertTrue(spilled.spilled());
        assertNotNull(spilled.artifactRef());
        assertTrue(spilled.inlinePayload().contains("\"untrusted\":true"));
        assertTrue(spilled.inlinePayload().contains("\"truncated\":true"));
        assertTrue(spilled.inlinePayload().contains(spilled.sha256()));
        assertFalse(spilled.inlinePayload().contains("/Users/"));
        assertFalse(spilled.inlinePayload().contains("/tmp/"));

        // Bounded code-point read slices accurately across multi-byte CJK/emoji characters.
        String slice = spiller.readSpilled(chatId, runId, spilled.artifactRef(), 0, 7);
        assertEquals("中文测试内容🚀", slice);
        assertThrows(
                IllegalArgumentException.class,
                () -> spiller.readSpilled(chatId, runId, spilled.artifactRef(), -1, 10));
        assertThrows(
                IllegalArgumentException.class,
                () -> spiller.readSpilled(
                        chatId, runId, spilled.artifactRef(), 0, ToolResultSpiller.MAX_READ_LIMIT + 1));
    }

    @Test
    void t04ApprovalHashChangesOnAnyBoundAttributeMutation() {
        String runId = UUID.randomUUID().toString();
        LocalDateTime exp = LocalDateTime.of(2026, 12, 24, 12, 0, 0);
        ToolIdentity id = new ToolIdentity(runId, 1L, 1, 0);

        String base = ApprovalHash.compute("send_mail", "argHash1", id, "capHash1", 1L, 1L, exp);
        assertEquals(base, ApprovalHash.compute("send_mail", "argHash1", id, "capHash1", 1L, 1L, exp));
        assertNotEquals(base, ApprovalHash.compute("send_mail", "argHash2", id, "capHash1", 1L, 1L, exp));
        assertNotEquals(base, ApprovalHash.compute("send_mail", "argHash1", id, "capHash2", 1L, 1L, exp));
        assertNotEquals(base, ApprovalHash.compute("send_mail", "argHash1", id, "capHash1", 2L, 1L, exp));
        assertNotEquals(base, ApprovalHash.compute("send_mail", "argHash1", id, "capHash1", 1L, 2L, exp));
        assertNotEquals(
                base, ApprovalHash.compute("send_mail", "argHash1", id, "capHash1", 1L, 1L, exp.plusMinutes(1)));
    }
}
