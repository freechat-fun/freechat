package fun.freechat.service.chat.harness;

import fun.freechat.mapper.ChatRunCoordinationMapper;
import fun.freechat.model.ChatRunScope;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/** Short-transaction repository for {@code chat_run_scope} ownership, generation fencing, and active foreground slot. */
@Repository
public class RunScopeRepository {
    public static final String STATUS_ACTIVE = "active";
    public static final String STATUS_DELETED = "deleted";

    private final ChatRunCoordinationMapper mapper;
    private final TransactionTemplate transactions;

    @Autowired
    public RunScopeRepository(ChatRunCoordinationMapper mapper, PlatformTransactionManager transactionManager) {
        this.mapper = Objects.requireNonNull(mapper);
        this.transactions = new TransactionTemplate(Objects.requireNonNull(transactionManager));
        this.transactions.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.transactions.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    }

    public Optional<ChatRunScope> find(String chatId) {
        return mapper.findScope(chatId);
    }

    public ChatRunScope ensureActive(String chatId, String userId, String characterUid) {
        return transactions.execute(status -> ensureActiveInsideTransaction(chatId, userId, characterUid));
    }

    /**
     * Initializes (if absent) and locks the scope row inside the caller's active SQL transaction,
     * validating active status and trusted owner bindings.
     */
    public ChatRunScope ensureActiveInsideTransaction(String chatId, String userId, String characterUid) {
        Objects.requireNonNull(chatId, "chatId is required");
        Objects.requireNonNull(userId, "userId is required");
        Objects.requireNonNull(characterUid, "characterUid is required");
        mapper.initializeScope(chatId, userId, characterUid);
        ChatRunScope scope = mapper.lockScope(chatId)
                .orElseThrow(() -> new IllegalStateException("Chat run scope missing after initialization"));
        if (!STATUS_ACTIVE.equals(scope.getStatus())) {
            throw new RunConflictException("SCOPE_NOT_ACTIVE", "Chat run scope is not active");
        }
        if (!Objects.equals(userId, scope.getUserId()) || !Objects.equals(characterUid, scope.getCharacterUid())) {
            throw new RunConflictException("SCOPE_OWNER_MISMATCH", "Chat run scope owner mismatch");
        }
        return scope;
    }

    public boolean setActiveRunInsideTransaction(
            String chatId, long expectedGeneration, String runId, LocalDateTime leaseUntil) {
        return mapper.setActiveRun(chatId, expectedGeneration, runId, leaseUntil) == 1;
    }

    public boolean releaseActiveRun(String chatId, String runId) {
        return Boolean.TRUE.equals(transactions.execute(status -> releaseActiveRunInsideTransaction(chatId, runId)));
    }

    public boolean releaseActiveRunInsideTransaction(String chatId, String runId) {
        return mapper.releaseActiveRun(chatId, runId) == 1;
    }

    public Optional<ChatRunScope> advanceGeneration(String chatId, String newStatus) {
        return transactions.execute(status -> advanceGenerationInsideTransaction(chatId, newStatus));
    }

    public Optional<ChatRunScope> advanceGenerationInsideTransaction(String chatId, String newStatus) {
        Optional<ChatRunScope> locked = mapper.lockScope(chatId);
        if (locked.isEmpty()) {
            return Optional.empty();
        }
        mapper.advanceScopeGeneration(chatId, newStatus);
        return mapper.findScope(chatId);
    }
}
