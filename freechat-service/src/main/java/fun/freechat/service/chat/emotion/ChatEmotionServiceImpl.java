package fun.freechat.service.chat.emotion;

import static org.mybatis.dynamic.sql.SqlBuilder.isEqualTo;
import static org.mybatis.dynamic.sql.SqlBuilder.isGreaterThan;
import static org.mybatis.dynamic.sql.SqlBuilder.isIn;
import static org.mybatis.dynamic.sql.SqlBuilder.isLessThan;
import static org.mybatis.dynamic.sql.SqlBuilder.isLessThanOrEqualTo;

import fun.freechat.mapper.ChatEmotionHistoryDynamicSqlSupport;
import fun.freechat.mapper.ChatEmotionHistoryMapper;
import fun.freechat.mapper.ChatEmotionStateDynamicSqlSupport;
import fun.freechat.mapper.ChatEmotionStateMapper;
import fun.freechat.model.ChatEmotionHistory;
import fun.freechat.model.ChatEmotionState;
import fun.freechat.service.util.InfoUtils;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;

@Service
@Slf4j
public class ChatEmotionServiceImpl implements ChatEmotionService {

    private static final TypeReference<Map<String, Double>> DOUBLE_MAP_TYPE = new TypeReference<>() {};

    private final ChatEmotionStateMapper stateMapper;
    private final ChatEmotionHistoryMapper historyMapper;
    private final EmotionProperties properties;
    private final EmotionGuidanceRenderer renderer;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private fun.freechat.mapper.CharacterBackendMapper characterBackendMapper;

    public ChatEmotionServiceImpl(
            ChatEmotionStateMapper stateMapper,
            ChatEmotionHistoryMapper historyMapper,
            EmotionProperties properties,
            EmotionGuidanceRenderer renderer) {
        this.stateMapper = stateMapper;
        this.historyMapper = historyMapper;
        this.properties = properties;
        this.renderer = renderer;
    }

    @Override
    public ChatEmotionState getState(String chatId) {
        if (StringUtils.isBlank(chatId)) {
            return null;
        }
        return stateMapper.selectByPrimaryKey(chatId).orElse(null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean commitTurn(
            String chatId,
            String backendId,
            EmotionTurnContext turnContext,
            EmotionVector postReplyState,
            double catharsisRelief,
            Long chatHistoryId,
            String requestId) {
        if (StringUtils.isBlank(chatId)
                || turnContext == null
                || turnContext.snapshot() == null
                || chatHistoryId == null) {
            return false;
        }
        // P1-06: Stable per-turn idempotency via (chatId, requestId) prevents duplicate advancement across retries.
        if (StringUtils.isNotBlank(requestId)) {
            long dupCount =
                    historyMapper.count(c -> c.where(ChatEmotionHistoryDynamicSqlSupport.chatId, isEqualTo(chatId))
                            .and(ChatEmotionHistoryDynamicSqlSupport.requestId, isEqualTo(requestId)));
            if (dupCount > 0L) {
                log.debug("Skipping duplicate emotion commit for chat {} requestId {}", chatId, requestId);
                return true;
            }
        }
        StateTransitionSnapshot snap = turnContext.snapshot();
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        LocalDateTime turnAt = LocalDateTime.ofInstant(snap.timestampUtc(), ZoneOffset.UTC);

        ChatEmotionState existing = stateMapper.selectByPrimaryKey(chatId).orElse(null);
        long nextGeneration;
        long nextVersion;
        if (existing == null) {
            if (turnContext.expectedGeneration() != 0L) {
                log.debug("Skipping stale emotion commit for deleted/reset chat {}", chatId);
                return false;
            }
            nextGeneration = 1L;
            nextVersion = 1L;
            ChatEmotionState row = buildStateRow(
                    chatId,
                    backendId,
                    turnContext,
                    postReplyState,
                    chatHistoryId,
                    requestId,
                    nextGeneration,
                    nextVersion,
                    turnAt,
                    now,
                    now);
            stateMapper.insert(row);
        } else {
            long currentGen = existing.getGeneration() != null ? existing.getGeneration() : 1L;
            long currentVer = existing.getVersion() != null ? existing.getVersion() : 0L;
            if (currentGen != turnContext.expectedGeneration() || currentVer != turnContext.expectedVersion()) {
                log.info(
                        "Skipping stale emotion commit for chat {} (expected gen/ver={}/{}, actual={}/{})",
                        chatId,
                        turnContext.expectedGeneration(),
                        turnContext.expectedVersion(),
                        currentGen,
                        currentVer);
                return false;
            }
            nextGeneration = currentGen;
            nextVersion = currentVer + 1L;
            ChatEmotionState updated = buildStateRow(
                    chatId,
                    backendId,
                    turnContext,
                    postReplyState,
                    chatHistoryId,
                    requestId,
                    nextGeneration,
                    nextVersion,
                    turnAt,
                    existing.getGmtCreate(),
                    now);
            int rows = stateMapper.update(c -> c.set(ChatEmotionStateDynamicSqlSupport.backendId)
                    .equalTo(updated.getBackendId())
                    .set(ChatEmotionStateDynamicSqlSupport.roleProfileId)
                    .equalTo(updated.getRoleProfileId())
                    .set(ChatEmotionStateDynamicSqlSupport.version)
                    .equalTo(nextVersion)
                    .set(ChatEmotionStateDynamicSqlSupport.turnIndex)
                    .equalTo(updated.getTurnIndex())
                    .set(ChatEmotionStateDynamicSqlSupport.lastCommittedMessageId)
                    .equalTo(updated.getLastCommittedMessageId())
                    .set(ChatEmotionStateDynamicSqlSupport.lastRequestId)
                    .equalTo(updated.getLastRequestId())
                    .set(ChatEmotionStateDynamicSqlSupport.lastTurnAt)
                    .equalTo(updated.getLastTurnAt())
                    .set(ChatEmotionStateDynamicSqlSupport.postDopamine)
                    .equalTo(updated.getPostDopamine())
                    .set(ChatEmotionStateDynamicSqlSupport.postCortisol)
                    .equalTo(updated.getPostCortisol())
                    .set(ChatEmotionStateDynamicSqlSupport.postOxytocin)
                    .equalTo(updated.getPostOxytocin())
                    .set(ChatEmotionStateDynamicSqlSupport.postArousal)
                    .equalTo(updated.getPostArousal())
                    .set(ChatEmotionStateDynamicSqlSupport.postAttachmentGap)
                    .equalTo(updated.getPostAttachmentGap())
                    .set(ChatEmotionStateDynamicSqlSupport.postSelfWorth)
                    .equalTo(updated.getPostSelfWorth())
                    .set(ChatEmotionStateDynamicSqlSupport.displayDopamine)
                    .equalTo(updated.getDisplayDopamine())
                    .set(ChatEmotionStateDynamicSqlSupport.displayCortisol)
                    .equalTo(updated.getDisplayCortisol())
                    .set(ChatEmotionStateDynamicSqlSupport.displayOxytocin)
                    .equalTo(updated.getDisplayOxytocin())
                    .set(ChatEmotionStateDynamicSqlSupport.displayArousal)
                    .equalTo(updated.getDisplayArousal())
                    .set(ChatEmotionStateDynamicSqlSupport.displayAttachmentGap)
                    .equalTo(updated.getDisplayAttachmentGap())
                    .set(ChatEmotionStateDynamicSqlSupport.displaySelfWorth)
                    .equalTo(updated.getDisplaySelfWorth())
                    .set(ChatEmotionStateDynamicSqlSupport.bondIntimacy)
                    .equalTo(updated.getBondIntimacy())
                    .set(ChatEmotionStateDynamicSqlSupport.guardedness)
                    .equalTo(updated.getGuardedness())
                    .set(ChatEmotionStateDynamicSqlSupport.romanticPull)
                    .equalTo(updated.getRomanticPull())
                    .set(ChatEmotionStateDynamicSqlSupport.primaryImbalanceKey)
                    .equalTo(updated.getPrimaryImbalanceKey())
                    .set(ChatEmotionStateDynamicSqlSupport.tensionEnergy)
                    .equalTo(updated.getTensionEnergy())
                    .set(ChatEmotionStateDynamicSqlSupport.activeDriveCode)
                    .equalTo(updated.getActiveDriveCode())
                    .set(ChatEmotionStateDynamicSqlSupport.boundaryGuardLevel)
                    .equalTo(updated.getBoundaryGuardLevel())
                    .set(ChatEmotionStateDynamicSqlSupport.guidanceLang)
                    .equalTo(updated.getGuidanceLang())
                    .set(ChatEmotionStateDynamicSqlSupport.lastEncodeStatus)
                    .equalTo(updated.getLastEncodeStatus())
                    .set(ChatEmotionStateDynamicSqlSupport.safetyIntercepted)
                    .equalTo(updated.getSafetyIntercepted())
                    .set(ChatEmotionStateDynamicSqlSupport.interceptReason)
                    .equalTo(updated.getInterceptReason())
                    .set(ChatEmotionStateDynamicSqlSupport.displayExplanation)
                    .equalTo(updated.getDisplayExplanation())
                    .set(ChatEmotionStateDynamicSqlSupport.stimulusInterpretation)
                    .equalTo(updated.getStimulusInterpretation())
                    .set(ChatEmotionStateDynamicSqlSupport.gmtModified)
                    .equalTo(now)
                    .where(ChatEmotionStateDynamicSqlSupport.chatId, isEqualTo(chatId))
                    .and(ChatEmotionStateDynamicSqlSupport.generation, isEqualTo(currentGen))
                    .and(ChatEmotionStateDynamicSqlSupport.version, isEqualTo(currentVer)));
            if (rows == 0) {
                log.info("CAS conflict on emotion state update for chat {}; skipping commit", chatId);
                return false;
            }
        }

        ChatEmotionHistory historyRow = buildHistoryRow(
                chatId,
                nextGeneration,
                turnContext,
                postReplyState,
                catharsisRelief,
                chatHistoryId,
                requestId,
                turnAt,
                now);
        historyMapper.insertSelective(historyRow);
        trimHistoryIfNeeded(chatId);
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void onHistoryRollback(String chatId, List<Long> deletedHistoryIds, Long remainingMaxHistoryId) {
        if (StringUtils.isBlank(chatId)) {
            return;
        }
        ChatEmotionState state = stateMapper.selectByPrimaryKey(chatId).orElse(null);
        if (state == null) {
            return;
        }
        if (deletedHistoryIds != null && !deletedHistoryIds.isEmpty()) {
            historyMapper.update(c -> c.set(ChatEmotionHistoryDynamicSqlSupport.active)
                    .equalTo((byte) 0)
                    .where(ChatEmotionHistoryDynamicSqlSupport.chatId, isEqualTo(chatId))
                    .and(ChatEmotionHistoryDynamicSqlSupport.chatHistoryId, isIn(deletedHistoryIds)));
        }
        if (remainingMaxHistoryId != null) {
            historyMapper.update(c -> c.set(ChatEmotionHistoryDynamicSqlSupport.active)
                    .equalTo((byte) 0)
                    .where(ChatEmotionHistoryDynamicSqlSupport.chatId, isEqualTo(chatId))
                    .and(ChatEmotionHistoryDynamicSqlSupport.active, isEqualTo((byte) 1))
                    .and(ChatEmotionHistoryDynamicSqlSupport.chatHistoryId, isGreaterThan(remainingMaxHistoryId)));
        } else {
            historyMapper.update(c -> c.set(ChatEmotionHistoryDynamicSqlSupport.active)
                    .equalTo((byte) 0)
                    .where(ChatEmotionHistoryDynamicSqlSupport.chatId, isEqualTo(chatId))
                    .and(ChatEmotionHistoryDynamicSqlSupport.active, isEqualTo((byte) 1)));
        }

        long currentGen = state.getGeneration() != null ? state.getGeneration() : 1L;
        long nextGen = currentGen + 1L;
        long nextVer = (state.getVersion() != null ? state.getVersion() : 0L) + 1L;
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

        ChatEmotionHistory latestValid = null;
        if (remainingMaxHistoryId != null) {
            // P1-06: Only recover from active history rows bound to a confirmed chat_history_id <=
            // remainingMaxHistoryId.
            latestValid = historyMapper
                    .select(c -> c.where(ChatEmotionHistoryDynamicSqlSupport.chatId, isEqualTo(chatId))
                            .and(ChatEmotionHistoryDynamicSqlSupport.active, isEqualTo((byte) 1))
                            .and(
                                    ChatEmotionHistoryDynamicSqlSupport.chatHistoryId,
                                    isLessThanOrEqualTo(remainingMaxHistoryId))
                            .orderBy(ChatEmotionHistoryDynamicSqlSupport.id.descending())
                            .limit(1))
                    .stream()
                    .findFirst()
                    .orElse(null);
        }

        if (latestValid != null) {
            restoreStateFromHistory(state, latestValid, nextGen, nextVer, now);
        } else {
            resetStateRowToBaseline(state, nextGen, nextVer, now);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetChat(String chatId) {
        resetChat(chatId, null, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetChat(String chatId, String backendId, String roleProfileId) {
        if (StringUtils.isBlank(chatId)) {
            return;
        }
        ChatEmotionState state = stateMapper.selectByPrimaryKey(chatId).orElse(null);
        String resolvedSentinelBackendId = null;
        String resolvedRoleProfileId = roleProfileId;
        if (state == null && StringUtils.isNotBlank(backendId)) {
            if (characterBackendMapper != null) {
                fun.freechat.model.CharacterBackend backend =
                        characterBackendMapper.selectByPrimaryKey(backendId).orElse(null);
                if (backend != null && fun.freechat.util.ByteUtils.isTrue(backend.getEnableEmotion())) {
                    resolvedSentinelBackendId = backend.getBackendId();
                    if (StringUtils.isBlank(resolvedRoleProfileId)) {
                        resolvedRoleProfileId = EmotionParams.fromJson(
                                        backend.getEmotionParams(), InfoUtils.defaultMapper())
                                .effectiveRoleProfileId();
                    }
                }
            } else {
                resolvedSentinelBackendId = backendId;
            }
        }
        if (state == null && StringUtils.isBlank(resolvedSentinelBackendId)) {
            // Chat has no emotion state and emotion is not enabled: zero writes to emotion tables.
            return;
        }
        historyMapper.update(c -> c.set(ChatEmotionHistoryDynamicSqlSupport.active)
                .equalTo((byte) 0)
                .where(ChatEmotionHistoryDynamicSqlSupport.chatId, isEqualTo(chatId))
                .and(ChatEmotionHistoryDynamicSqlSupport.active, isEqualTo((byte) 1)));

        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        if (state == null) {
            // P1-05: Insert a generation=1 baseline sentinel when resetting an emotion-enabled chat
            // before its first turn commits, blocking late turn-1 callbacks expecting generation=0.
            RoleProfileConfig role = RoleProfileCatalog.resolve(resolvedRoleProfileId);
            EmotionVector base = role.baseline();
            RelationalLedgerVector rel = role.initialRelational();
            ChatEmotionState sentinel = new ChatEmotionState()
                    .withChatId(chatId)
                    .withBackendId(resolvedSentinelBackendId)
                    .withRoleProfileId(role.roleId())
                    .withGeneration(1L)
                    .withVersion(1L)
                    .withTurnIndex(0)
                    .withPostDopamine(bd(base.dopamine()))
                    .withPostCortisol(bd(base.cortisol()))
                    .withPostOxytocin(bd(base.oxytocin()))
                    .withPostArousal(bd(base.arousal()))
                    .withPostAttachmentGap(bd(base.attachmentGap()))
                    .withPostSelfWorth(bd(base.selfWorth()))
                    .withDisplayDopamine(bd(base.dopamine()))
                    .withDisplayCortisol(bd(base.cortisol()))
                    .withDisplayOxytocin(bd(base.oxytocin()))
                    .withDisplayArousal(bd(base.arousal()))
                    .withDisplayAttachmentGap(bd(base.attachmentGap()))
                    .withDisplaySelfWorth(bd(base.selfWorth()))
                    .withBondIntimacy(bd(rel.bondIntimacy()))
                    .withGuardedness(bd(rel.guardedness()))
                    .withRomanticPull(bd(rel.romanticPull()))
                    .withPrimaryImbalanceKey(HormoneKey.DOPAMINE.code())
                    .withTensionEnergy(bd(0.0))
                    .withActiveDriveCode(DriveCode.BASELINE_EASY.name())
                    .withBoundaryGuardLevel(BoundaryGuardLevel.OPEN.name())
                    .withGuidanceLang(EmotionGuidanceLang.EN.code())
                    .withLastEncodeStatus(EncodeStatus.OK.name())
                    .withSafetyIntercepted((byte) 0)
                    .withGmtCreate(now)
                    .withGmtModified(now);
            stateMapper.insert(sentinel);
            return;
        }
        long nextGen = (state.getGeneration() != null ? state.getGeneration() : 1L) + 1L;
        long nextVer = (state.getVersion() != null ? state.getVersion() : 0L) + 1L;
        resetStateRowToBaseline(state, nextGen, nextVer, now);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteChat(String chatId) {
        if (StringUtils.isBlank(chatId)) {
            return;
        }
        historyMapper.delete(c -> c.where(ChatEmotionHistoryDynamicSqlSupport.chatId, isEqualTo(chatId)));
        stateMapper.deleteByPrimaryKey(chatId);
    }

    @Override
    @Scheduled(cron = "0 30 3 * * ?")
    public int cleanupExpiredHistory() {
        int days = properties != null ? Math.max(1, properties.getHistoryRetentionDays()) : 30;
        LocalDateTime cutoff = LocalDateTime.now(ZoneOffset.UTC).minusDays(days);
        int batchSize = 500;
        int totalDeleted = 0;
        // P2-5: Preserve the latest active rollback anchor row per chat_id, and delete expired rows in batches.
        List<ChatEmotionHistory> expired =
                historyMapper.select(c -> c.where(ChatEmotionHistoryDynamicSqlSupport.gmtCreate, isLessThan(cutoff))
                        .orderBy(ChatEmotionHistoryDynamicSqlSupport.id)
                        .limit(batchSize));
        while (!expired.isEmpty()) {
            java.util.Map<String, Long> latestActiveAnchorByChat = new java.util.HashMap<>();
            List<Long> deletableIds = new java.util.ArrayList<>(expired.size());
            for (ChatEmotionHistory row : expired) {
                Long anchorId = latestActiveAnchorByChat.computeIfAbsent(
                        row.getChatId(),
                        cid -> historyMapper
                                .select(q -> q.where(ChatEmotionHistoryDynamicSqlSupport.chatId, isEqualTo(cid))
                                        .and(ChatEmotionHistoryDynamicSqlSupport.active, isEqualTo((byte) 1))
                                        .orderBy(ChatEmotionHistoryDynamicSqlSupport.id.descending())
                                        .limit(1))
                                .stream()
                                .map(ChatEmotionHistory::getId)
                                .findFirst()
                                .orElse(-1L));
                if (!java.util.Objects.equals(row.getId(), anchorId)) {
                    deletableIds.add(row.getId());
                }
            }
            if (deletableIds.isEmpty()) {
                break;
            }
            int deleted =
                    historyMapper.delete(c -> c.where(ChatEmotionHistoryDynamicSqlSupport.id, isIn(deletableIds)));
            totalDeleted += deleted;
            if (deleted == 0 || expired.size() < batchSize) {
                break;
            }
            Long lastScannedId = expired.get(expired.size() - 1).getId();
            expired =
                    historyMapper.select(c -> c.where(ChatEmotionHistoryDynamicSqlSupport.gmtCreate, isLessThan(cutoff))
                            .and(ChatEmotionHistoryDynamicSqlSupport.id, isGreaterThan(lastScannedId))
                            .orderBy(ChatEmotionHistoryDynamicSqlSupport.id)
                            .limit(batchSize));
        }
        if (totalDeleted > 0) {
            log.info("Cleaned up {} expired chat_emotion_history rows older than {} days", totalDeleted, days);
        }
        return totalDeleted;
    }

    private void restoreStateFromHistory(
            ChatEmotionState state, ChatEmotionHistory history, long nextGen, long nextVer, LocalDateTime now) {
        RoleProfileConfig role = RoleProfileCatalog.resolve(history.getRoleProfileId());
        EmotionVector post = parseEmotionVector(history.getStatePostReplyJson(), role.baseline());
        EmotionVector display = parseEmotionVector(history.getStateAfterJson(), post);
        RelationalLedgerVector rel = parseRelationalVector(history.getRelationalAfterJson(), role.initialRelational());

        state.withGeneration(nextGen)
                .withVersion(nextVer)
                .withRoleProfileId(role.roleId())
                .withTurnIndex(history.getTurnIndex() != null ? history.getTurnIndex() : 0)
                .withLastCommittedMessageId(history.getChatHistoryId())
                .withLastRequestId(history.getRequestId())
                .withLastTurnAt(history.getTurnAt())
                .withPostDopamine(bd(post.dopamine()))
                .withPostCortisol(bd(post.cortisol()))
                .withPostOxytocin(bd(post.oxytocin()))
                .withPostArousal(bd(post.arousal()))
                .withPostAttachmentGap(bd(post.attachmentGap()))
                .withPostSelfWorth(bd(post.selfWorth()))
                .withDisplayDopamine(bd(display.dopamine()))
                .withDisplayCortisol(bd(display.cortisol()))
                .withDisplayOxytocin(bd(display.oxytocin()))
                .withDisplayArousal(bd(display.arousal()))
                .withDisplayAttachmentGap(bd(display.attachmentGap()))
                .withDisplaySelfWorth(bd(display.selfWorth()))
                .withBondIntimacy(bd(rel.bondIntimacy()))
                .withGuardedness(bd(rel.guardedness()))
                .withRomanticPull(bd(rel.romanticPull()))
                .withPrimaryImbalanceKey(history.getPrimaryImbalanceKey())
                .withTensionEnergy(history.getTensionEnergy())
                .withActiveDriveCode(history.getActiveDriveCode())
                .withBoundaryGuardLevel(history.getBoundaryGuardLevel())
                .withGuidanceLang(history.getGuidanceLang())
                .withDisplayExplanation(history.getDisplayExplanation())
                .withStimulusInterpretation(history.getStimulusInterpretation())
                .withLastEncodeStatus(history.getEncodeStatus())
                .withSafetyIntercepted(history.getSafetyIntercepted())
                .withInterceptReason(history.getInterceptReason())
                .withGmtModified(now);
        stateMapper.updateByPrimaryKey(state);
    }

    private void resetStateRowToBaseline(ChatEmotionState state, long nextGen, long nextVer, LocalDateTime now) {
        RoleProfileConfig role = RoleProfileCatalog.resolve(state.getRoleProfileId());
        EmotionVector base = role.baseline();
        RelationalLedgerVector rel = role.initialRelational();
        EmotionGuidanceLang lang = EmotionGuidanceLang.resolveFromCharacterLang(state.getGuidanceLang());

        state.withGeneration(nextGen)
                .withVersion(nextVer)
                .withTurnIndex(0)
                .withLastCommittedMessageId(null)
                .withLastRequestId(null)
                .withLastTurnAt(null)
                .withPostDopamine(bd(base.dopamine()))
                .withPostCortisol(bd(base.cortisol()))
                .withPostOxytocin(bd(base.oxytocin()))
                .withPostArousal(bd(base.arousal()))
                .withPostAttachmentGap(bd(base.attachmentGap()))
                .withPostSelfWorth(bd(base.selfWorth()))
                .withDisplayDopamine(bd(base.dopamine()))
                .withDisplayCortisol(bd(base.cortisol()))
                .withDisplayOxytocin(bd(base.oxytocin()))
                .withDisplayArousal(bd(base.arousal()))
                .withDisplayAttachmentGap(bd(base.attachmentGap()))
                .withDisplaySelfWorth(bd(base.selfWorth()))
                .withBondIntimacy(bd(rel.bondIntimacy()))
                .withGuardedness(bd(rel.guardedness()))
                .withRomanticPull(bd(rel.romanticPull()))
                .withPrimaryImbalanceKey(HormoneKey.DOPAMINE.code())
                .withTensionEnergy(bd(0.0))
                .withActiveDriveCode(DriveCode.BASELINE_EASY.name())
                .withBoundaryGuardLevel(BoundaryGuardLevel.OPEN.name())
                .withDisplayExplanation(renderer.renderInitialDisplayExplanation(lang))
                .withStimulusInterpretation(null)
                .withLastEncodeStatus(EncodeStatus.OK.name())
                .withSafetyIntercepted((byte) 0)
                .withInterceptReason(null)
                .withGmtModified(now);
        stateMapper.updateByPrimaryKey(state);
    }

    private void trimHistoryIfNeeded(String chatId) {
        int maxRows = properties != null ? properties.getHistoryMaxRowsPerChat() : 1000;
        if (maxRows <= 0) {
            return;
        }
        List<ChatEmotionHistory> overflow =
                historyMapper.select(c -> c.where(ChatEmotionHistoryDynamicSqlSupport.chatId, isEqualTo(chatId))
                        .orderBy(ChatEmotionHistoryDynamicSqlSupport.id.descending())
                        .limit(1)
                        .offset(maxRows));
        if (!overflow.isEmpty() && overflow.getFirst().getId() != null) {
            long thresholdId = overflow.getFirst().getId();
            historyMapper.delete(c -> c.where(ChatEmotionHistoryDynamicSqlSupport.chatId, isEqualTo(chatId))
                    .and(ChatEmotionHistoryDynamicSqlSupport.id, isLessThanOrEqualTo(thresholdId)));
        }
    }

    private ChatEmotionState buildStateRow(
            String chatId,
            String backendId,
            EmotionTurnContext ctx,
            EmotionVector postReply,
            Long chatHistoryId,
            String requestId,
            long generation,
            long version,
            LocalDateTime turnAt,
            LocalDateTime gmtCreate,
            LocalDateTime gmtModified) {
        StateTransitionSnapshot snap = ctx.snapshot();
        EmotionVector display = snap.stateAfter();
        RelationalLedgerVector rel = snap.relationalAfter();
        return new ChatEmotionState()
                .withChatId(chatId)
                .withBackendId(backendId)
                .withRoleProfileId(snap.roleId())
                .withGeneration(generation)
                .withVersion(version)
                .withTurnIndex(snap.turnIndex())
                .withLastCommittedMessageId(chatHistoryId)
                .withLastRequestId(requestId)
                .withLastTurnAt(turnAt)
                .withPostDopamine(bd(postReply.dopamine()))
                .withPostCortisol(bd(postReply.cortisol()))
                .withPostOxytocin(bd(postReply.oxytocin()))
                .withPostArousal(bd(postReply.arousal()))
                .withPostAttachmentGap(bd(postReply.attachmentGap()))
                .withPostSelfWorth(bd(postReply.selfWorth()))
                .withDisplayDopamine(bd(display.dopamine()))
                .withDisplayCortisol(bd(display.cortisol()))
                .withDisplayOxytocin(bd(display.oxytocin()))
                .withDisplayArousal(bd(display.arousal()))
                .withDisplayAttachmentGap(bd(display.attachmentGap()))
                .withDisplaySelfWorth(bd(display.selfWorth()))
                .withBondIntimacy(bd(rel.bondIntimacy()))
                .withGuardedness(bd(rel.guardedness()))
                .withRomanticPull(bd(rel.romanticPull()))
                .withPrimaryImbalanceKey(snap.primaryImbalanceKey().code())
                .withTensionEnergy(bd(snap.tensionEnergy()))
                .withActiveDriveCode(snap.activeDriveCode().name())
                .withBoundaryGuardLevel(snap.boundaryGuardLevel().name())
                .withGuidanceLang(ctx.guidanceLang().code())
                .withDisplayExplanation(ctx.displayExplanation())
                .withStimulusInterpretation(ctx.stimulusInterpretation())
                .withLastEncodeStatus(snap.stimulus().encodeStatus().name())
                .withSafetyIntercepted((byte) (ctx.isSafetyIntercepted() ? 1 : 0))
                .withInterceptReason(truncateReason(ctx.interceptReason()))
                .withGmtCreate(gmtCreate)
                .withGmtModified(gmtModified);
    }

    private ChatEmotionHistory buildHistoryRow(
            String chatId,
            long generation,
            EmotionTurnContext ctx,
            EmotionVector postReply,
            double catharsisRelief,
            Long chatHistoryId,
            String requestId,
            LocalDateTime turnAt,
            LocalDateTime now) {
        StateTransitionSnapshot snap = ctx.snapshot();
        return new ChatEmotionHistory()
                .withChatId(chatId)
                .withGeneration(generation)
                .withTurnIndex(snap.turnIndex())
                .withChatHistoryId(chatHistoryId)
                .withRequestId(requestId)
                .withActive((byte) 1)
                .withRoleProfileId(snap.roleId())
                .withTurnAt(turnAt)
                .withHoursSinceLast(
                        BigDecimal.valueOf(snap.hoursSinceLastTurn()).setScale(2, RoundingMode.HALF_UP))
                .withEncodeStatus(snap.stimulus().encodeStatus().name())
                .withStateBeforeJson(toJson(snap.stateBefore().asSnakeCaseMap()))
                .withStateDecayJson(toJson(snap.stateAfterDecay().asSnakeCaseMap()))
                .withStimulusJson(toJson(snap.stimulus().asJsonMap()))
                .withStateFastAfterJson(toJson(snap.stateFastAfter().asSnakeCaseMap()))
                .withStateAfterJson(toJson(snap.stateAfter().asSnakeCaseMap()))
                .withStatePostReplyJson(toJson(postReply.asSnakeCaseMap()))
                .withDriftJson(toJson(snap.driftSnakeCaseMap()))
                .withRelationalBeforeJson(toJson(snap.relationalBefore().asSnakeCaseMap()))
                .withRelationalAfterJson(toJson(snap.relationalAfter().asSnakeCaseMap()))
                .withRelationalOxytocinBoost(bd(snap.relationalOxytocinBoost()))
                .withPrimaryImbalanceKey(snap.primaryImbalanceKey().code())
                .withTensionEnergy(bd(snap.tensionEnergy()))
                .withActiveDriveCode(snap.activeDriveCode().name())
                .withBoundaryGuardLevel(snap.boundaryGuardLevel().name())
                .withCatharsisRelief(bd(catharsisRelief))
                .withSafetyIntercepted((byte) (ctx.isSafetyIntercepted() ? 1 : 0))
                .withInterceptReason(truncateReason(ctx.interceptReason()))
                .withDecisionModelId(ctx.decisionModelId())
                .withDecisionLatencyMs(ctx.decisionLatencyMs())
                .withGuidanceLang(ctx.guidanceLang().code())
                .withDisplayExplanation(ctx.displayExplanation())
                .withStimulusInterpretation(ctx.stimulusInterpretation())
                .withGmtCreate(now);
    }

    private static BigDecimal bd(double v) {
        return BigDecimal.valueOf(Double.isFinite(v) ? v : 0.0).setScale(6, RoundingMode.HALF_UP);
    }

    private static String toJson(Object obj) {
        try {
            return InfoUtils.defaultMapper().writeValueAsString(obj);
        } catch (Exception e) {
            return "{}";
        }
    }

    private static EmotionVector parseEmotionVector(String json, EmotionVector fallback) {
        if (StringUtils.isBlank(json)) {
            return fallback;
        }
        try {
            Map<String, Double> map = InfoUtils.defaultMapper().readValue(json, DOUBLE_MAP_TYPE);
            return EmotionVector.fromSnakeCaseMap(map);
        } catch (Exception e) {
            return fallback;
        }
    }

    private static RelationalLedgerVector parseRelationalVector(String json, RelationalLedgerVector fallback) {
        if (StringUtils.isBlank(json)) {
            return fallback;
        }
        try {
            Map<String, Double> map = InfoUtils.defaultMapper().readValue(json, DOUBLE_MAP_TYPE);
            return RelationalLedgerVector.fromSnakeCaseMap(map);
        } catch (Exception e) {
            return fallback;
        }
    }

    private static String truncateReason(String reason) {
        if (reason == null) {
            return null;
        }
        return reason.length() <= 128 ? reason : reason.substring(0, 128);
    }

    public static EmotionVector postVectorFromState(ChatEmotionState state, RoleProfileConfig role) {
        if (state == null || state.getPostDopamine() == null) {
            return role.baseline();
        }
        return new EmotionVector(
                state.getPostDopamine().doubleValue(),
                state.getPostCortisol().doubleValue(),
                state.getPostOxytocin().doubleValue(),
                state.getPostArousal().doubleValue(),
                state.getPostAttachmentGap().doubleValue(),
                state.getPostSelfWorth().doubleValue());
    }

    public static EmotionVector displayVectorFromState(ChatEmotionState state, RoleProfileConfig role) {
        if (state == null || state.getDisplayDopamine() == null) {
            return role.baseline();
        }
        return new EmotionVector(
                state.getDisplayDopamine().doubleValue(),
                state.getDisplayCortisol().doubleValue(),
                state.getDisplayOxytocin().doubleValue(),
                state.getDisplayArousal().doubleValue(),
                state.getDisplayAttachmentGap().doubleValue(),
                state.getDisplaySelfWorth().doubleValue());
    }

    public static RelationalLedgerVector relationalFromState(ChatEmotionState state, RoleProfileConfig role) {
        if (state == null || state.getBondIntimacy() == null) {
            return role.initialRelational();
        }
        return new RelationalLedgerVector(
                state.getBondIntimacy().doubleValue(),
                state.getGuardedness().doubleValue(),
                state.getRomanticPull().doubleValue());
    }

    public static Instant lastTurnInstant(ChatEmotionState state) {
        if (state == null || state.getLastTurnAt() == null) {
            return null;
        }
        return state.getLastTurnAt().toInstant(ZoneOffset.UTC);
    }
}
