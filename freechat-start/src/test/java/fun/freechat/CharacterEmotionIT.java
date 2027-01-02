package fun.freechat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;

import dev.langchain4j.data.message.UserMessage;
import fun.freechat.api.dto.CharacterBackendDTO;
import fun.freechat.api.dto.CharacterBackendDetailsDTO;
import fun.freechat.model.ChatEmotionState;
import fun.freechat.model.PromptTask;
import fun.freechat.service.character.CharacterService;
import fun.freechat.service.chat.emotion.ChatEmotionService;
import fun.freechat.service.chat.emotion.EmotionGuidanceLang;
import fun.freechat.service.chat.emotion.EmotionGuidanceRenderer;
import fun.freechat.service.chat.emotion.EmotionStateEngine;
import fun.freechat.service.chat.emotion.EmotionTurnContext;
import fun.freechat.service.chat.emotion.EncodeStatus;
import fun.freechat.service.chat.emotion.RoleProfileCatalog;
import fun.freechat.service.chat.emotion.RoleProfileConfig;
import fun.freechat.service.chat.emotion.StateTransitionSnapshot;
import fun.freechat.service.chat.emotion.StimulusDelta;
import fun.freechat.service.prompt.ChatPromptContent;
import fun.freechat.service.prompt.PromptTaskService;
import fun.freechat.util.IdUtils;
import fun.freechat.util.TestAccountUtils;
import fun.freechat.util.TestCharacterUtils;
import fun.freechat.util.TestCommonUtils;
import fun.freechat.util.TestPromptUtils;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.apache.commons.lang3.tuple.Pair;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;

class CharacterEmotionIT extends AbstractIntegrationTest {

    @Autowired
    private ChatEmotionService chatEmotionService;

    @Autowired
    private EmotionStateEngine stateEngine;

    @Autowired
    private EmotionGuidanceRenderer guidanceRenderer;

    @Autowired
    private CharacterService characterService;

    @Autowired
    private PromptTaskService promptTaskService;

    @Autowired
    private fun.freechat.service.chat.ChatMemoryService chatMemoryService;

    @Autowired
    private fun.freechat.service.chat.ChatContextService chatContextService;

    @Autowired
    private fun.freechat.service.chat.harness.RunScopeRepository runScopeRepository;

    @Autowired
    private fun.freechat.service.chat.harness.RunRepository runRepository;

    @Autowired
    private fun.freechat.service.chat.ChatService chatService;

    @Autowired
    private fun.freechat.service.chat.impl.ChatTaskQueueManager queueManager;

    private String ownerId;
    private String ownerToken;
    private String characterUid;
    private String chatPromptTaskId;

    @BeforeEach
    void setUp() {
        Pair<String, String> ownerAndToken =
                TestAccountUtils.createUserAndToken(CharacterEmotionIT.class.getName() + "-" + UUID.randomUUID());
        ownerId = ownerAndToken.getLeft();
        ownerToken = ownerAndToken.getRight();

        Long characterId = TestCharacterUtils.createCharacter(ownerId);
        TestCommonUtils.waitAWhile();
        characterUid = TestCharacterUtils.idToUid(characterId);

        ChatPromptContent promptContent = new ChatPromptContent();
        promptContent.setSystem("You are a close friend.");
        Long promptId = TestPromptUtils.createChatPrompt(ownerId, promptContent);
        String promptUid = TestPromptUtils.idToUid(promptId);
        PromptTask task = new PromptTask()
                .withPromptUid(promptUid)
                .withModelId("[open_ai]gpt-5")
                .withApiKeyValue("sk-test-main-key")
                .withParams("{}")
                .withVariables("{}")
                .withDraft((byte) 0);
        promptTaskService.create(task);
        chatPromptTaskId = task.getTaskId();
    }

    @AfterEach
    void cleanUp() {
        TestCharacterUtils.deleteCharacters(ownerId);
        TestPromptUtils.deletePrompts(ownerId);
        TestAccountUtils.deleteUserAndToken(ownerId);
    }

    @Test
    void should_commit_cas_rollback_and_reset_emotion_state_in_mysql() {
        String chatId = IdUtils.newId();
        String backendId = IdUtils.newId();
        RoleProfileConfig role = RoleProfileCatalog.defaultProfile();

        try {
            // Turn 1: positive stimulus
            StimulusDelta stim1 = new StimulusDelta(
                    0.55, -0.15, 0.45, 0.25, -0.30, 0.40, List.of("warm_positive_cue"), 0.90, EncodeStatus.OK);
            StateTransitionSnapshot snap1 =
                    stateEngine.step(chatId, 1, role, role.baseline(), stim1, 1.0, Instant.now(), null);
            EmotionTurnContext ctx1 = new EmotionTurnContext(
                    chatId,
                    backendId,
                    UserMessage.from("Great news!"),
                    role,
                    EmotionGuidanceLang.EN,
                    snap1,
                    guidanceRenderer.renderPromptGuidance(snap1, EmotionGuidanceLang.EN),
                    guidanceRenderer.renderDisplayExplanation(snap1, EmotionGuidanceLang.EN),
                    guidanceRenderer.summarizeOverallStimulus(stim1, EmotionGuidanceLang.EN),
                    0L,
                    0L,
                    "[dash_scope]decision-model",
                    120);
            var reg1 = stateEngine.applySelfRegulation(role, snap1, false);
            assertThat(chatEmotionService.commitTurn(
                            chatId, backendId, ctx1, reg1.postReplyState(), reg1.catharsisRelief(), 100L, "req-1"))
                    .isTrue();

            ChatEmotionState after1 = chatEmotionService.getState(chatId);
            assertThat(after1).isNotNull();
            assertThat(after1.getGeneration()).isEqualTo(1L);
            assertThat(after1.getVersion()).isEqualTo(1L);
            assertThat(after1.getTurnIndex()).isEqualTo(1);
            assertThat(after1.getLastCommittedMessageId()).isEqualTo(100L);

            // Null chatHistoryId must be rejected (P1-06)
            assertThat(chatEmotionService.commitTurn(
                            chatId, backendId, ctx1, reg1.postReplyState(), reg1.catharsisRelief(), null, "req-null"))
                    .isFalse();

            // Duplicate (chatId, requestId) commit is idempotent and does not re-advance state (P1-06)
            assertThat(chatEmotionService.commitTurn(
                            chatId, backendId, ctx1, reg1.postReplyState(), reg1.catharsisRelief(), 100L, "req-1"))
                    .isTrue();
            assertThat(chatEmotionService.getState(chatId).getVersion()).isEqualTo(1L);

            // Turn 2: harsh friction -> catharsis makes postCortisol < displayCortisol
            StimulusDelta stim2 = new StimulusDelta(
                    -0.65, 0.80, -0.50, 0.55, 0.40, -0.70, List.of("harsh_friction_cue"), 0.95, EncodeStatus.OK);
            StateTransitionSnapshot snap2 = stateEngine.step(
                    chatId, 2, role, reg1.postReplyState(), stim2, 0.5, Instant.now(), snap1.relationalAfter());
            EmotionTurnContext ctx2 = new EmotionTurnContext(
                    chatId,
                    backendId,
                    UserMessage.from("Leave me alone"),
                    role,
                    EmotionGuidanceLang.EN,
                    snap2,
                    guidanceRenderer.renderPromptGuidance(snap2, EmotionGuidanceLang.EN),
                    guidanceRenderer.renderDisplayExplanation(snap2, EmotionGuidanceLang.EN),
                    guidanceRenderer.summarizeOverallStimulus(stim2, EmotionGuidanceLang.EN),
                    1L,
                    1L,
                    "[dash_scope]decision-model",
                    140);
            var reg2 = stateEngine.applySelfRegulation(role, snap2, false);
            assertThat(chatEmotionService.commitTurn(
                            chatId, backendId, ctx2, reg2.postReplyState(), reg2.catharsisRelief(), 200L, "req-2"))
                    .isTrue();

            ChatEmotionState after2 = chatEmotionService.getState(chatId);
            assertThat(after2.getTurnIndex()).isEqualTo(2);
            assertThat(after2.getVersion()).isEqualTo(2L);
            assertThat(after2.getPostCortisol().doubleValue())
                    .isLessThan(after2.getDisplayCortisol().doubleValue());

            // Stale CAS commit (old version=1) must be rejected
            assertThat(chatEmotionService.commitTurn(
                            chatId, backendId, ctx2, reg2.postReplyState(), reg2.catharsisRelief(), 201L, "req-stale"))
                    .isFalse();

            // Rollback Turn 2 (messageId=200 deleted, remaining max=100) -> restores Turn 1 and bumps generation
            chatEmotionService.onHistoryRollback(chatId, List.of(200L), 100L);
            ChatEmotionState rolledBack = chatEmotionService.getState(chatId);
            assertThat(rolledBack.getGeneration()).isEqualTo(2L);
            assertThat(rolledBack.getTurnIndex()).isEqualTo(1);
            assertThat(rolledBack.getLastCommittedMessageId()).isEqualTo(100L);
            assertThat(rolledBack.getDisplayDopamine()).isEqualByComparingTo(after1.getDisplayDopamine());

            // Reset chat -> back to baseline & bumps generation
            chatEmotionService.resetChat(chatId);
            ChatEmotionState afterReset = chatEmotionService.getState(chatId);
            assertThat(afterReset.getGeneration()).isEqualTo(3L);
            assertThat(afterReset.getTurnIndex()).isEqualTo(0);
            assertThat(afterReset.getLastCommittedMessageId()).isNull();
        } finally {
            chatEmotionService.deleteChat(chatId);
            assertThat(chatEmotionService.getState(chatId)).isNull();
        }
    }

    @Test
    void should_save_mask_and_preserve_emotion_backend_config_via_rest_api() {
        CharacterBackendDTO createDto = CharacterBackendDTO.builder()
                .isDefault(true)
                .chatPromptTaskId(chatPromptTaskId)
                .messageWindowSize(50)
                .longTermMemoryWindowSize(5)
                .proactiveChatWaitingTime(0)
                .initQuota(100L)
                .quotaType("messages")
                .enableEmotion(true)
                .emotionPublic(true)
                .emotionModelId("[open_ai]gpt-6-luna")
                .emotionApiKeyValue("sk-secret-emotion-key-987654")
                .emotionParams(
                        "{\"roleProfileId\":\"upbeat_extrovert\",\"protocol\":\"native_decision\",\"timeoutMs\":7000}")
                .build();

        String backendId = testClient
                .post()
                .uri("/api/v3/character/backend/" + characterUid)
                .header(AUTHORIZATION, "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.TEXT_PLAIN)
                .bodyValue(createDto)
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(String.class)
                .returnResult()
                .getResponseBody();
        assertThat(backendId).isNotBlank();

        List<CharacterBackendDetailsDTO> backends = testClient
                .get()
                .uri("/api/v3/character/backends/" + characterUid)
                .header(AUTHORIZATION, "Bearer " + ownerToken)
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(new ParameterizedTypeReference<List<CharacterBackendDetailsDTO>>() {})
                .returnResult()
                .getResponseBody();

        assertThat(backends).isNotEmpty();
        CharacterBackendDetailsDTO details = backends.stream()
                .filter(b -> backendId.equals(b.getBackendId()))
                .findFirst()
                .orElseThrow();

        assertThat(details).isNotNull();
        assertThat(details.getEnableEmotion()).isTrue();
        assertThat(details.getEmotionPublic()).isTrue();
        assertThat(details.getEmotionModelId()).isEqualTo("[open_ai]gpt-6-luna");
        // Returned API key must be masked, never plaintext!
        assertThat(details.getEmotionApiKeyValue()).isNotEqualTo("sk-secret-emotion-key-987654");
        assertThat(details.getEmotionApiKeyValue()).contains("*");

        // Updating another field while sending back the masked key must preserve the stored real key!
        CharacterBackendDTO updateDto = CharacterBackendDTO.builder()
                .isDefault(true)
                .chatPromptTaskId(chatPromptTaskId)
                .enableEmotion(true)
                .emotionPublic(false)
                .emotionModelId("[open_ai]gpt-6-luna")
                .emotionApiKeyValue(details.getEmotionApiKeyValue())
                .emotionParams(details.getEmotionParams())
                .build();

        testClient
                .put()
                .uri("/api/v3/character/backend/" + backendId)
                .header(AUTHORIZATION, "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(updateDto)
                .exchange()
                .expectStatus()
                .isOk();

        assertThat(characterService.getBackend(backendId).getEmotionApiKeyValue())
                .isEqualTo("sk-secret-emotion-key-987654");
        assertThat(characterService.getBackend(backendId).getEmotionPublic()).isEqualTo((byte) 0);

        // P1-01: Shared cache must NEVER store plaintext emotionApiKeyValue
        var cache = fun.freechat.service.util.CacheUtils.longPeriodCache();
        if (cache != null) {
            fun.freechat.model.CharacterBackend cachedEncrypted = cache.get(
                    "CharacterService__backend_enc_v2_" + backendId, fun.freechat.model.CharacterBackend.class);
            if (cachedEncrypted != null) {
                assertThat(cachedEncrypted.getEmotionApiKeyValue()).isNotEqualTo("sk-secret-emotion-key-987654");
            }
        }

        // P0-02 (part 1): On a PUBLIC character, non-owner reader gets 200 OK with management fields redacted!
        Long charId = characterService.getLatestIdByUid(characterUid);
        testClient
                .get()
                .uri("/api/v3/character/details/" + charId)
                .header(AUTHORIZATION, "Bearer " + ownerToken)
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus()
                .isOk();

        Pair<String, String> otherUser =
                TestAccountUtils.createUserAndToken(CharacterEmotionIT.class.getName() + "-other-" + UUID.randomUUID());
        TestCommonUtils.waitAWhile();
        try {
            fun.freechat.api.dto.CharacterDetailsDTO publicDetails = testClient
                    .get()
                    .uri("/api/v3/character/details/" + charId)
                    .header(AUTHORIZATION, "Bearer " + otherUser.getRight())
                    .accept(MediaType.APPLICATION_JSON)
                    .exchange()
                    .expectStatus()
                    .isOk()
                    .expectBody(fun.freechat.api.dto.CharacterDetailsDTO.class)
                    .returnResult()
                    .getResponseBody();
            assertThat(publicDetails).isNotNull();
            assertThat(publicDetails.getBackends()).isNotEmpty();
            CharacterBackendDetailsDTO publicBackend = publicDetails.getBackends().stream()
                    .filter(b -> backendId.equals(b.getBackendId()))
                    .findFirst()
                    .orElseThrow();
            assertThat(publicBackend.getEmotionModelId()).isNull();
            assertThat(publicBackend.getEmotionApiKeyName()).isNull();
            assertThat(publicBackend.getEmotionApiKeyValue()).isNull();
            assertThat(publicBackend.getEmotionParams()).isNull();

            // P0-02 (part 2): Switch character to PRIVATE, warm cache as owner, then verify non-owner gets 404!
            characterService.update(Pair.of(
                    new fun.freechat.model.CharacterInfo()
                            .withCharacterId(charId)
                            .withUserId(ownerId)
                            .withVisibility("private"),
                    null));
            testClient
                    .get()
                    .uri("/api/v3/character/details/" + charId)
                    .header(AUTHORIZATION, "Bearer " + ownerToken)
                    .accept(MediaType.APPLICATION_JSON)
                    .exchange()
                    .expectStatus()
                    .isOk();
            testClient
                    .get()
                    .uri("/api/v3/character/details/" + charId)
                    .header(AUTHORIZATION, "Bearer " + otherUser.getRight())
                    .accept(MediaType.APPLICATION_JSON)
                    .exchange()
                    .expectStatus()
                    .isNotFound();
        } finally {
            TestAccountUtils.deleteUserAndToken(otherUser.getLeft());
        }
    }

    @Test
    void testLastInsertedAiMessageIdAndPointLookupEndpoint() {
        // Create a backend & chat context owned by ownerId
        CharacterBackendDTO createDto = CharacterBackendDTO.builder()
                .isDefault(true)
                .chatPromptTaskId(chatPromptTaskId)
                .enableEmotion(true)
                .emotionPublic(true)
                .emotionModelId("[open_ai]gpt-6-luna")
                .build();
        String backendId = testClient
                .post()
                .uri("/api/v3/character/backend/" + characterUid)
                .header(AUTHORIZATION, "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(createDto)
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(String.class)
                .returnResult()
                .getResponseBody();
        assertThat(backendId).isNotBlank();

        CharacterBackendDTO createDto2 = CharacterBackendDTO.builder()
                .isDefault(false)
                .chatPromptTaskId(chatPromptTaskId)
                .enableEmotion(false)
                .build();
        String backendId2 = testClient
                .post()
                .uri("/api/v3/character/backend/" + characterUid)
                .header(AUTHORIZATION, "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(createDto2)
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody(String.class)
                .returnResult()
                .getResponseBody();
        assertThat(backendId2).isNotBlank().isNotEqualTo(backendId);

        fun.freechat.model.ChatContext ctx1 = chatContextService.create(
                new fun.freechat.model.ChatContext().withUserId(ownerId).withBackendId(backendId));
        fun.freechat.model.ChatContext ctx2 = chatContextService.create(
                new fun.freechat.model.ChatContext().withUserId(ownerId).withBackendId(backendId2));
        String chatId1 = ctx1.getChatId();
        String chatId2 = ctx2.getChatId();
        assertThat(chatId2).isNotEqualTo(chatId1);

        try {
            // 1. Insert first AI message and verify watermark blocks returning older duplicate text
            Long firstId = chatMemoryService.addAiMessage(
                    chatId1, dev.langchain4j.data.message.AiMessage.from("duplicate reply"), null);
            assertThat(firstId).isNotNull();
            assertThat(chatMemoryService.lastInsertedAiMessageId(chatId1, firstId))
                    .isNull();

            // 2. Insert second AI message with identical text and verify exact new ID is returned
            Long secondId = chatMemoryService.addAiMessage(
                    chatId1, dev.langchain4j.data.message.AiMessage.from("duplicate reply"), null);
            assertThat(secondId).isNotNull().isGreaterThan(firstId);
            assertThat(chatMemoryService.lastInsertedAiMessageId(chatId1, firstId))
                    .isEqualTo(secondId);

            // 3. Point-lookup endpoint returns message.messageId == secondId with exact content
            fun.freechat.api.dto.ChatMessageRecordDTO record = testClient
                    .get()
                    .uri("/api/v3/chat/message/" + chatId1 + "/" + secondId)
                    .header(AUTHORIZATION, "Bearer " + ownerToken)
                    .accept(MediaType.APPLICATION_JSON)
                    .exchange()
                    .expectStatus()
                    .isOk()
                    .expectBody(fun.freechat.api.dto.ChatMessageRecordDTO.class)
                    .returnResult()
                    .getResponseBody();
            assertThat(record).isNotNull();
            assertThat(record.getMessage()).isNotNull();
            assertThat(record.getMessage().getMessageId()).isEqualTo(secondId);
            assertThat(record.getMessage().getContents()).isNotEmpty();
            assertThat(record.getMessage().getContents().getFirst().getContent())
                    .isEqualTo("duplicate reply");

            // 4. Cross-chat point-lookup must return 404 (no cross-chat IDOR)
            testClient
                    .get()
                    .uri("/api/v3/chat/message/" + chatId2 + "/" + secondId)
                    .header(AUTHORIZATION, "Bearer " + ownerToken)
                    .accept(MediaType.APPLICATION_JSON)
                    .exchange()
                    .expectStatus()
                    .isNotFound();

            // 4b. Tool call & tool result messages hidden in /messages must also return 404 on point-lookup,
            // while a USER message remains visible (exact parity with /messages).
            var userTrigger = UserMessage.from("trigger tool");
            var toolReq = dev.langchain4j.agent.tool.ToolExecutionRequest.builder()
                    .id("call-hidden-1")
                    .name("lookup")
                    .arguments("{}")
                    .build();
            var toolCallAi = dev.langchain4j.data.message.AiMessage.from(toolReq);
            var toolResult =
                    dev.langchain4j.data.message.ToolExecutionResultMessage.from(toolReq, "secret tool output");
            chatMemoryService.updateMessages(chatId1, List.of(userTrigger));
            chatMemoryService.updateMessages(chatId1, List.of(userTrigger, toolCallAi));
            chatMemoryService.updateMessages(chatId1, List.of(userTrigger, toolCallAi, toolResult));
            List<fun.freechat.service.chat.ChatMessageRecord> allRecords =
                    chatMemoryService.listAllChatMessages(chatId1);
            Long userTriggerId = allRecords.stream()
                    .filter(r -> r.getMessage().type() == dev.langchain4j.data.message.ChatMessageType.USER)
                    .map(fun.freechat.service.chat.ChatMessageRecord::getId)
                    .findFirst()
                    .orElseThrow();
            Long toolCallId = allRecords.stream()
                    .filter(r -> r.getMessage() instanceof dev.langchain4j.data.message.AiMessage ai
                            && ai.hasToolExecutionRequests())
                    .map(fun.freechat.service.chat.ChatMessageRecord::getId)
                    .findFirst()
                    .orElseThrow();
            Long toolResultId = allRecords.stream()
                    .filter(r ->
                            r.getMessage().type() == dev.langchain4j.data.message.ChatMessageType.TOOL_EXECUTION_RESULT)
                    .map(fun.freechat.service.chat.ChatMessageRecord::getId)
                    .findFirst()
                    .orElseThrow();
            testClient
                    .get()
                    .uri("/api/v3/chat/message/" + chatId1 + "/" + userTriggerId)
                    .header(AUTHORIZATION, "Bearer " + ownerToken)
                    .accept(MediaType.APPLICATION_JSON)
                    .exchange()
                    .expectStatus()
                    .isOk();
            testClient
                    .get()
                    .uri("/api/v3/chat/message/" + chatId1 + "/" + toolCallId)
                    .header(AUTHORIZATION, "Bearer " + ownerToken)
                    .accept(MediaType.APPLICATION_JSON)
                    .exchange()
                    .expectStatus()
                    .isNotFound();
            testClient
                    .get()
                    .uri("/api/v3/chat/message/" + chatId1 + "/" + toolResultId)
                    .header(AUTHORIZATION, "Bearer " + ownerToken)
                    .accept(MediaType.APPLICATION_JSON)
                    .exchange()
                    .expectStatus()
                    .isNotFound();

            // 5. After rollback of toolResult, toolCall, userTrigger, and secondId, lastInsertedAiMessageId is cleared
            // and point-lookup returns 404
            chatMemoryService.rollback(chatId1, 4);
            assertThat(chatMemoryService.lastInsertedAiMessageId(chatId1, 0L)).isNull();
            testClient
                    .get()
                    .uri("/api/v3/chat/message/" + chatId1 + "/" + secondId)
                    .header(AUTHORIZATION, "Bearer " + ownerToken)
                    .accept(MediaType.APPLICATION_JSON)
                    .exchange()
                    .expectStatus()
                    .isNotFound();

            // 6. Queue-entry fence: hold coordination lock so run queues at generation 1,
            // advance generation to 2 before worker enters, then verify clean run.cancelled with 0 messages written.
            runScopeRepository.ensureActive(chatId2, ownerId, characterUid);
            var lock = queueManager.coordinationLock(chatId2);
            List<fun.freechat.service.chat.ChatRunEvent> fenceEvents =
                    new java.util.concurrent.CopyOnWriteArrayList<>();
            fun.freechat.service.chat.ChatRunHandle handle;
            lock.lock();
            try {
                handle = chatService.startRun(
                        chatId2, UserMessage.from("should be cancelled before start"), null, fenceEvents::add);
                runScopeRepository.advanceGeneration(
                        chatId2, fun.freechat.service.chat.harness.RunScopeRepository.STATUS_ACTIVE);
            } finally {
                lock.unlock();
            }
            handle.eventsDelivered().get(10, java.util.concurrent.TimeUnit.SECONDS);
            assertThat(fenceEvents).anyMatch(e -> "run.cancelled".equals(e.event()));
            assertThat(fenceEvents).noneMatch(e -> "run.failed".equals(e.event()));
            assertThat(fenceEvents).noneMatch(e -> "run.completed".equals(e.event()));
            assertThat(chatMemoryService.listAllChatMessages(chatId2)).isEmpty();

            // 7. RunRepository.isLeaseActive checks lease identity (claimToken/claimEpoch) AND expiration even when
            // scope generation, activeRunId, and RUNNING state remain unchanged!
            var admitted = runRepository.admit(new fun.freechat.service.chat.harness.RunRepository.AdmitRequest(
                    chatId2,
                    ownerId,
                    characterUid,
                    backendId2,
                    fun.freechat.service.chat.harness.DriverKind.FOREGROUND,
                    null,
                    "lease-expiry-check-" + UUID.randomUUID(),
                    "hash-1",
                    null,
                    null,
                    null,
                    null,
                    java.time.Duration.ofSeconds(30),
                    "{}",
                    "{}"));
            var claimed = runRepository.claim(
                    admitted.run().getRunId(), java.time.Duration.ofMillis(250), "running", null, null, null, null);
            assertThat(claimed).isPresent();
            var lease = claimed.get().lease();
            assertThat(runRepository.isLeaseActive(lease)).isTrue();
            var wrongTokenLease = new fun.freechat.service.chat.harness.RunLease(
                    lease.runId(),
                    lease.chatId(),
                    lease.generation(),
                    lease.targetVersion(),
                    "wrong-token",
                    lease.claimEpoch(),
                    lease.leaseUntil(),
                    lease.deadline());
            assertThat(runRepository.isLeaseActive(wrongTokenLease)).isFalse();
            var wrongEpochLease = new fun.freechat.service.chat.harness.RunLease(
                    lease.runId(),
                    lease.chatId(),
                    lease.generation(),
                    lease.targetVersion(),
                    lease.claimToken(),
                    lease.claimEpoch() + 1,
                    lease.leaseUntil(),
                    lease.deadline());
            assertThat(runRepository.isLeaseActive(wrongEpochLease)).isFalse();
            Thread.sleep(400);
            // Scope generation, activeRunId, and RUNNING state are unchanged, yet expired lease MUST fail check!
            assertThat(runRepository.find(lease.runId()).orElseThrow().getState())
                    .isEqualTo("RUNNING");
            assertThat(runRepository.isLeaseActive(lease)).isFalse();
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            chatContextService.delete(chatId1);
            chatContextService.delete(chatId2);
        }
    }
}
