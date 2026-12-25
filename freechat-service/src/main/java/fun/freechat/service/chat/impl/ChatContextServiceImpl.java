package fun.freechat.service.chat.impl;

import static fun.freechat.service.util.CacheUtils.IN_PROCESS_LONG_CACHE_MANAGER;
import static fun.freechat.service.util.CacheUtils.LONG_PERIOD_CACHE_NAME;
import static org.mybatis.dynamic.sql.SqlBuilder.isEqualTo;
import static org.mybatis.dynamic.sql.SqlBuilder.select;

import fun.freechat.mapper.ChatContextDynamicSqlSupport;
import fun.freechat.mapper.ChatContextMapper;
import fun.freechat.mapper.ChatHistoryDynamicSqlSupport;
import fun.freechat.model.ChatContext;
import fun.freechat.service.cache.LongPeriodCache;
import fun.freechat.service.cache.LongPeriodCacheEvict;
import fun.freechat.service.character.CharacterService;
import fun.freechat.service.chat.ChatContextExtUtils;
import fun.freechat.service.chat.ChatContextService;
import fun.freechat.service.chat.memory.MemoryLifecycleRepository;
import fun.freechat.service.common.EncryptionService;
import fun.freechat.service.util.CacheUtils;
import fun.freechat.util.IdUtils;
import java.time.LocalDateTime;
import java.util.List;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.mybatis.dynamic.sql.render.RenderingStrategies;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@SuppressWarnings("unused")
public class ChatContextServiceImpl implements ChatContextService {
    private static final String CACHE_KEY_PREFIX = "ChatContextService_";
    private static final String CACHE_KEY_SPEL_PREFIX = "'" + CACHE_KEY_PREFIX + "' + ";
    private static final String SESSION_CACHE_KEY_PREFIX = "ChatSessionService_";

    @Autowired
    private ChatContextMapper chatContextMapper;

    @Autowired
    private CharacterService characterService;

    @Autowired
    private EncryptionService encryptionService;

    @Autowired
    private MemoryLifecycleRepository lifecycle;

    @Autowired
    private ChatTaskQueueManager queueManager;

    @Override
    public ChatContext create(@NonNull ChatContext context) {
        if (StringUtils.isBlank(context.getUserId()) || StringUtils.isBlank(context.getBackendId())) {
            return null;
        }

        String existedId = getChatIdByBackend(context.getUserId(), context.getBackendId());
        if (StringUtils.isNotBlank(existedId)) {
            boolean success = update(context.withChatId(existedId));
            return success ? context : null;
        }

        LocalDateTime now = LocalDateTime.now();
        String id = IdUtils.newId();
        String origApiKeyValue = context.getApiKeyValue();
        String origLiveApiKeyValue = context.getLiveApiKeyValue();
        String origExt = context.getExt();
        int rows = chatContextMapper.insertSelective(context.withApiKeyValue(encryptionService.encrypt(origApiKeyValue))
                .withLiveApiKeyValue(encryptionService.encrypt(origLiveApiKeyValue))
                .withExt(ChatContextExtUtils.encryptImageApiKey(origExt, encryptionService))
                .withGmtCreate(now)
                .withGmtModified(now)
                .withChatId(id));
        return rows > 0
                ? context.withApiKeyValue(origApiKeyValue)
                        .withLiveApiKeyValue(origLiveApiKeyValue)
                        .withExt(origExt)
                : null;
    }

    @Override
    @LongPeriodCacheEvict(keyBy = CACHE_KEY_SPEL_PREFIX + "#p0.chatId")
    @CacheEvict(
            cacheNames = LONG_PERIOD_CACHE_NAME,
            cacheManager = IN_PROCESS_LONG_CACHE_MANAGER,
            key = ChatSessionServiceImpl.CACHE_KEY_SPEL_PREFIX + "#p0.chatId")
    public boolean update(ChatContext context) {
        String origApiKeyValue = context.getApiKeyValue();
        String origLiveApiKeyValue = context.getLiveApiKeyValue();
        String origExt = context.getExt();
        var lock = queueManager.coordinationLock(context.getChatId());
        lock.lock(); // Watchdog lease; queued callers reenter on the owning thread. Never drain here.
        try {
            String persistedExt = origExt;
            if (origExt != null) {
                String existingExt = chatContextMapper
                        .selectByPrimaryKey(context.getChatId())
                        .map(ChatContext::getExt)
                        .orElse(null);
                persistedExt = ChatContextExtUtils.mergeAndEncryptForUpdate(existingExt, origExt, encryptionService);
            }
            boolean updated =
                    lifecycle.updateContext(context.withApiKeyValue(encryptionService.encrypt(origApiKeyValue))
                            .withLiveApiKeyValue(encryptionService.encrypt(origLiveApiKeyValue))
                            .withExt(persistedExt)
                            .withGmtModified(LocalDateTime.now()));
            evictContextCaches(context.getChatId());
            return updated;
        } finally {
            context.setApiKeyValue(origApiKeyValue);
            context.setLiveApiKeyValue(origLiveApiKeyValue);
            context.setExt(origExt);
            lock.unlock();
        }
    }

    @Override
    @LongPeriodCacheEvict(keyBy = CACHE_KEY_SPEL_PREFIX + "#p0")
    @CacheEvict(
            cacheNames = LONG_PERIOD_CACHE_NAME,
            cacheManager = IN_PROCESS_LONG_CACHE_MANAGER,
            key = ChatSessionServiceImpl.CACHE_KEY_SPEL_PREFIX + "#p0")
    public boolean delete(String chatId) {
        var lock = queueManager.coordinationLock(chatId);
        lock.lock();
        try {
            boolean deleted = lifecycle.delete(chatId);
            evictContextCaches(chatId);
            return deleted;
        } finally {
            lock.unlock();
        }
    }

    private static void evictContextCaches(String chatId) {
        // Annotation eviction alone runs after unlock, leaving a stale-admission window.
        String methods = ChatContextServiceImpl.class.getName() + "::";
        CacheUtils.longPeriodCacheEvict(List.of(
                CACHE_KEY_PREFIX + chatId,
                methods + "getChatOwner_" + chatId,
                methods + "getCharacterOwner_" + chatId,
                methods + "getCharacterUid_" + chatId,
                "MysqlChatMemoryStoreImpl_" + chatId));
        CacheUtils.middlePeriodCacheEvict(List.of(
                MysqlChatMemoryStoreImpl.class.getName() + "::getLang_" + chatId,
                MysqlChatMemoryStoreImpl.class.getName() + "::roughCount_" + chatId));
        var sessions = CacheUtils.inProcessLongPeriodCache();
        if (sessions != null) {
            sessions.evict(SESSION_CACHE_KEY_PREFIX + chatId);
        }
    }

    @Override
    public ChatContext get(String chatId) {
        return chatContextMapper
                .selectByPrimaryKey(chatId)
                .map(context -> context.withApiKeyValue(encryptionService.decrypt(context.getApiKeyValue()))
                        .withLiveApiKeyValue(encryptionService.decrypt(context.getLiveApiKeyValue()))
                        .withExt(ChatContextExtUtils.decryptImageApiKey(context.getExt(), encryptionService)))
                .orElse(null);
    }

    @Override
    public List<ChatContext> list(String userId) {
        return chatContextMapper
                .select(c -> c.where(ChatContextDynamicSqlSupport.userId, isEqualTo(userId))
                        .orderBy(
                                ChatContextDynamicSqlSupport.gmtRead.descending(),
                                ChatContextDynamicSqlSupport.gmtCreate.descending()))
                .stream()
                .peek(context -> {
                    context.setApiKeyValue(encryptionService.decrypt(context.getApiKeyValue()));
                    context.setLiveApiKeyValue(encryptionService.decrypt(context.getLiveApiKeyValue()));
                    context.setExt(ChatContextExtUtils.decryptImageApiKey(context.getExt(), encryptionService));
                })
                .toList();
    }

    @Override
    public String getChatIdByBackend(String userId, String backendId) {
        var statement = select(ChatContextDynamicSqlSupport.chatId)
                .from(ChatContextDynamicSqlSupport.chatContext)
                .where(ChatContextDynamicSqlSupport.userId, isEqualTo(userId))
                .and(ChatContextDynamicSqlSupport.backendId, isEqualTo(backendId))
                .orderBy(ChatHistoryDynamicSqlSupport.gmtCreate.descending())
                .limit(1)
                .build()
                .render(RenderingStrategies.MYBATIS3);

        return chatContextMapper
                .selectOne(statement)
                .map(ChatContext::getChatId)
                .orElse(null);
    }

    @Override
    public List<String> listIds(String userId) {
        var statement = select(ChatContextDynamicSqlSupport.chatId)
                .from(ChatContextDynamicSqlSupport.chatContext)
                .where(ChatContextDynamicSqlSupport.userId, isEqualTo(userId))
                .build()
                .render(RenderingStrategies.MYBATIS3);

        return chatContextMapper.selectMany(statement).stream()
                .map(ChatContext::getChatId)
                .toList();
    }

    @Override
    public List<String> listIdsByBackend(String backendId) {
        var statement = select(ChatContextDynamicSqlSupport.chatId)
                .from(ChatContextDynamicSqlSupport.chatContext)
                .where(ChatContextDynamicSqlSupport.backendId, isEqualTo(backendId))
                .build()
                .render(RenderingStrategies.MYBATIS3);

        return chatContextMapper.selectMany(statement).stream()
                .map(ChatContext::getChatId)
                .toList();
    }

    @Override
    @LongPeriodCache
    public String getChatOwner(String chatId) {
        var statement = select(ChatContextDynamicSqlSupport.userId)
                .from(ChatContextDynamicSqlSupport.chatContext)
                .where(ChatContextDynamicSqlSupport.chatId, isEqualTo(chatId))
                .build()
                .render(RenderingStrategies.MYBATIS3);

        return chatContextMapper
                .selectOne(statement)
                .map(ChatContext::getUserId)
                .orElse(null);
    }

    @Override
    @LongPeriodCache
    public String getCharacterOwner(String chatId) {
        var statement = select(ChatContextDynamicSqlSupport.backendId)
                .from(ChatContextDynamicSqlSupport.chatContext)
                .where(ChatContextDynamicSqlSupport.chatId, isEqualTo(chatId))
                .build()
                .render(RenderingStrategies.MYBATIS3);

        String backendId = chatContextMapper
                .selectOne(statement)
                .map(ChatContext::getBackendId)
                .orElse(null);

        if (backendId == null) {
            return null;
        }

        return characterService.getBackendOwner(backendId);
    }

    @Override
    @LongPeriodCache
    public String getCharacterUid(String chatId) {
        var statement = select(ChatContextDynamicSqlSupport.backendId)
                .from(ChatContextDynamicSqlSupport.chatContext)
                .where(ChatContextDynamicSqlSupport.chatId, isEqualTo(chatId))
                .build()
                .render(RenderingStrategies.MYBATIS3);

        String backendId = chatContextMapper
                .selectOne(statement)
                .map(ChatContext::getBackendId)
                .orElse(null);

        if (backendId == null) {
            return null;
        }

        return characterService.getBackendCharacterUid(backendId);
    }
}
