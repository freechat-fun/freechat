package fun.freechat.service.chat.harness;

import fun.freechat.mapper.ChatRunCoordinationMapper;
import fun.freechat.mapper.ChatTaskCoordinationMapper;
import fun.freechat.model.ChatRunDelivery;
import fun.freechat.model.ChatRunRecord;
import fun.freechat.model.ChatRunScope;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Durable task result delivery outbox service (§7 T06 / §12 / D01 / D02).
 *
 * <p>Deliveries are inserted atomically in the SAME SQL transaction as the producing task's terminal
 * commit, claimed via {@code FOR UPDATE SKIP LOCKED}, and gated by both {@code chat_run_scope.generation}
 * and {@code chat_run.target_version} before creating a unique {@code TASK_RESULT} foreground run
 * ({@code clientRequestId = deliveryId}).
 */
@Service
public class RunDeliveryService {
    public static final String DEST_TEXT = "TEXT";
    public static final String DEST_LIVE = "LIVE";

    public record DeliveryOutcome(String deliveryId, String finalState, String destinationRunId) {}

    private final ChatRunCoordinationMapper runMapper;
    private final ChatTaskCoordinationMapper taskMapper;
    private final RunRepository runs;
    private final TaskWakeupBus wakeupBus;
    private final HarnessProperties properties;
    private final TransactionTemplate transactions;

    @Autowired
    public RunDeliveryService(
            ChatRunCoordinationMapper runMapper,
            ChatTaskCoordinationMapper taskMapper,
            RunRepository runs,
            TaskWakeupBus wakeupBus,
            @Autowired(required = false) HarnessProperties properties,
            PlatformTransactionManager transactionManager) {
        this.runMapper = Objects.requireNonNull(runMapper);
        this.taskMapper = Objects.requireNonNull(taskMapper);
        this.runs = Objects.requireNonNull(runs);
        this.wakeupBus = Objects.requireNonNull(wakeupBus);
        this.properties = properties == null ? new HarnessProperties() : properties;
        this.transactions = new TransactionTemplate(Objects.requireNonNull(transactionManager));
        this.transactions.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.transactions.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    }

    /**
     * Inserts a delivery outbox row INSIDE the caller's existing SQL transaction (T06: atomic with task terminal).
     * Idempotent on {@code UNIQUE(source_run_id, target_version, destination)}.
     */
    public ChatRunDelivery offerInsideTransaction(
            ChatRunRecord sourceRun,
            String destination,
            String liveIdOrNull,
            Long connectionGenerationOrNull,
            String resultHash,
            String payloadRef) {
        Objects.requireNonNull(sourceRun, "sourceRun is required");
        Objects.requireNonNull(destination, "destination is required");
        Objects.requireNonNull(resultHash, "resultHash is required");
        Objects.requireNonNull(payloadRef, "payloadRef is required");

        LocalDateTime now = runMapper.databaseNow();
        String deliveryId = UUID.randomUUID().toString();
        ChatRunDelivery delivery = new ChatRunDelivery()
                .withDeliveryId(deliveryId)
                .withSourceRunId(sourceRun.getRunId())
                .withTargetVersion(sourceRun.getTargetVersion())
                .withChatId(sourceRun.getChatId())
                .withGeneration(sourceRun.getGeneration())
                .withDestination(destination)
                .withLiveId(liveIdOrNull)
                .withConnectionGeneration(connectionGenerationOrNull)
                .withResultHash(resultHash)
                .withPayloadRef(payloadRef)
                .withState("PENDING")
                .withDueAt(now)
                .withGmtCreate(now)
                .withGmtModified(now);
        taskMapper.insertDeliveryIgnore(delivery);
        return delivery;
    }

    public void notifyAfterCommit() {
        wakeupBus.signal("delivery.offered");
    }

    public List<String> selectDueDeliveryIds(int batchSize) {
        int bounded = Math.max(1, Math.min(batchSize, 100));
        return transactions.execute(status -> taskMapper.selectDueDeliveryIds(bounded));
    }

    /**
     * Claims and processes one due text delivery (D01/D02):
     * <ul>
     *   <li>If {@code chat_run_scope.generation} changed or scope is deleted -> marks {@code DROPPED}.</li>
     *   <li>If source task {@code target_version} moved ahead -> marks {@code SUPERSEDED}.</li>
     *   <li>Otherwise creates a unique {@code TASK_RESULT} foreground run with {@code clientRequestId = deliveryId}
     *       and marks delivery {@code DELIVERED}.</li>
     * </ul>
     */
    public Optional<DeliveryOutcome> processTextDelivery(String deliveryId) {
        Objects.requireNonNull(deliveryId, "deliveryId is required");
        return transactions.execute(status -> {
            Optional<ChatRunDelivery> locked = taskMapper.lockDelivery(deliveryId);
            if (locked.isEmpty()) {
                return Optional.empty();
            }
            ChatRunDelivery delivery = locked.get();
            if (!"PENDING".equals(delivery.getState()) && !"CLAIMED".equals(delivery.getState())) {
                return Optional.empty();
            }

            LocalDateTime now = runMapper.databaseNow();
            if ("CLAIMED".equals(delivery.getState())
                    && delivery.getLeaseUntil() != null
                    && delivery.getLeaseUntil().isAfter(now)) {
                return Optional.empty();
            }

            String claimToken = UUID.randomUUID().toString();
            if (taskMapper.claimDelivery(deliveryId, claimToken, now.plusSeconds(30)) != 1) {
                return Optional.empty();
            }

            Duration gcRetention = properties.getEvents().getRetention();
            LocalDateTime gcAfter = now.plus(gcRetention);

            // Generation barrier check (D02): cleared/rolled-back/deleted chat drops stale delivery.
            Optional<ChatRunScope> scopeOpt = runMapper.findScope(delivery.getChatId());
            if (scopeOpt.isEmpty()
                    || !RunScopeRepository.STATUS_ACTIVE.equals(scopeOpt.get().getStatus())
                    || !Objects.equals(scopeOpt.get().getGeneration(), delivery.getGeneration())) {
                taskMapper.completeDelivery(
                        deliveryId, claimToken, "DROPPED", null, null, null, "RUN_SCOPE_STALE", gcAfter);
                return Optional.of(new DeliveryOutcome(deliveryId, "DROPPED", null));
            }

            // Target-version barrier check (T06): superseded task version must not deliver stale result.
            Optional<ChatRunRecord> sourceOpt = runMapper.findRun(delivery.getSourceRunId());
            if (sourceOpt.isEmpty()
                    || !Objects.equals(sourceOpt.get().getTargetVersion(), delivery.getTargetVersion())) {
                taskMapper.completeDelivery(
                        deliveryId, claimToken, "SUPERSEDED", null, null, null, "RUN_TARGET_SUPERSEDED", gcAfter);
                return Optional.of(new DeliveryOutcome(deliveryId, "SUPERSEDED", null));
            }

            ChatRunRecord source = sourceOpt.get();
            // Admit unique TASK_RESULT foreground run keyed by clientRequestId = deliveryId (D01 dedup).
            var admitted = runs.admitInsideTransaction(new RunRepository.AdmitRequest(
                    source.getChatId(),
                    source.getUserId(),
                    source.getCharacterUid(),
                    source.getBackendId(),
                    DriverKind.TASK_RESULT,
                    source.getRunId(),
                    deliveryId,
                    delivery.getResultHash(),
                    delivery.getPayloadRef(),
                    null,
                    null,
                    null,
                    properties.getForeground().getDeadline(),
                    source.getPromptBinding(),
                    "{}"));

            String destRunId = admitted.run().getRunId();
            taskMapper.completeDelivery(deliveryId, claimToken, "DELIVERED", destRunId, null, null, null, gcAfter);
            return Optional.of(new DeliveryOutcome(deliveryId, "DELIVERED", destRunId));
        });
    }
}
