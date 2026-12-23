package fun.freechat.service.chat.harness;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.model.output.TokenUsage;
import fun.freechat.langchain4j.memory.chat.SystemAlwaysOnTopMessageWindowChatMemory;
import fun.freechat.mapper.ChatHistoryMapper;
import fun.freechat.model.ChatHistory;
import fun.freechat.service.chat.SystemPromptSnapshotStore;
import fun.freechat.service.util.InfoUtils;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Legacy non-LTM MySQL adapter (T04 / R10): binds durable {@code chat_history.run_id} writes and
 * {@link RunCommitBinding} hooks into single short {@code REQUIRES_NEW} SQL transactions without
 * relying on AI-text reverse lookup or double-counting token usage.
 */
public class RunBoundChatMemory implements ChatMemory {
    private final String chatId;
    private final String runId;
    private final ChatMemory delegateWindow;
    private final ChatHistoryMapper histories;
    private final SystemPromptSnapshotStore snapshots;
    private final TransactionTemplate transactions;
    private SystemMessage currentSystem;
    private volatile Long committedResultMessageId;

    public RunBoundChatMemory(
            String chatId,
            String runId,
            ChatMemory delegateWindow,
            ChatHistoryMapper histories,
            SystemPromptSnapshotStore snapshots,
            PlatformTransactionManager transactionManager) {
        this.chatId = Objects.requireNonNull(chatId, "chatId is required");
        this.runId = Objects.requireNonNull(runId, "runId is required");
        this.delegateWindow = Objects.requireNonNull(delegateWindow, "delegateWindow is required");
        this.histories = Objects.requireNonNull(histories, "histories is required");
        this.snapshots = snapshots;
        this.transactions = new TransactionTemplate(Objects.requireNonNull(transactionManager));
        this.transactions.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.transactions.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    }

    @Override
    public Object id() {
        return chatId;
    }

    /**
     * Fuses TX2 for non-LTM MySQL chats: runs {@code binding.beforeMemoryLock} (O(1) quota reserve),
     * inserts the user input row with {@code run_id = runId}, and executes {@code binding.afterMessageInserted}
     * (claim + attempt + {@code run.started}) in one short transaction.
     */
    public long commitInput(UserMessage message, SystemMessage systemSnapshot, RunCommitBinding binding) {
        Objects.requireNonNull(message, "message is required");
        this.currentSystem = systemSnapshot;
        String snapshotRef = saveSnapshot(systemSnapshot);
        Long id = transactions.execute(status -> {
            if (binding != null) {
                binding.runBeforeMemoryLock();
            }
            long rowId = insertHistoryRow(message, "user-input", snapshotRef, null);
            if (binding != null) {
                binding.runAfterMessageInserted(rowId);
            }
            return rowId;
        });
        if (systemSnapshot != null) {
            delegateWindow.add(systemSnapshot);
        }
        delegateWindow.add(message);
        return Objects.requireNonNull(id);
    }

    /**
     * Fuses TX3 for non-LTM MySQL chats: runs {@code binding.beforeMemoryLock}, inserts the final AI
     * message with {@code run_id = runId} and exact {@code TokenUsage} (no text-equality reverse lookup),
     * and executes {@code binding.afterMessageInserted} (settle attempt + O(1) quota + complete run +
     * {@code run.terminal}) in one short transaction.
     */
    public long commitFinalAiMessage(AiMessage aiMessage, TokenUsage usage, RunCommitBinding binding) {
        Objects.requireNonNull(aiMessage, "aiMessage is required");
        if (aiMessage.hasToolExecutionRequests()) {
            throw new IllegalArgumentException("Final AI message cannot have pending tool requests");
        }
        String snapshotRef = saveSnapshot(currentSystem);
        Long id = transactions.execute(status -> {
            if (binding != null) {
                binding.runBeforeMemoryLock();
            }
            long rowId = insertHistoryRow(aiMessage, "assistant-output", snapshotRef, usage);
            if (binding != null) {
                binding.runAfterMessageInserted(rowId);
            }
            return rowId;
        });
        this.committedResultMessageId = Objects.requireNonNull(id);
        if (delegateWindow instanceof SystemAlwaysOnTopMessageWindowChatMemory window) {
            window.addAiMessage(aiMessage, usage);
        } else {
            delegateWindow.add(aiMessage);
        }
        return committedResultMessageId;
    }

    public Long committedResultMessageId() {
        return committedResultMessageId;
    }

    @Override
    public void add(ChatMessage message) {
        if (message instanceof SystemMessage system) {
            this.currentSystem = system;
            delegateWindow.add(system);
            return;
        }
        if (message instanceof UserMessage) {
            delegateWindow.add(message);
            return;
        }
        if (message instanceof AiMessage ai && !ai.hasToolExecutionRequests()) {
            commitFinalAiMessage(ai, null, null);
            return;
        }
        // Tool call / tool result intermediate messages get persisted with run_id.
        String snapshotRef = saveSnapshot(currentSystem);
        transactions.executeWithoutResult(status -> insertHistoryRow(message, "tool", snapshotRef, null));
        delegateWindow.add(message);
    }

    @Override
    public List<ChatMessage> messages() {
        return new ArrayList<>(delegateWindow.messages());
    }

    @Override
    public void clear() {
        delegateWindow.clear();
    }

    private String saveSnapshot(SystemMessage system) {
        if (system == null || snapshots == null) {
            return null;
        }
        return snapshots.saveDeduplicated(chatId, system);
    }

    private long insertHistoryRow(ChatMessage message, String origin, String snapshotRef, TokenUsage usage) {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        ChatHistory row = new ChatHistory()
                .withMemoryId(chatId)
                .withRunId(runId)
                .withRecordKind("message")
                .withMessageOrigin(origin)
                .withSystemMessageRef(snapshotRef)
                .withMessage(dev.langchain4j.data.message.ChatMessageSerializer.messageToJson(message))
                .withExt(usage == null ? null : InfoUtils.serialize(usage))
                .withEnabled((byte) 1)
                .withGmtCreate(now)
                .withGmtModified(now);
        if (histories.insertSelective(row) != 1 || row.getId() == null) {
            throw new IllegalStateException("Failed to insert chat_history row for run " + runId);
        }
        return row.getId();
    }
}
