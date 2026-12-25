package fun.freechat.service.chat.live;

import static fun.freechat.service.enums.ChatVar.*;
import static fun.freechat.util.ByteUtils.isTrue;

import com.fasterxml.jackson.core.type.TypeReference;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import fun.freechat.mapper.ChatLiveCoordinationMapper;
import fun.freechat.mapper.ChatRunCoordinationMapper;
import fun.freechat.mapper.ChatTaskCoordinationMapper;
import fun.freechat.model.CharacterBackend;
import fun.freechat.model.CharacterInfo;
import fun.freechat.model.ChatContext;
import fun.freechat.model.ChatLiveSession;
import fun.freechat.model.ChatRunDelivery;
import fun.freechat.model.ChatRunQuota;
import fun.freechat.model.ChatRunRecord;
import fun.freechat.model.ChatRunScope;
import fun.freechat.model.PromptInfo;
import fun.freechat.model.PromptTask;
import fun.freechat.model.User;
import fun.freechat.service.account.SysUserService;
import fun.freechat.service.ai.AiModelInfo;
import fun.freechat.service.character.CharacterService;
import fun.freechat.service.chat.ChatContextService;
import fun.freechat.service.chat.ChatMemoryService;
import fun.freechat.service.chat.harness.DriverKind;
import fun.freechat.service.chat.harness.QuotaExhaustedException;
import fun.freechat.service.chat.harness.QuotaSubject;
import fun.freechat.service.chat.harness.RunConflictException;
import fun.freechat.service.chat.harness.RunEventBus;
import fun.freechat.service.chat.harness.RunEventEnvelope;
import fun.freechat.service.chat.harness.RunEventVisibility;
import fun.freechat.service.chat.harness.RunJournal;
import fun.freechat.service.chat.harness.RunQuotaRepository;
import fun.freechat.service.chat.harness.RunRepository;
import fun.freechat.service.chat.harness.RunScopeRepository;
import fun.freechat.service.chat.harness.RunState;
import fun.freechat.service.chat.harness.TaskWakeupBus;
import fun.freechat.service.chat.prompt.PlatformPromptCatalog;
import fun.freechat.service.chat.prompt.PromptChannel;
import fun.freechat.service.chat.prompt.PromptCompilationRequest;
import fun.freechat.service.chat.prompt.PromptCompiler;
import fun.freechat.service.enums.PromptFormat;
import fun.freechat.service.prompt.ChatPromptContent;
import fun.freechat.service.prompt.PromptService;
import fun.freechat.service.prompt.PromptTaskService;
import fun.freechat.service.util.InfoUtils;
import fun.freechat.service.util.PromptUtils;
import fun.freechat.util.LangUtils;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.Triple;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Coordinates realtime voice/video Live sessions, 4-tier credential resolution, O(1) creator trial quota &
 * concurrency enforcement, dual-clock server-side sideband cutoff, transcript assembly, client delegation,
 * and lease-expiry crash recovery (§11, §13, §14; L01–L13).
 */
@Service
public class LiveCoordinator {

    public enum ControlAction {
        STOP_PLAYBACK,
        CANCEL_TASK,
        MODIFY_TASK,
        MUTE,
        VIDEO,
        SCREEN,
        CLOSE
    }

    public enum BackgroundPolicy {
        CONTINUE,
        CANCEL
    }

    public record AdmitLiveRequest(
            String chatId,
            String userId,
            String clientRequestId,
            String consentVersion,
            String offerSdp,
            boolean audioInput,
            boolean videoInput,
            boolean screenInput) {
        public AdmitLiveRequest {
            Objects.requireNonNull(chatId, "chatId is required");
            Objects.requireNonNull(userId, "userId is required");
            Objects.requireNonNull(clientRequestId, "clientRequestId is required");
            Objects.requireNonNull(consentVersion, "consentVersion is required");
        }
    }

    public record LiveAdmissionResult(
            String liveId,
            String runId,
            String chatId,
            long generation,
            long connectionGeneration,
            String provider,
            String modelId,
            LiveSessionState state,
            LiveBillingMode billingMode,
            BigDecimal reservedSliceSeconds,
            Instant deadline,
            LiveProviderAdapter.ClientConnectionMaterial clientMaterial,
            boolean reused) {}

    public record ControlCommand(
            String commandId,
            long connectionGeneration,
            ControlAction action,
            Boolean enabled,
            String targetTaskRunId,
            Long expectedTargetVersion,
            String newGoal,
            BackgroundPolicy backgroundPolicy) {
        public ControlCommand {
            Objects.requireNonNull(action, "action is required");
        }
    }

    public record ControlResult(
            String liveId,
            long connectionGeneration,
            ControlAction action,
            boolean accepted,
            String state,
            String detail) {}

    public record LiveDeliveryOutcome(boolean delivered, String state, String providerEventId, String errorCode) {}

    public record DualClockDecision(boolean warningSent, boolean closeTriggered, String triggerReason) {}

    public record ActiveRuntime(
            String liveId,
            String runId,
            String chatId,
            String userId,
            long generation,
            long connectionGeneration,
            LiveBillingMode billingMode,
            BigDecimal reservedSliceSeconds,
            Instant startedAt,
            Instant deadline,
            LiveProviderAdapter.SidebandConnection connection,
            AtomicReference<BigDecimal> maxReportedUsage,
            AtomicBoolean warningEmitted,
            AtomicBoolean closeSent) {}

    private final ChatLiveCoordinationMapper liveMapper;
    private final ChatRunCoordinationMapper runMapper;
    private final ChatTaskCoordinationMapper taskMapper;
    private final RunScopeRepository scopes;
    private final RunQuotaRepository quotas;
    private final RunRepository runs;
    private final RunJournal journal;
    private final RunEventBus eventBus;
    private final TaskWakeupBus wakeupBus;
    private final ChatContextService chatContextService;
    private final CharacterService characterService;
    private final PromptTaskService promptTaskService;
    private final LiveCredentialResolver credentialResolver;
    private final LiveEndpointValidator endpointValidator;
    private final LiveCapabilityCatalog capabilityCatalog;
    private final TranscriptAssembler transcriptAssembler;
    private final LiveProviderAdapter providerAdapter;
    private final LiveProperties properties;
    private final TransactionTemplate transactions;
    private final Clock clock;

    @Autowired(required = false)
    private PromptService promptService;

    @Autowired(required = false)
    private PromptCompiler promptCompiler;

    @Autowired(required = false)
    private SysUserService sysUserService;

    @Autowired(required = false)
    private ChatMemoryService chatMemoryService;

    private final ConcurrentHashMap<String, ActiveRuntime> activeRuntimes = new ConcurrentHashMap<>();

    @Autowired
    public LiveCoordinator(
            ChatLiveCoordinationMapper liveMapper,
            ChatRunCoordinationMapper runMapper,
            ChatTaskCoordinationMapper taskMapper,
            RunScopeRepository scopes,
            RunQuotaRepository quotas,
            RunRepository runs,
            RunJournal journal,
            RunEventBus eventBus,
            TaskWakeupBus wakeupBus,
            ChatContextService chatContextService,
            CharacterService characterService,
            PromptTaskService promptTaskService,
            LiveCredentialResolver credentialResolver,
            LiveEndpointValidator endpointValidator,
            LiveCapabilityCatalog capabilityCatalog,
            TranscriptAssembler transcriptAssembler,
            LiveProviderAdapter providerAdapter,
            LiveProperties properties,
            PlatformTransactionManager transactionManager) {
        this(
                liveMapper,
                runMapper,
                taskMapper,
                scopes,
                quotas,
                runs,
                journal,
                eventBus,
                wakeupBus,
                chatContextService,
                characterService,
                promptTaskService,
                credentialResolver,
                endpointValidator,
                capabilityCatalog,
                transcriptAssembler,
                providerAdapter,
                properties,
                transactionManager,
                Clock.systemUTC());
    }

    public LiveCoordinator(
            ChatLiveCoordinationMapper liveMapper,
            ChatRunCoordinationMapper runMapper,
            ChatTaskCoordinationMapper taskMapper,
            RunScopeRepository scopes,
            RunQuotaRepository quotas,
            RunRepository runs,
            RunJournal journal,
            RunEventBus eventBus,
            TaskWakeupBus wakeupBus,
            ChatContextService chatContextService,
            CharacterService characterService,
            PromptTaskService promptTaskService,
            LiveCredentialResolver credentialResolver,
            LiveEndpointValidator endpointValidator,
            LiveCapabilityCatalog capabilityCatalog,
            TranscriptAssembler transcriptAssembler,
            LiveProviderAdapter providerAdapter,
            LiveProperties properties,
            PlatformTransactionManager transactionManager,
            Clock clock) {
        this.liveMapper = Objects.requireNonNull(liveMapper, "liveMapper is required");
        this.runMapper = Objects.requireNonNull(runMapper, "runMapper is required");
        this.taskMapper = taskMapper;
        this.scopes = Objects.requireNonNull(scopes, "scopes is required");
        this.quotas = Objects.requireNonNull(quotas, "quotas is required");
        this.runs = Objects.requireNonNull(runs, "runs is required");
        this.journal = Objects.requireNonNull(journal, "journal is required");
        this.eventBus = Objects.requireNonNull(eventBus, "eventBus is required");
        this.wakeupBus = wakeupBus;
        this.chatContextService = Objects.requireNonNull(chatContextService, "chatContextService is required");
        this.characterService = Objects.requireNonNull(characterService, "characterService is required");
        this.promptTaskService = promptTaskService;
        this.credentialResolver = Objects.requireNonNull(credentialResolver, "credentialResolver is required");
        this.endpointValidator = Objects.requireNonNull(endpointValidator, "endpointValidator is required");
        this.capabilityCatalog = Objects.requireNonNull(capabilityCatalog, "capabilityCatalog is required");
        this.transcriptAssembler = Objects.requireNonNull(transcriptAssembler, "transcriptAssembler is required");
        this.providerAdapter = Objects.requireNonNull(providerAdapter, "providerAdapter is required");
        this.properties = Objects.requireNonNull(properties, "properties is required");
        this.transactions = new TransactionTemplate(Objects.requireNonNull(transactionManager));
        this.transactions.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.transactions.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    /**
     * Admits a new Live session (or idempotently replays an existing one for the same {@code clientRequestId}),
     * enforces 4-tier credentials, video BYOK isolation, lazy legacy quota backfill, O(1) concurrency + creator
     * trial duration slice reservation, and establishes the provider session + server sideband (L01, L10–L13).
     */
    public LiveAdmissionResult admit(AdmitLiveRequest request) {
        Objects.requireNonNull(request, "request is required");
        if (StringUtils.isBlank(request.consentVersion())) {
            throw LiveException.badRequest("LIVE_CONSENT_REQUIRED", "Media consentVersion is required");
        }

        ChatContext chatContext = chatContextService.get(request.chatId());
        if (chatContext == null) {
            throw LiveException.badRequest("CHAT_NOT_FOUND", "Chat session not found: " + request.chatId());
        }
        if (!request.userId().equals(chatContext.getUserId())) {
            throw new LiveException(403, "LIVE_FORBIDDEN", "Chat does not belong to current user");
        }
        CharacterBackend backend = characterService.getBackend(chatContext.getBackendId());
        if (backend == null || backend.getEnableLive() == null || backend.getEnableLive() != (byte) 1) {
            throw LiveException.notConfigured("Realtime Live mode is not enabled for this character backend");
        }
        AiModelInfo liveModel = InfoUtils.toAiModelInfo(backend.getLiveModelId());
        if (liveModel == null
                || StringUtils.isBlank(liveModel.getProvider())
                || "unknown".equalsIgnoreCase(liveModel.getProvider())) {
            throw LiveException.notConfigured("Invalid liveModelId on character backend");
        }
        endpointValidator.validateProvider(liveModel.getProvider());

        LiveParams liveParams = LiveParams.parse(backend.getLiveParams());
        endpointValidator.validateBaseUrlOrNull(liveParams.baseUrl());

        PromptTask chatPromptTask = promptTaskService == null || StringUtils.isBlank(backend.getChatPromptTaskId())
                ? null
                : promptTaskService.get(backend.getChatPromptTaskId());
        String characterOwner = characterService.getBackendOwner(backend.getBackendId());

        try (LiveCredentialResolver.ResolvedLiveCredential credential =
                credentialResolver.resolve(chatContext, backend, chatPromptTask, characterOwner)) {

            // Enforce video/screen feature toggles & creator-quota video BYOK isolation (L13)
            validateRequestedMedia(request.videoInput(), request.screenInput(), liveParams, credential.billingMode());

            // Lazy backfill legacy chat_context rows where live_quota_type IS NULL, or chats created before the
            // creator enabled Live on the backend (stuck at 0 seconds with 0 usage while backend now grants quota).
            long backendQuota = backend.getLiveInitQuota() == null ? 0L : backend.getLiveInitQuota();
            String backendQuotaType =
                    StringUtils.isBlank(backend.getLiveQuotaType()) ? "seconds" : backend.getLiveQuotaType();
            boolean chatHasZeroSecondsQuota = "seconds".equalsIgnoreCase(chatContext.getLiveQuotaType())
                    && (chatContext.getLiveQuota() == null || chatContext.getLiveQuota() <= 0L);
            boolean backendGrantsQuota = "none".equalsIgnoreCase(backendQuotaType) || backendQuota > 0L;
            if (chatContext.getLiveQuotaType() == null) {
                liveMapper.backfillLiveQuotaIfNull(chatContext.getChatId(), backendQuota, backendQuotaType);
                chatContext.setLiveQuota(backendQuota);
                chatContext.setLiveQuotaType(backendQuotaType);
            } else if (chatHasZeroSecondsQuota
                    && backendGrantsQuota
                    && getChatLiveUsageSeconds(chatContext.getChatId()).compareTo(BigDecimal.ZERO) == 0) {
                liveMapper.syncUninitializedLiveQuota(chatContext.getChatId(), backendQuota, backendQuotaType);
                chatContext.setLiveQuota(backendQuota);
                chatContext.setLiveQuotaType(backendQuotaType);
            }

            String requestHash = sha256Hex(canonicalRequest(request, liveModel.getModelId()));
            ChatRunScope scope =
                    scopes.ensureActive(chatContext.getChatId(), chatContext.getUserId(), backend.getCharacterUid());

            // Idempotency check before reserving quota
            Optional<ChatLiveSession> existing = liveMapper.findByClientRequestId(
                    chatContext.getChatId(), scope.getGeneration(), request.clientRequestId());
            if (existing.isPresent()) {
                ChatLiveSession found = existing.get();
                if (!requestHash.equals(found.getRequestHash())) {
                    throw new RunConflictException(
                            "LIVE_REQUEST_CONFLICT", "clientRequestId already used with a different payload");
                }
                ActiveRuntime rt = activeRuntimes.get(found.getLiveId());
                return toAdmissionResult(
                        found, rt == null ? null : rt.connection().clientMaterial(), true);
            }

            boolean enforceCreatorQuota = credential.billingMode() == LiveBillingMode.CREATOR_QUOTA
                    && "seconds".equalsIgnoreCase(chatContext.getLiveQuotaType());
            BigDecimal maxDurationSeconds = toSeconds(properties.getMaxDuration());
            BigDecimal creatorTrialMaxSeconds = toSeconds(properties.getCreatorTrialMaxDuration());
            BigDecimal maxSlice =
                    enforceCreatorQuota ? maxDurationSeconds.min(creatorTrialMaxSeconds) : maxDurationSeconds;
            if (enforceCreatorQuota && (request.videoInput() || request.screenInput())) {
                double multiplier = Math.max(1.0d, properties.getVideoQuotaMultiplier());
                if (multiplier > 1.0d) {
                    maxSlice = maxSlice.divide(BigDecimal.valueOf(multiplier), 3, RoundingMode.DOWN);
                }
            }
            final BigDecimal boundedMaxSlice = maxSlice;
            BigDecimal chatQuotaLimitSeconds = enforceCreatorQuota
                    ? BigDecimal.valueOf(chatContext.getLiveQuota() == null ? 0L : chatContext.getLiveQuota())
                            .setScale(3, RoundingMode.DOWN)
                    : null;

            String userQuotaSubject = QuotaSubject.forLiveUser(request.userId());
            String chatQuotaSubject = enforceCreatorQuota ? QuotaSubject.forLiveChat(request.chatId()) : null;
            String capabilityHash = sha256Hex(liveModel.getModelId() + "|" + liveParams.toJson());
            String promptBindingJson = "{\"channel\":\"LIVE\",\"modelId\":\"" + liveModel.getModelId() + "\"}";

            // TX1: Reserve O(1) concurrency + trial slice (live-user -> live-chat lock order), create LIVE_SESSION run
            // and chat_live_session atomically (never occupies chat_run_scope.active_run_id!).
            AdmittedDbState admitted = transactions.execute(status -> {
                Optional<ChatLiveSession> raceExisting = liveMapper.findByClientRequestId(
                        chatContext.getChatId(), scope.getGeneration(), request.clientRequestId());
                if (raceExisting.isPresent()) {
                    ChatLiveSession found = raceExisting.get();
                    if (!requestHash.equals(found.getRequestHash())) {
                        throw new RunConflictException(
                                "LIVE_REQUEST_CONFLICT", "clientRequestId already used with a different payload");
                    }
                    return new AdmittedDbState(found, true);
                }

                BigDecimal effectiveSlice;
                try {
                    effectiveSlice = quotas.reserveLiveInsideTransaction(
                            userQuotaSubject,
                            properties.getMaxConcurrentPerUser(),
                            chatQuotaSubject,
                            chatQuotaLimitSeconds,
                            boundedMaxSlice);
                } catch (QuotaExhaustedException q) {
                    if ("LIVE_QUOTA_EXHAUSTED".equals(q.errorCode())) {
                        throw LiveException.quotaExhausted(q.getMessage());
                    }
                    throw LiveException.concurrencyExceeded(q.getMessage());
                }

                String liveId = UUID.randomUUID().toString();
                String runId = UUID.randomUUID().toString();
                String claimToken = UUID.randomUUID().toString();
                long connGen = liveMapper.nextConnectionGeneration(chatContext.getChatId(), scope.getGeneration());
                LocalDateTime nowUtc = utcNow();
                LocalDateTime deadlineUtc = nowUtc.plusNanos(effectiveSlice
                        .multiply(BigDecimal.valueOf(1_000_000_000L))
                        .longValue());
                LocalDateTime leaseUntilUtc = nowUtc.plus(properties.getLease());

                ChatRunRecord run = new ChatRunRecord()
                        .withRunId(runId)
                        .withRootRunId(runId)
                        .withChatId(chatContext.getChatId())
                        .withUserId(chatContext.getUserId())
                        .withCharacterUid(backend.getCharacterUid())
                        .withBackendId(backend.getBackendId())
                        .withGeneration(scope.getGeneration())
                        .withDriver(DriverKind.LIVE_SESSION.name())
                        .withState(RunState.RUNNING.name())
                        .withPhase("live.creating")
                        .withTargetVersion(1L)
                        .withRevision(0L)
                        .withRetryCount(0)
                        .withClaimEpoch(1L)
                        .withClaimToken(claimToken)
                        .withLeaseUntil(leaseUntilUtc)
                        .withNextWakeAt(leaseUntilUtc.isBefore(deadlineUtc) ? leaseUntilUtc : deadlineUtc)
                        .withClientRequestId("live:" + request.clientRequestId())
                        .withRequestHash(requestHash)
                        .withDeadline(deadlineUtc)
                        .withPromptBinding(promptBindingJson)
                        .withBudgetLimits("{\"maxSeconds\":" + effectiveSlice.toPlainString() + "}")
                        .withBudgetReserved("{\"liveSeconds\":" + effectiveSlice.toPlainString() + "}")
                        .withBudgetReported("{}")
                        .withLastSeq(0L)
                        .withGmtCreate(nowUtc)
                        .withGmtModified(nowUtc);
                runMapper.insertRun(run);

                ChatLiveSession session = new ChatLiveSession()
                        .withLiveId(liveId)
                        .withRunId(runId)
                        .withChatId(chatContext.getChatId())
                        .withGeneration(scope.getGeneration())
                        .withConnectionGeneration(connGen)
                        .withClientRequestId(request.clientRequestId())
                        .withRequestHash(requestHash)
                        .withProvider(liveModel.getProvider())
                        .withModelId(liveModel.getModelId())
                        .withState(LiveSessionState.CREATING.name())
                        .withCapabilityHash(capabilityHash)
                        .withPromptBinding(promptBindingJson)
                        .withConsentVersion(request.consentVersion())
                        .withAudioInput((byte) (request.audioInput() ? 1 : 0))
                        .withVideoInput((byte) (request.videoInput() ? 1 : 0))
                        .withScreenInput((byte) (request.screenInput() ? 1 : 0))
                        .withBillingMode(credential.billingMode().name())
                        .withUsageSeconds(BigDecimal.ZERO.setScale(3, RoundingMode.DOWN))
                        .withUsageStatus("pending")
                        .withReservedSliceSeconds(effectiveSlice)
                        .withQuotaSubject(userQuotaSubject)
                        .withChatQuotaSubject(chatQuotaSubject)
                        .withQuotaReleased((byte) 0)
                        .withLastProviderSeq(0L)
                        .withClaimToken(claimToken)
                        .withLeaseUntil(leaseUntilUtc)
                        .withDeadline(deadlineUtc);
                try {
                    liveMapper.insertSession(session);
                } catch (DuplicateKeyException dup) {
                    throw new RunConflictException("LIVE_REQUEST_CONFLICT", "Duplicate live admission request");
                }
                return new AdmittedDbState(session, false);
            });

            if (admitted.reused()) {
                ActiveRuntime rt = activeRuntimes.get(admitted.session().getLiveId());
                return toAdmissionResult(
                        admitted.session(), rt == null ? null : rt.connection().clientMaterial(), true);
            }

            ChatLiveSession session = admitted.session();
            transcriptAssembler.registerSession(session.getLiveId(), session.getChatId(), session.getRunId());

            String resolvedBaseUrl = StringUtils.isNotBlank(liveParams.baseUrl())
                    ? liveParams.baseUrl()
                    : capabilityCatalog
                            .findByModelId(liveModel.getModelId())
                            .map(LiveCapabilityCatalog.LiveModelCapability::defaultBaseUrl)
                            .orElse("https://api.openai.com/v1");
            String resolvedVoice = StringUtils.isNotBlank(liveParams.voice())
                    ? liveParams.voice()
                    : capabilityCatalog
                            .findByModelId(liveModel.getModelId())
                            .map(LiveCapabilityCatalog.LiveModelCapability::defaultVoice)
                            .orElse("alloy");

            LiveProviderAdapter.SessionCreateCommand providerCmd = new LiveProviderAdapter.SessionCreateCommand(
                    session.getLiveId(),
                    liveModel.getProvider(),
                    liveModel.getName(),
                    resolvedBaseUrl,
                    credential.secretToken(),
                    resolvedVoice,
                    liveParams.speechEagerness(),
                    buildLiveInstructions(chatContext, backend, chatPromptTask, characterOwner, session.getChatId()),
                    request.offerSdp(),
                    request.audioInput(),
                    request.videoInput(),
                    request.screenInput(),
                    false,
                    true);

            SidebandBridgeListener listener = new SidebandBridgeListener(session.getLiveId());
            LiveProviderAdapter.SidebandConnection conn;
            try {
                conn = providerAdapter.openSession(providerCmd, listener);
            } catch (RuntimeException ex) {
                // Provider handshake failed before session started: settle 0 usage and release concurrency + slice!
                settleTerminalSession(
                        session.getLiveId(),
                        LiveSessionState.CLOSED_UNCONFIRMED,
                        BigDecimal.ZERO.setScale(3, RoundingMode.DOWN),
                        "unconfirmed",
                        ex instanceof LiveException le ? le.errorCode() : "LIVE_CONNECT_FAILED");
                throw ex;
            }

            // L01: Ensure no long-lived secret leaks into clientMaterial & verify sideband is established
            LiveProviderAdapter.ClientConnectionMaterial material = conn.clientMaterial();
            if (material != null && credential.secretToken().equals(material.ephemeralToken())) {
                conn.close();
                settleTerminalSession(
                        session.getLiveId(),
                        LiveSessionState.CLOSED_UNCONFIRMED,
                        BigDecimal.ZERO.setScale(3, RoundingMode.DOWN),
                        "unconfirmed",
                        "LIVE_PROTOCOL_UNSUPPORTED");
                throw LiveException.protocolUnsupported("Provider adapter attempted to leak long-lived API key");
            }

            Instant startedAt = clock.instant();
            Instant deadline = startedAt.plusNanos(session.getReservedSliceSeconds()
                    .multiply(BigDecimal.valueOf(1_000_000_000L))
                    .longValue());

            ActiveRuntime runtime = new ActiveRuntime(
                    session.getLiveId(),
                    session.getRunId(),
                    session.getChatId(),
                    request.userId(),
                    session.getGeneration(),
                    session.getConnectionGeneration(),
                    credential.billingMode(),
                    session.getReservedSliceSeconds(),
                    startedAt,
                    deadline,
                    conn,
                    new AtomicReference<>(BigDecimal.ZERO.setScale(3, RoundingMode.DOWN)),
                    new AtomicBoolean(false),
                    new AtomicBoolean(false));
            activeRuntimes.put(session.getLiveId(), runtime);

            if (conn.isSidebandActive() || (material != null && StringUtils.isNotBlank(material.ephemeralToken()))) {
                activateSession(session.getLiveId(), session.getClaimToken(), conn.providerSessionId(), startedAt);
                session.setState(LiveSessionState.ACTIVE.name());
                session.setProviderSessionId(conn.providerSessionId());
                session.setDeadline(LocalDateTime.ofInstant(deadline, ZoneOffset.UTC));
            }
            return toAdmissionResult(session, material, false);
        }
    }

    /** Handles the independent Live control commands without conflating their semantics (L04 / L05 / L13). */
    public ControlResult control(String chatId, String userId, String liveId, ControlCommand command) {
        Objects.requireNonNull(chatId, "chatId is required");
        Objects.requireNonNull(userId, "userId is required");
        Objects.requireNonNull(liveId, "liveId is required");
        Objects.requireNonNull(command, "command is required");

        ChatLiveSession session = liveMapper
                .findSession(liveId)
                .orElseThrow(() -> LiveException.badRequest("LIVE_SESSION_NOT_FOUND", "Live session not found"));
        if (!chatId.equals(session.getChatId())) {
            throw new LiveException(403, "LIVE_FORBIDDEN", "Live session does not belong to chat");
        }
        ChatContext chatContext = chatContextService.get(chatId);
        if (chatContext == null || !userId.equals(chatContext.getUserId())) {
            throw new LiveException(403, "LIVE_FORBIDDEN", "Chat does not belong to current user");
        }
        if (command.connectionGeneration() > 0
                && !Objects.equals(session.getConnectionGeneration(), command.connectionGeneration())) {
            throw LiveException.conflict(
                    "LIVE_CONNECTION_STALE", "Stale connectionGeneration for Live control command");
        }

        ActiveRuntime runtime = activeRuntimes.get(liveId);
        return switch (command.action()) {
            case STOP_PLAYBACK -> {
                if (runtime != null) {
                    runtime.connection().stopPlayback();
                }
                yield new ControlResult(
                        liveId,
                        session.getConnectionGeneration(),
                        command.action(),
                        true,
                        session.getState(),
                        "playback_stopped");
            }
            case MUTE -> {
                boolean audioEnabled = !Boolean.TRUE.equals(command.enabled());
                liveMapper.updateMediaFlags(liveId, (byte) (audioEnabled ? 1 : 0), null, null);
                yield new ControlResult(
                        liveId,
                        session.getConnectionGeneration(),
                        command.action(),
                        true,
                        session.getState(),
                        audioEnabled ? "unmuted" : "muted");
            }
            case VIDEO -> {
                boolean enableVideo = Boolean.TRUE.equals(command.enabled());
                if (enableVideo) {
                    CharacterBackend backend = characterService.getBackend(chatContext.getBackendId());
                    LiveParams params = LiveParams.parse(backend == null ? null : backend.getLiveParams());
                    validateRequestedMedia(true, false, params, LiveBillingMode.valueOf(session.getBillingMode()));
                }
                liveMapper.updateMediaFlags(liveId, null, (byte) (enableVideo ? 1 : 0), null);
                yield new ControlResult(
                        liveId,
                        session.getConnectionGeneration(),
                        command.action(),
                        true,
                        session.getState(),
                        enableVideo ? "video_on" : "video_off");
            }
            case SCREEN -> {
                boolean enableScreen = Boolean.TRUE.equals(command.enabled());
                if (enableScreen) {
                    CharacterBackend backend = characterService.getBackend(chatContext.getBackendId());
                    LiveParams params = LiveParams.parse(backend == null ? null : backend.getLiveParams());
                    validateRequestedMedia(false, true, params, LiveBillingMode.valueOf(session.getBillingMode()));
                }
                liveMapper.updateMediaFlags(liveId, null, null, (byte) (enableScreen ? 1 : 0));
                yield new ControlResult(
                        liveId,
                        session.getConnectionGeneration(),
                        command.action(),
                        true,
                        session.getState(),
                        enableScreen ? "screen_on" : "screen_off");
            }
            case CANCEL_TASK -> {
                if (StringUtils.isBlank(command.targetTaskRunId())) {
                    throw LiveException.badRequest(
                            "TASK_RUN_ID_REQUIRED", "targetTaskRunId is required for cancelTask");
                }
                long expectedVersion = command.expectedTargetVersion() == null ? 1L : command.expectedTargetVersion();
                runs.requestCancel(command.targetTaskRunId(), expectedVersion, Duration.ofDays(7));
                if (wakeupBus != null) {
                    wakeupBus.signal("live-cancel-task:" + command.targetTaskRunId());
                }
                yield new ControlResult(
                        liveId,
                        session.getConnectionGeneration(),
                        command.action(),
                        true,
                        session.getState(),
                        "task_cancel_requested");
            }
            case MODIFY_TASK -> {
                if (StringUtils.isBlank(command.targetTaskRunId())
                        || command.expectedTargetVersion() == null
                        || StringUtils.isBlank(command.newGoal())) {
                    throw LiveException.badRequest(
                            "MODIFY_TASK_INVALID", "targetTaskRunId, expectedTargetVersion, and newGoal are required");
                }
                if (taskMapper == null) {
                    throw LiveException.protocolUnsupported("Task coordination mapper unavailable");
                }
                String newGoal = command.newGoal().trim();
                int updated = taskMapper.retargetRun(
                        command.targetTaskRunId(),
                        command.expectedTargetVersion(),
                        sha256Hex(newGoal),
                        newGoal.length() <= 200 ? newGoal : newGoal.substring(0, 200));
                if (updated != 1) {
                    throw LiveException.conflict("RUN_TARGET_SUPERSEDED", "Task targetVersion has changed");
                }
                taskMapper.supersedeDeliveriesForRun(command.targetTaskRunId(), command.expectedTargetVersion() + 1L);
                if (wakeupBus != null) {
                    wakeupBus.signal("live-modify-task:" + command.targetTaskRunId());
                }
                yield new ControlResult(
                        liveId,
                        session.getConnectionGeneration(),
                        command.action(),
                        true,
                        session.getState(),
                        "task_modified");
            }
            case CLOSE -> {
                BackgroundPolicy policy =
                        command.backgroundPolicy() == null ? BackgroundPolicy.CONTINUE : command.backgroundPolicy();
                if (policy == BackgroundPolicy.CANCEL && StringUtils.isNotBlank(command.targetTaskRunId())) {
                    long expectedVersion =
                            command.expectedTargetVersion() == null ? 1L : command.expectedTargetVersion();
                    runs.requestCancel(command.targetTaskRunId(), expectedVersion, Duration.ofDays(7));
                }
                requestServerClose(liveId, "USER_CLOSED");
                yield new ControlResult(
                        liveId,
                        session.getConnectionGeneration(),
                        command.action(),
                        true,
                        LiveSessionState.CLOSE_REQUESTED.name(),
                        "close_requested");
            }
        };
    }

    /**
     * Evaluates the dual-clock cutoff guard for an active Live session (L13).
     * Can be invoked periodically by a watchdog scheduler and directly in deterministic tests with a fake {@link Clock}.
     */
    public DualClockDecision evaluateDualClock(String liveId) {
        ActiveRuntime runtime = activeRuntimes.get(liveId);
        if (runtime == null) {
            return new DualClockDecision(false, false, null);
        }

        Instant now = clock.instant();
        Duration warningBefore = properties.getQuotaWarningBefore() == null
                ? Duration.ofSeconds(30)
                : properties.getQuotaWarningBefore();
        Duration closeBuffer =
                properties.getCloseBuffer() == null ? Duration.ofSeconds(2) : properties.getCloseBuffer();

        boolean warningSent = false;
        Instant warnAt = runtime.deadline().minus(warningBefore);
        if (!now.isBefore(warnAt) && runtime.warningEmitted().compareAndSet(false, true)) {
            long remainingSeconds =
                    Math.max(0L, Duration.between(now, runtime.deadline()).getSeconds());
            publishLiveMetaEvent(
                    runtime,
                    "live.quota_warning",
                    Map.of(
                            "liveId", liveId,
                            "remainingSeconds", remainingSeconds,
                            "billingMode", runtime.billingMode().name()));
            warningSent = true;
        }

        BigDecimal reported = runtime.maxReportedUsage().get();
        boolean usageReached = runtime.billingMode() == LiveBillingMode.CREATOR_QUOTA
                && runtime.reservedSliceSeconds().compareTo(BigDecimal.ZERO) > 0
                && reported.compareTo(runtime.reservedSliceSeconds()) >= 0;
        boolean clockReached = !now.isBefore(runtime.deadline().minus(closeBuffer));

        if (usageReached || clockReached) {
            String reason = usageReached ? "LIVE_QUOTA_EXHAUSTED" : "LIVE_DEADLINE_REACHED";
            boolean triggered = requestServerClose(liveId, reason);
            if (triggered) {
                publishLiveMetaEvent(
                        runtime,
                        "live.quota_exhausted",
                        Map.of(
                                "liveId",
                                liveId,
                                "reason",
                                reason,
                                "usageSeconds",
                                reported.toPlainString(),
                                "billingMode",
                                runtime.billingMode().name()));
            }
            return new DualClockDecision(warningSent, triggered, reason);
        }

        return new DualClockDecision(warningSent, false, null);
    }

    /**
     * Initiates server-side sideband {@code session.close} (L13 / §14) so a malicious client cannot continue billing.
     */
    public boolean requestServerClose(String liveId, String reason) {
        ActiveRuntime runtime = activeRuntimes.get(liveId);
        liveMapper.markCloseRequested(liveId, reason);
        transcriptAssembler.sealAndFlush(liveId, null, TranscriptAssembler.FlushReason.SESSION_CLOSE);
        if (runtime != null && runtime.closeSent().compareAndSet(false, true)) {
            runtime.connection().sendClose(reason);
            return true;
        }
        return false;
    }

    /**
     * Handles {@code session.delegation.created} from the server sideband (L01 / L02).
     * Returns the created or reused {@code LIVE_DELEGATION} task run ID, or {@code Optional.empty()} when
     * clarification was requested instead of spawning a task.
     */
    public Optional<String> handleDelegationCreated(
            String liveId, String delegationId, String goalText, Long startMs, Long endMs) {
        Objects.requireNonNull(liveId, "liveId is required");
        Objects.requireNonNull(delegationId, "delegationId is required");

        ActiveRuntime runtime = activeRuntimes.get(liveId);
        if (runtime == null || !runtime.connection().isSidebandActive()) {
            throw LiveException.protocolUnsupported(
                    "Background side-effect delegation is forbidden without an active server sideband");
        }
        ChatLiveSession session = liveMapper
                .findSession(liveId)
                .orElseThrow(() -> LiveException.badRequest("LIVE_SESSION_NOT_FOUND", "Live session not found"));
        if (!Objects.equals(session.getConnectionGeneration(), runtime.connectionGeneration())) {
            return Optional.empty();
        }

        // Flush transcript at delegation boundary (L09)
        List<TranscriptAssembler.SegmentView> timeline = transcriptAssembler.flushForDelegation(liveId, startMs, endMs);

        // L02: If delegation has no concrete goal text, request clarification via thinking.append instead of running
        if (StringUtils.isBlank(goalText)) {
            appendToSession(
                    liveId,
                    LiveProviderAdapter.AppendKind.THINKING,
                    "Please clarify the user's requested task goal before running background tools.");
            return Optional.empty();
        }

        ChatContext context = chatContextService.get(session.getChatId());
        CharacterBackend backend = context == null ? null : characterService.getBackend(context.getBackendId());
        if (context == null
                || backend == null
                || backend.getEnableLive() == null
                || backend.getEnableLive() != (byte) 1) {
            throw LiveException.notConfigured("Live mode disabled; delegation rejected");
        }

        String canonicalTriple = liveId + "|" + session.getConnectionGeneration() + "|" + delegationId;
        String clientRequestId = sha256Hex(canonicalTriple); // 64 ASCII chars
        String requestPayload = InfoUtils.toJsonString(Map.of(
                "delegationId", delegationId,
                "goal", goalText.trim(),
                "timelineCount", timeline.size()));
        String requestHash = sha256Hex(requestPayload);

        RunRepository.AdmitResult result = runs.admit(new RunRepository.AdmitRequest(
                session.getChatId(),
                context.getUserId(),
                backend.getCharacterUid(),
                backend.getBackendId(),
                DriverKind.LIVE_DELEGATION,
                session.getRunId(),
                clientRequestId,
                requestHash,
                requestPayload,
                liveId,
                session.getConnectionGeneration(),
                delegationId,
                Duration.ofMinutes(15),
                session.getPromptBinding(),
                "{\"maxSteps\":24}"));
        if (result.created() && wakeupBus != null) {
            wakeupBus.signal("live-delegation:" + result.run().getRunId());
        }
        return Optional.of(result.run().getRunId());
    }

    /**
     * Appends commentary/thinking/instructions to the provider sideband with strict {@code <= 500} token cap (L06).
     */
    public LiveProviderAdapter.AppendResult appendToSession(
            String liveId, LiveProviderAdapter.AppendKind kind, String text) {
        Objects.requireNonNull(liveId, "liveId is required");
        Objects.requireNonNull(kind, "kind is required");
        int estimatedTokens = estimateTokens(text);
        if (estimatedTokens > LiveProviderAdapter.MAX_APPEND_TOKENS) {
            throw LiveException.badRequest(
                    "LIVE_APPEND_TOO_LARGE",
                    "Live " + kind.name().toLowerCase(Locale.ROOT) + " append exceeds 500 token cap (" + estimatedTokens
                            + ")");
        }
        ActiveRuntime runtime = activeRuntimes.get(liveId);
        if (runtime == null || !runtime.connection().isSidebandActive()) {
            return new LiveProviderAdapter.AppendResult(false, null, "LIVE_SIDEBAND_INACTIVE");
        }
        return runtime.connection().append(kind, text == null ? "" : text, estimatedTokens);
    }

    /**
     * Delivers a delegated task result back into a Live session, enforcing {@code connectionGeneration} fencing (L02/L05),
     * {@code <= 500} token cap (L06), and marking lost ACKs as {@code UNKNOWN} without blind replay (L06).
     */
    public LiveDeliveryOutcome deliverTaskResultToLive(
            String liveId,
            long expectedConnectionGeneration,
            String sourceRunId,
            long targetVersion,
            String delegationId,
            LiveProviderAdapter.AppendKind kind,
            String summaryText) {
        ChatLiveSession session = liveMapper.findSession(liveId).orElse(null);
        if (session == null || LiveSessionState.valueOf(session.getState()).isTerminal()) {
            return new LiveDeliveryOutcome(false, "DROPPED", null, "LIVE_SESSION_CLOSED");
        }
        if (!Objects.equals(session.getConnectionGeneration(), expectedConnectionGeneration)) {
            return new LiveDeliveryOutcome(false, "SUPERSEDED", null, "LIVE_CONNECTION_STALE");
        }
        int tokens = estimateTokens(summaryText);
        if (tokens > LiveProviderAdapter.MAX_APPEND_TOKENS) {
            return new LiveDeliveryOutcome(false, "FAILED", null, "LIVE_APPEND_TOO_LARGE");
        }

        ActiveRuntime runtime = activeRuntimes.get(liveId);
        if (runtime == null || !runtime.connection().isSidebandActive()) {
            return new LiveDeliveryOutcome(false, "DROPPED", null, "LIVE_SIDEBAND_INACTIVE");
        }

        // Persist delivery intent before provider append when taskMapper is available
        String deliveryId = UUID.randomUUID().toString();
        if (taskMapper != null && StringUtils.isNotBlank(sourceRunId)) {
            taskMapper.insertDeliveryIgnore(new ChatRunDelivery()
                    .withDeliveryId(deliveryId)
                    .withSourceRunId(sourceRunId)
                    .withTargetVersion(targetVersion)
                    .withChatId(session.getChatId())
                    .withGeneration(session.getGeneration())
                    .withDestination("LIVE")
                    .withLiveId(liveId)
                    .withConnectionGeneration(expectedConnectionGeneration)
                    .withResultHash(sha256Hex(summaryText))
                    .withPayloadRef(summaryText.length() <= 200 ? summaryText : summaryText.substring(0, 200))
                    .withState("CLAIMED")
                    .withDueAt(utcNow())
                    .withDelegationId(delegationId)
                    .withGmtCreate(utcNow())
                    .withGmtModified(utcNow()));
        }

        LiveProviderAdapter.AppendResult result = runtime.connection().append(kind, summaryText, tokens);
        if (result.acknowledged()) {
            return new LiveDeliveryOutcome(true, "DELIVERED", result.providerEventId(), null);
        }
        // L06: Non-idempotent commentary whose ACK is lost is marked UNKNOWN (never blindly replayed!)
        String state = kind == LiveProviderAdapter.AppendKind.COMMENTARY ? "UNKNOWN" : "FAILED";
        return new LiveDeliveryOutcome(
                false,
                state,
                result.providerEventId(),
                StringUtils.defaultIfBlank(result.errorCode(), "ACTION_OUTCOME_UNKNOWN"));
    }

    /**
     * Recovers Live sessions whose owning node crashed (lease expired), attempts remote close by
     * {@code provider_session_id}, and conservatively deducts {@code max(reportedUsage, wallClockElapsed, reservedSlice)}
     * so crashes can never be abused to zero out creator trial quota (L12).
     */
    public int recoverExpiredLeases(int limit) {
        LocalDateTime nowUtc = utcNow();
        List<ChatLiveSession> expired =
                transactions.execute(status -> liveMapper.findExpiredLeaseSessions(nowUtc, Math.max(1, limit)));
        if (expired == null || expired.isEmpty()) {
            return 0;
        }
        int recovered = 0;
        for (ChatLiveSession session : expired) {
            // Attempt remote close if provider_session_id exists
            if (StringUtils.isNotBlank(session.getProviderSessionId())) {
                tryRemoteClose(session);
            }
            BigDecimal reported = session.getUsageSeconds() == null ? BigDecimal.ZERO : session.getUsageSeconds();
            BigDecimal reserved =
                    session.getReservedSliceSeconds() == null ? BigDecimal.ZERO : session.getReservedSliceSeconds();
            BigDecimal wallElapsed = BigDecimal.ZERO;
            if (session.getGmtCreate() != null) {
                long millis = Math.max(
                        0L, Duration.between(session.getGmtCreate(), nowUtc).toMillis());
                wallElapsed = BigDecimal.valueOf(millis).divide(BigDecimal.valueOf(1000L), 3, RoundingMode.UP);
            }
            BigDecimal conservative = reported.max(wallElapsed).max(reserved).setScale(3, RoundingMode.UP);
            if (settleTerminalSession(
                    session.getLiveId(),
                    LiveSessionState.CLOSED_UNCONFIRMED,
                    conservative,
                    "unconfirmed",
                    "LIVE_CLOSE_UNCONFIRMED")) {
                recovered++;
            }
        }
        return recovered;
    }

    /** Returns total settled + reserved Live usage seconds for a chat (used by {@code MemoryUsageDTO}). */
    public BigDecimal getChatLiveUsageSeconds(String chatId) {
        return quotas.find(QuotaSubject.forLiveChat(chatId))
                .map(ChatRunQuota::getSettledLiveSeconds)
                .orElse(BigDecimal.ZERO.setScale(3, RoundingMode.DOWN));
    }

    public Optional<ChatLiveSession> findSession(String liveId) {
        return liveMapper.findSession(liveId);
    }

    public ActiveRuntime getActiveRuntime(String liveId) {
        return activeRuntimes.get(liveId);
    }

    /** Exposed for unit tests & sideband event ingestion. */
    public void onUsageUpdated(String liveId, long providerSeq, BigDecimal totalUsageSeconds) {
        if (totalUsageSeconds == null || totalUsageSeconds.compareTo(BigDecimal.ZERO) < 0) {
            return;
        }
        BigDecimal scaled = totalUsageSeconds.setScale(3, RoundingMode.UP);
        ActiveRuntime runtime = activeRuntimes.get(liveId);
        if (runtime != null) {
            runtime.maxReportedUsage().accumulateAndGet(scaled, BigDecimal::max);
        }
        liveMapper.recordMonotonicUsage(liveId, scaled, Math.max(0L, providerSeq));
        evaluateDualClock(liveId);
    }

    /** Exposed for normal provider {@code session.closed} completion (L07). */
    public boolean onProviderSessionClosed(String liveId, BigDecimal finalUsageSeconds, String reason) {
        ActiveRuntime runtime = activeRuntimes.remove(liveId);
        transcriptAssembler.closeAndFlush(liveId);
        BigDecimal bestUsage = finalUsageSeconds == null ? BigDecimal.ZERO : finalUsageSeconds;
        if (runtime != null) {
            bestUsage = bestUsage.max(runtime.maxReportedUsage().get());
            try {
                runtime.connection().close();
            } catch (RuntimeException ignored) {
                // Best-effort resource cleanup
            }
        }
        return settleTerminalSession(
                liveId, LiveSessionState.CLOSED_CONFIRMED, bestUsage.setScale(3, RoundingMode.UP), "confirmed", reason);
    }

    /** Exposed when the sideband/socket drops before {@code session.closed} arrives (L07 / L12). */
    public boolean onSidebandDisconnected(String liveId, String reason) {
        ActiveRuntime runtime = activeRuntimes.remove(liveId);
        transcriptAssembler.closeAndFlush(liveId);
        BigDecimal bestUsage = BigDecimal.ZERO;
        if (runtime != null) {
            bestUsage = runtime.maxReportedUsage().get();
            long elapsedMs = Math.max(
                    0L, Duration.between(runtime.startedAt(), clock.instant()).toMillis());
            BigDecimal elapsedSec = BigDecimal.valueOf(elapsedMs).divide(BigDecimal.valueOf(1000L), 3, RoundingMode.UP);
            bestUsage = bestUsage.max(elapsedSec);
            try {
                runtime.connection().close();
            } catch (RuntimeException ignored) {
                // Best-effort cleanup
            }
        }
        return settleTerminalSession(
                liveId,
                LiveSessionState.CLOSED_UNCONFIRMED,
                bestUsage.setScale(3, RoundingMode.UP),
                "unconfirmed",
                StringUtils.defaultIfBlank(reason, "LIVE_CLOSE_UNCONFIRMED"));
    }

    private void activateSession(String liveId, String claimToken, String providerSessionId, Instant startedAt) {
        ChatLiveSession current = liveMapper.findSession(liveId).orElse(null);
        if (current == null) {
            return;
        }
        LocalDateTime nowUtc = LocalDateTime.ofInstant(startedAt, ZoneOffset.UTC);
        LocalDateTime leaseUntil = nowUtc.plus(properties.getLease());
        LocalDateTime deadline = nowUtc.plusNanos(current.getReservedSliceSeconds()
                .multiply(BigDecimal.valueOf(1_000_000_000L))
                .longValue());
        liveMapper.activateSession(liveId, claimToken, providerSessionId, leaseUntil, deadline);
    }

    private boolean settleTerminalSession(
            String liveId,
            LiveSessionState terminalState,
            BigDecimal finalUsageSeconds,
            String usageStatus,
            String errorCode) {
        BigDecimal nonNegative = finalUsageSeconds == null || finalUsageSeconds.compareTo(BigDecimal.ZERO) < 0
                ? BigDecimal.ZERO.setScale(3, RoundingMode.DOWN)
                : finalUsageSeconds.setScale(3, RoundingMode.UP);
        return Boolean.TRUE.equals(transactions.execute(status -> {
            ChatLiveSession session = liveMapper.lockSession(liveId).orElse(null);
            if (session == null || (session.getQuotaReleased() != null && session.getQuotaReleased() == (byte) 1)) {
                return false;
            }
            BigDecimal settledUsage = session.getUsageSeconds() == null
                    ? nonNegative
                    : session.getUsageSeconds().max(nonNegative);
            int updated = liveMapper.closeAndReleaseQuotaCas(
                    liveId, terminalState.name(), settledUsage, usageStatus, errorCode);
            if (updated != 1) {
                return false;
            }
            quotas.settleLiveInsideTransaction(
                    session.getQuotaSubject(),
                    session.getChatQuotaSubject(),
                    session.getReservedSliceSeconds(),
                    settledUsage);
            liveMapper.finishLiveRun(
                    session.getRunId(),
                    terminalState == LiveSessionState.CLOSED_CONFIRMED
                            ? RunState.SUCCEEDED.name()
                            : RunState.FAILED.name(),
                    "live." + terminalState.name().toLowerCase(Locale.ROOT),
                    errorCode,
                    utcNow().plusDays(7));
            return true;
        }));
    }

    private void tryRemoteClose(ChatLiveSession session) {
        try {
            ChatContext ctx = chatContextService.get(session.getChatId());
            if (ctx == null) {
                return;
            }
            CharacterBackend backend = characterService.getBackend(ctx.getBackendId());
            if (backend == null) {
                return;
            }
            PromptTask chatPromptTask = promptTaskService == null || StringUtils.isBlank(backend.getChatPromptTaskId())
                    ? null
                    : promptTaskService.get(backend.getChatPromptTaskId());
            String owner = characterService.getBackendOwner(backend.getBackendId());
            LiveParams params = LiveParams.parse(backend.getLiveParams());
            String baseUrl = StringUtils.isNotBlank(params.baseUrl())
                    ? params.baseUrl()
                    : capabilityCatalog
                            .findByModelId(session.getModelId())
                            .map(LiveCapabilityCatalog.LiveModelCapability::defaultBaseUrl)
                            .orElse("https://api.openai.com/v1");
            try (LiveCredentialResolver.ResolvedLiveCredential cred =
                    credentialResolver.resolve(ctx, backend, chatPromptTask, owner)) {
                providerAdapter.remoteCloseSession(
                        session.getProvider(), baseUrl, cred.secretToken(), session.getProviderSessionId());
            }
        } catch (RuntimeException ignored) {
            // Recovery settlement must always proceed even if remote close fails.
        }
    }

    private final java.util.concurrent.atomic.AtomicLong liveMetaSeq = new java.util.concurrent.atomic.AtomicLong(0L);

    private void publishLiveMetaEvent(ActiveRuntime runtime, String eventType, Map<String, Object> payload) {
        long seq = liveMetaSeq.incrementAndGet();
        RunEventEnvelope envelope = new RunEventEnvelope(
                RunEventEnvelope.VERSION,
                eventType,
                runtime.runId(),
                runtime.chatId(),
                "d:" + seq,
                false,
                clock.millis(),
                DriverKind.LIVE_SESSION.name(),
                1L,
                RunState.RUNNING.name(),
                RunEventVisibility.PUBLIC.name(),
                InfoUtils.defaultMapper().valueToTree(new LinkedHashMap<>(payload)));
        eventBus.publishDelta(envelope);
    }

    private String buildLiveInstructions(
            ChatContext chatContext,
            CharacterBackend backend,
            PromptTask chatPromptTask,
            String characterOwnerId,
            String chatId) {
        StringBuilder sb = new StringBuilder();
        try {
            CharacterInfo info = backend == null ? null : characterService.summaryByUid(backend.getCharacterUid());
            User chatter =
                    (sysUserService == null || chatContext == null || StringUtils.isBlank(chatContext.getUserId()))
                            ? null
                            : sysUserService.loadByUserId(chatContext.getUserId());
            User owner = (sysUserService == null || StringUtils.isBlank(characterOwnerId))
                    ? null
                    : sysUserService.loadByUserId(characterOwnerId);

            String charName = StringUtils.firstNonBlank(
                    chatContext == null ? null : chatContext.getCharacterNickname(),
                    info == null ? null : info.getNickname(),
                    info == null ? null : info.getName());
            String userNickname = StringUtils.firstNonBlank(
                    chatContext == null ? null : chatContext.getUserNickname(),
                    chatter == null ? null : chatter.getNickname(),
                    chatter == null ? null : chatter.getPreferredUsername(),
                    chatter == null ? null : chatter.getUsername());
            String userProfile = StringUtils.firstNonBlank(
                    chatContext == null ? null : chatContext.getUserProfile(),
                    chatter == null ? null : chatter.getProfile());
            String lang = info == null ? null : info.getLang();

            String compiledSystemPrompt = compileCharacterPromptForLive(
                    chatContext, info, chatPromptTask, owner, charName, userNickname, userProfile, lang);

            if (StringUtils.isNotBlank(compiledSystemPrompt)) {
                sb.append(compiledSystemPrompt);
            } else {
                sb.append(PlatformPromptCatalog.channelPrompt(PromptChannel.VOICE_LIVE, lang))
                        .append("\n\n");
                if (StringUtils.isNotBlank(charName)) {
                    sb.append("You are ").append(charName).append(".\n");
                }
                if (info != null) {
                    if (StringUtils.isNotBlank(info.getProfile())) {
                        sb.append("Profile: ").append(info.getProfile()).append('\n');
                    }
                    if (StringUtils.isNotBlank(info.getDescription())) {
                        sb.append("Description: ").append(info.getDescription()).append('\n');
                    }
                    if (StringUtils.isNotBlank(info.getChatStyle())) {
                        sb.append("Speaking style: ")
                                .append(info.getChatStyle())
                                .append('\n');
                    }
                    if (StringUtils.isNotBlank(info.getChatExample())) {
                        sb.append("Style examples: ")
                                .append(info.getChatExample())
                                .append('\n');
                    }
                    if (StringUtils.isNotBlank(lang)) {
                        sb.append("Primary language: ")
                                .append(LangUtils.codeToLabel(lang))
                                .append('\n');
                    }
                }
                if (StringUtils.isNotBlank(userNickname)) {
                    sb.append("The user's name is ").append(userNickname).append(".\n");
                }
                if (StringUtils.isNotBlank(userProfile)) {
                    sb.append("User profile: ").append(userProfile).append('\n');
                }
                if (chatContext != null && StringUtils.isNotBlank(chatContext.getAbout())) {
                    sb.append("Scene / context: ")
                            .append(chatContext.getAbout())
                            .append('\n');
                }
            }

            String recentHistory = buildRecentTextChatContext(chatId, charName, userNickname);
            if (StringUtils.isNotBlank(recentHistory)) {
                if (!sb.isEmpty()) {
                    sb.append("\n\nRecent chat history:\n");
                }
                sb.append(recentHistory);
            }
        } catch (RuntimeException ignored) {
            // Fall back to reconnect seed only if character/prompt lookup is unavailable.
        }
        String seed = buildReconnectSeed(chatId);
        if (StringUtils.isNotBlank(seed)) {
            if (!sb.isEmpty()) {
                sb.append("\n\nRecent live call transcript:\n");
            }
            sb.append(seed);
        }
        return sb.toString().trim();
    }

    private String compileCharacterPromptForLive(
            ChatContext chatContext,
            CharacterInfo characterInfo,
            PromptTask promptTask,
            User owner,
            String characterNickname,
            String userNickname,
            String userProfile,
            String lang) {
        if (characterInfo == null
                || promptTask == null
                || promptService == null
                || StringUtils.isBlank(promptTask.getPromptUid())) {
            return null;
        }
        try {
            Long promptId = promptService.getLatestIdByUid(promptTask.getPromptUid(), owner);
            if (promptId == null) {
                return null;
            }
            Triple<PromptInfo, List<String>, List<String>> promptDetails = promptService.details(promptId, owner);
            PromptInfo promptInfo = promptDetails == null ? null : promptDetails.getLeft();
            if (promptInfo == null) {
                return null;
            }
            String promptTemplate = isTrue(promptTask.getDraft()) && StringUtils.isNotBlank(promptInfo.getDraft())
                    ? PromptUtils.getDraftTemplate(promptInfo.getDraft())
                    : promptInfo.getTemplate();
            if (StringUtils.isBlank(promptTemplate)) {
                return null;
            }
            ChatPromptContent prompt = InfoUtils.defaultMapper().readValue(promptTemplate, ChatPromptContent.class);
            if (prompt == null || StringUtils.isBlank(prompt.getSystem())) {
                return null;
            }

            Map<String, Object> variables = new HashMap<>();
            if (StringUtils.isNotBlank(promptInfo.getInputs())) {
                Map<String, Object> inputs =
                        InfoUtils.defaultMapper().readValue(promptInfo.getInputs(), new TypeReference<>() {});
                for (Map.Entry<String, Object> input : inputs.entrySet()) {
                    Object value = input.getValue();
                    if (value == null || (value instanceof String strValue && StringUtils.isBlank(strValue))) {
                        continue;
                    }
                    variables.put(input.getKey(), value);
                }
            }
            if (StringUtils.isNotBlank(promptTask.getVariables())) {
                Map<String, Object> predefinedVariables =
                        InfoUtils.defaultMapper().readValue(promptTask.getVariables(), new TypeReference<>() {});
                variables.putAll(predefinedVariables);
            }

            variables.put(CHARACTER_LANG.text(), LangUtils.codeToLabel(lang));
            variables.put(CHARACTER_NICKNAME.text(), StringUtils.defaultString(characterNickname));
            variables.put(CHARACTER_DESCRIPTION.text(), StringUtils.defaultString(characterInfo.getDescription()));
            variables.put(CHARACTER_GENDER.text(), StringUtils.defaultString(characterInfo.getGender()));
            variables.put(CHARACTER_CHAT_STYLE.text(), StringUtils.defaultString(characterInfo.getChatStyle()));
            variables.put(CHARACTER_CHAT_EXAMPLE.text(), StringUtils.defaultString(characterInfo.getChatExample()));
            variables.put(CHARACTER_GREETING.text(), StringUtils.defaultString(characterInfo.getGreeting()));
            variables.put(CHARACTER_PROFILE.text(), StringUtils.defaultString(characterInfo.getProfile()));
            variables.put(USER_PROFILE.text(), StringUtils.defaultString(userProfile));
            variables.put(USER_NICKNAME.text(), StringUtils.defaultString(userNickname));
            variables.put(
                    CHAT_CONTEXT.text(), chatContext == null ? "" : StringUtils.defaultString(chatContext.getAbout()));

            PromptFormat format = PromptFormat.of(promptInfo.getFormat());
            if (promptCompiler != null) {
                return promptCompiler
                        .compile(PromptCompilationRequest.builder()
                                .chatId(chatContext == null ? null : chatContext.getChatId())
                                .characterLang(lang)
                                .channel(PromptChannel.VOICE_LIVE)
                                .systemTemplate(prompt.getSystem())
                                .promptFormat(format)
                                .baseVariables(variables)
                                .asOf(clock.instant())
                                .persistSnapshot(false)
                                .build())
                        .systemMessage()
                        .text();
            }
            String rendered = promptService.apply(prompt.getSystem(), variables, format);
            return PlatformPromptCatalog.channelPrompt(PromptChannel.VOICE_LIVE, lang) + "\n\n" + rendered;
        } catch (Exception ignored) {
            return null;
        }
    }

    private String buildRecentTextChatContext(String chatId, String characterNickname, String userNickname) {
        if (chatMemoryService == null || StringUtils.isBlank(chatId)) {
            return "";
        }
        try {
            List<ChatMessage> messages = chatMemoryService.getMessages(chatId);
            if (messages == null || messages.isEmpty()) {
                return "";
            }
            List<ChatMessage> dialog = messages.stream()
                    .filter(m -> m instanceof UserMessage || m instanceof AiMessage)
                    .toList();
            if (dialog.isEmpty()) {
                return "";
            }
            int from = Math.max(0, dialog.size() - 8);
            StringBuilder sb = new StringBuilder();
            String userLabel = StringUtils.defaultIfBlank(userNickname, "User");
            String charLabel = StringUtils.defaultIfBlank(characterNickname, "Character");
            for (int i = from; i < dialog.size(); i++) {
                ChatMessage msg = dialog.get(i);
                String text;
                String speaker;
                if (msg instanceof UserMessage um) {
                    speaker = userLabel;
                    text = um.hasSingleText() ? um.singleText() : "";
                } else if (msg instanceof AiMessage am) {
                    speaker = charLabel;
                    text = am.text();
                } else {
                    continue;
                }
                if (StringUtils.isBlank(text)) {
                    continue;
                }
                String trimmed = text.trim();
                if (trimmed.length() > 300) {
                    trimmed = trimmed.substring(0, 300) + "...";
                }
                sb.append(speaker).append(": ").append(trimmed).append('\n');
            }
            return sb.toString().trim();
        } catch (RuntimeException ignored) {
            return "";
        }
    }

    private String buildReconnectSeed(String chatId) {
        List<ChatLiveSession> activeOrPrior = liveMapper.findActiveSessionsByChat(chatId);
        if (activeOrPrior.isEmpty()) {
            return "";
        }
        // Only confirmed text segments ever enter reconnect seed — never raw video frames or unconfirmed drafts (L08).
        StringBuilder sb = new StringBuilder();
        for (TranscriptAssembler.SegmentView seg :
                transcriptAssembler.confirmedSegments(activeOrPrior.getFirst().getLiveId())) {
            sb.append('[')
                    .append(seg.direction())
                    .append("] ")
                    .append(seg.text())
                    .append('\n');
        }
        return sb.toString();
    }

    private static void validateRequestedMedia(
            boolean videoInput, boolean screenInput, LiveParams params, LiveBillingMode billingMode) {
        if (videoInput && !params.videoInputAllowed()) {
            throw LiveException.badRequest(
                    "LIVE_VIDEO_DISABLED", "Video input is not enabled on this character backend");
        }
        if (screenInput && !params.screenShareAllowed()) {
            throw LiveException.badRequest(
                    "LIVE_SCREEN_DISABLED", "Screen share is not enabled on this character backend");
        }
        if ((videoInput || screenInput)
                && billingMode == LiveBillingMode.CREATOR_QUOTA
                && params.videoRequiresByokEffective()) {
            throw LiveException.videoRequiresByok("Video and screen sharing require your own Live API Key (BYOK)");
        }
    }

    private static LiveAdmissionResult toAdmissionResult(
            ChatLiveSession session, LiveProviderAdapter.ClientConnectionMaterial material, boolean reused) {
        return new LiveAdmissionResult(
                session.getLiveId(),
                session.getRunId(),
                session.getChatId(),
                session.getGeneration(),
                session.getConnectionGeneration(),
                session.getProvider(),
                session.getModelId(),
                LiveSessionState.valueOf(session.getState()),
                LiveBillingMode.valueOf(session.getBillingMode()),
                session.getReservedSliceSeconds(),
                session.getDeadline() == null ? null : session.getDeadline().toInstant(ZoneOffset.UTC),
                material,
                reused);
    }

    private LocalDateTime utcNow() {
        return LocalDateTime.ofInstant(clock.instant(), ZoneOffset.UTC);
    }

    private static BigDecimal toSeconds(Duration d) {
        Duration safe = d == null || d.isNegative() || d.isZero() ? Duration.ofMinutes(5) : d;
        return BigDecimal.valueOf(safe.toMillis()).divide(BigDecimal.valueOf(1000L), 3, RoundingMode.DOWN);
    }

    /** Conservative CJK + Latin token estimator for the <= 500 token append cap (L06). */
    public static int estimateTokens(String text) {
        if (StringUtils.isEmpty(text)) {
            return 0;
        }
        int cjkChars = 0;
        int otherChars = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c >= 0x4E00 && c <= 0x9FFF) {
                cjkChars++;
            } else {
                otherChars++;
            }
        }
        return cjkChars + (otherChars + 3) / 4;
    }

    private static String canonicalRequest(AdmitLiveRequest r, String modelId) {
        return r.chatId()
                + "|" + r.userId()
                + "|" + r.consentVersion()
                + "|" + modelId
                + "|" + r.audioInput()
                + "|" + r.videoInput()
                + "|" + r.screenInput();
    }

    private static String sha256Hex(String value) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    private record AdmittedDbState(ChatLiveSession session, boolean reused) {}

    private final class SidebandBridgeListener implements LiveProviderAdapter.SidebandEventListener {
        private final String liveId;

        SidebandBridgeListener(String liveId) {
            this.liveId = liveId;
        }

        @Override
        public void onSessionStarted(String providerSessionId, Instant startedAt) {
            ChatLiveSession s = liveMapper.findSession(liveId).orElse(null);
            if (s != null && s.getClaimToken() != null) {
                activateSession(
                        liveId, s.getClaimToken(), providerSessionId, startedAt == null ? clock.instant() : startedAt);
            }
        }

        @Override
        public void onTranscriptDelta(String eventId, String direction, long startMs, long endMs, String deltaText) {
            transcriptAssembler.appendDelta(liveId, eventId, direction, startMs, endMs, deltaText);
            ActiveRuntime runtime = activeRuntimes.get(liveId);
            if (runtime != null && StringUtils.isNotEmpty(deltaText)) {
                boolean isAssistant = "out".equalsIgnoreCase(direction)
                        || "output".equalsIgnoreCase(direction)
                        || "assistant".equalsIgnoreCase(direction)
                        || "model".equalsIgnoreCase(direction);
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("liveId", liveId);
                if (StringUtils.isNotBlank(eventId)) {
                    payload.put("eventId", eventId);
                }
                payload.put("role", isAssistant ? "assistant" : "user");
                payload.put("delta", deltaText);
                payload.put("startMs", startMs);
                payload.put("endMs", endMs);
                publishLiveMetaEvent(runtime, "live.transcript", payload);
            }
        }

        @Override
        public void onUsageUpdated(long providerSeq, BigDecimal totalUsageSeconds) {
            LiveCoordinator.this.onUsageUpdated(liveId, providerSeq, totalUsageSeconds);
        }

        @Override
        public void onDelegationCreated(String delegationId, String goalText, Long startMs, Long endMs) {
            handleDelegationCreated(liveId, delegationId, goalText, startMs, endMs);
        }

        @Override
        public void onSessionClosed(BigDecimal finalUsageSeconds, String reason) {
            onProviderSessionClosed(liveId, finalUsageSeconds, reason);
        }

        @Override
        public void onSidebandDisconnected(String reason) {
            LiveCoordinator.this.onSidebandDisconnected(liveId, reason);
        }
    }
}
