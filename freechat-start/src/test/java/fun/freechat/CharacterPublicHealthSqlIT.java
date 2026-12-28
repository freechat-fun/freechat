package fun.freechat;

import static fun.freechat.util.TestCommonUtils.MYSQL_IMAGE;
import static org.junit.jupiter.api.Assertions.*;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import fun.freechat.mapper.*;
import fun.freechat.model.*;
import fun.freechat.service.character.CharacterService;
import fun.freechat.service.character.impl.CharacterServiceImpl;
import fun.freechat.service.common.EncryptionService;
import fun.freechat.service.common.impl.TagServiceImpl;
import fun.freechat.service.enums.InfoType;
import fun.freechat.service.enums.Visibility;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.test.util.ReflectionTestUtils;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Real MySQL 9.4 integration test verifying Layer 1 (SQL runnableOnly filtering & pagination/count parity)
 * and Layer 2 (findUnrunnableReason) in {@link CharacterServiceImpl}.
 */
class CharacterPublicHealthSqlIT {
    private static MySQLContainer<?> mysql;
    private static HikariDataSource dataSource;
    private static SqlSessionFactory sqlSessionFactory;
    private static CharacterServiceImpl characterService;
    private static TagServiceImpl tagService;

    @BeforeAll
    static void setUp() throws Exception {
        mysql = new MySQLContainer<>(DockerImageName.parse(MYSQL_IMAGE))
                .withDatabaseName("freechat")
                .withUsername("root")
                .withPassword("hello1234");
        mysql.start();

        HikariConfig hc = new HikariConfig();
        hc.setJdbcUrl(mysql.getJdbcUrl() + "?useUnicode=true&characterEncoding=utf8&serverTimezone=UTC");
        hc.setUsername(mysql.getUsername());
        hc.setPassword(mysql.getPassword());
        dataSource = new HikariDataSource(hc);

        try (Connection conn = dataSource.getConnection()) {
            ScriptUtils.executeSqlScript(conn, new ClassPathResource("sql/schema.sql"));
        }

        Configuration cfg = new Configuration(new Environment("it", new JdbcTransactionFactory(), dataSource));
        cfg.setMapUnderscoreToCamelCase(true);
        cfg.addMapper(CharacterInfoMapper.class);
        cfg.addMapper(CharacterBackendMapper.class);
        cfg.addMapper(TagMapper.class);
        cfg.addMapper(HotTagMapper.class);
        cfg.addMapper(InteractiveStatsMapper.class);
        cfg.addMapper(PromptTaskMapper.class);
        cfg.addMapper(PromptInfoMapper.class);
        cfg.addMapper(AiApiKeyMapper.class);
        cfg.addMapper(UserMapper.class);
        sqlSessionFactory = new SqlSessionFactoryBuilder().build(cfg);

        SqlSessionTemplate tpl = new SqlSessionTemplate(sqlSessionFactory);
        characterService = new CharacterServiceImpl();
        ReflectionTestUtils.setField(characterService, "sqlSessionFactory", sqlSessionFactory);
        ReflectionTestUtils.setField(characterService, "characterInfoMapper", tpl.getMapper(CharacterInfoMapper.class));
        ReflectionTestUtils.setField(
                characterService, "characterBackendMapper", tpl.getMapper(CharacterBackendMapper.class));
        ReflectionTestUtils.setField(characterService, "tagMapper", tpl.getMapper(TagMapper.class));
        ReflectionTestUtils.setField(
                characterService, "interactiveStatsMapper", tpl.getMapper(InteractiveStatsMapper.class));
        ReflectionTestUtils.setField(characterService, "promptTaskMapper", tpl.getMapper(PromptTaskMapper.class));
        ReflectionTestUtils.setField(characterService, "promptInfoMapper", tpl.getMapper(PromptInfoMapper.class));
        ReflectionTestUtils.setField(characterService, "aiApiKeyMapper", tpl.getMapper(AiApiKeyMapper.class));
        ReflectionTestUtils.setField(characterService, "encryptionService", new EncryptionService() {
            @Override
            public String encrypt(String plainText) {
                return plainText;
            }

            @Override
            public String decrypt(String cipherText) {
                return cipherText;
            }
        });

        tagService = new TagServiceImpl();
        ReflectionTestUtils.setField(tagService, "tagMapper", tpl.getMapper(TagMapper.class));
        ReflectionTestUtils.setField(tagService, "hotTagMapper", tpl.getMapper(HotTagMapper.class));

        seedFixtureData();
    }

    @AfterAll
    static void tearDown() {
        if (dataSource != null) {
            dataSource.close();
        }
        if (mysql != null) {
            mysql.stop();
        }
    }

    private static void seedFixtureData() {
        LocalDateTime now = LocalDateTime.now();
        String validTemplate = "{\"system\":\"You are a helpful character.\"}";
        try (SqlSession s = sqlSessionFactory.openSession(true)) {
            UserMapper users = s.getMapper(UserMapper.class);
            CharacterInfoMapper chars = s.getMapper(CharacterInfoMapper.class);
            CharacterBackendMapper backends = s.getMapper(CharacterBackendMapper.class);
            PromptTaskMapper tasks = s.getMapper(PromptTaskMapper.class);
            PromptInfoMapper prompts = s.getMapper(PromptInfoMapper.class);
            AiApiKeyMapper keys = s.getMapper(AiApiKeyMapper.class);
            TagMapper tags = s.getMapper(TagMapper.class);

            users.insertSelective(new User()
                    .withUserId("u-creator")
                    .withUsername("alice@github")
                    .withPassword("x")
                    .withPlatform("github")
                    .withGmtCreate(now)
                    .withGmtModified(now));
            users.insertSelective(new User()
                    .withUserId("u-guest")
                    .withUsername("probe@guest")
                    .withPassword("x")
                    .withPlatform("guest")
                    .withGmtCreate(now)
                    .withGmtModified(now));

            keys.insertSelective(new AiApiKey()
                    .withUserId("u-creator")
                    .withName("active-key")
                    .withProvider("dash_scope")
                    .withToken("sk-active")
                    .withEnabled((byte) 1)
                    .withGmtCreate(now)
                    .withGmtModified(now));
            keys.insertSelective(new AiApiKey()
                    .withUserId("u-creator")
                    .withName("disabled-key")
                    .withProvider("dash_scope")
                    .withToken("sk-disabled")
                    .withEnabled((byte) 0)
                    .withGmtCreate(now)
                    .withGmtModified(now));

            prompts.insertSelective(new PromptInfo()
                    .withPromptUid("p-valid")
                    .withUserId("u-creator")
                    .withName("valid-prompt")
                    .withVisibility("private")
                    .withType("chat")
                    .withFormat("mustache")
                    .withVersion(1)
                    .withTemplate(validTemplate)
                    .withGmtCreate(now)
                    .withGmtModified(now));

            // 1. Healthy: inline API key
            tasks.insertSelective(new PromptTask()
                    .withTaskId("t-inline")
                    .withPromptUid("p-valid")
                    .withModelId("[open_ai]gpt-4o|text2chat")
                    .withApiKeyValue("sk-inline")
                    .withGmtCreate(now)
                    .withGmtModified(now));
            insertPublicChar(chars, "c-healthy-inline", "u-creator", "HealthyInline", 5, now);
            backends.insertSelective(new CharacterBackend()
                    .withBackendId("b-inline")
                    .withCharacterUid("c-healthy-inline")
                    .withChatPromptTaskId("t-inline")
                    .withIsDefault((byte) 1)
                    .withGmtCreate(now)
                    .withGmtModified(now));

            // 2. Healthy: active named API key
            tasks.insertSelective(new PromptTask()
                    .withTaskId("t-named")
                    .withPromptUid("p-valid")
                    .withModelId("[dash_scope]qwen4-max|text2chat")
                    .withApiKeyName("active-key")
                    .withGmtCreate(now)
                    .withGmtModified(now));
            insertPublicChar(chars, "c-healthy-named", "u-creator", "HealthyNamed", 4, now);
            backends.insertSelective(new CharacterBackend()
                    .withBackendId("b-named")
                    .withCharacterUid("c-healthy-named")
                    .withChatPromptTaskId("t-named")
                    .withIsDefault((byte) 1)
                    .withGmtCreate(now)
                    .withGmtModified(now));

            // 3. Healthy: Ollama (no API key required)
            tasks.insertSelective(new PromptTask()
                    .withTaskId("t-ollama")
                    .withPromptUid("p-valid")
                    .withModelId("[ollama]llama3|text2chat")
                    .withGmtCreate(now)
                    .withGmtModified(now));
            insertPublicChar(chars, "c-healthy-ollama", "u-creator", "HealthyOllama", 3, now);
            backends.insertSelective(new CharacterBackend()
                    .withBackendId("b-ollama")
                    .withCharacterUid("c-healthy-ollama")
                    .withChatPromptTaskId("t-ollama")
                    .withIsDefault((byte) 1)
                    .withGmtCreate(now)
                    .withGmtModified(now));

            // 4. Broken: no backend (returns 400 on chat start)
            insertPublicChar(chars, "c-no-backend", "u-creator", "BrokenNoBackend", 2, now);

            // 5. Broken: backend points to missing prompt_task (returns 406 on chat start)
            insertPublicChar(chars, "c-missing-task", "u-creator", "BrokenMissingTask", 2, now);
            backends.insertSelective(new CharacterBackend()
                    .withBackendId("b-missing-task")
                    .withCharacterUid("c-missing-task")
                    .withChatPromptTaskId("t-does-not-exist")
                    .withIsDefault((byte) 1)
                    .withGmtCreate(now)
                    .withGmtModified(now));

            // 6. Broken: disabled named API key (returns 406 on chat start)
            tasks.insertSelective(new PromptTask()
                    .withTaskId("t-disabled-key")
                    .withPromptUid("p-valid")
                    .withModelId("[dash_scope]qwen4-max|text2chat")
                    .withApiKeyName("disabled-key")
                    .withGmtCreate(now)
                    .withGmtModified(now));
            insertPublicChar(chars, "c-disabled-key", "u-creator", "BrokenDisabledKey", 2, now);
            backends.insertSelective(new CharacterBackend()
                    .withBackendId("b-disabled-key")
                    .withCharacterUid("c-disabled-key")
                    .withChatPromptTaskId("t-disabled-key")
                    .withIsDefault((byte) 1)
                    .withGmtCreate(now)
                    .withGmtModified(now));

            // 7. Broken: retired provider (azure_open_ai)
            tasks.insertSelective(new PromptTask()
                    .withTaskId("t-azure")
                    .withPromptUid("p-valid")
                    .withModelId("[azure_open_ai]gpt-4|text2chat")
                    .withApiKeyValue("sk-azure")
                    .withGmtCreate(now)
                    .withGmtModified(now));
            insertPublicChar(chars, "c-retired-provider", "u-creator", "BrokenRetiredProvider", 2, now);
            backends.insertSelective(new CharacterBackend()
                    .withBackendId("b-azure")
                    .withCharacterUid("c-retired-provider")
                    .withChatPromptTaskId("t-azure")
                    .withIsDefault((byte) 1)
                    .withGmtCreate(now)
                    .withGmtModified(now));

            // 8. Legacy guest-owned public character (even with valid backend) must be hidden from public gallery
            tasks.insertSelective(new PromptTask()
                    .withTaskId("t-guest")
                    .withPromptUid("p-valid")
                    .withModelId("[ollama]llama3|text2chat")
                    .withGmtCreate(now)
                    .withGmtModified(now));
            insertPublicChar(chars, "c-guest-pub", "u-guest", "LegacyGuestPublic", 2, now);
            backends.insertSelective(new CharacterBackend()
                    .withBackendId("b-guest")
                    .withCharacterUid("c-guest-pub")
                    .withChatPromptTaskId("t-guest")
                    .withIsDefault((byte) 1)
                    .withGmtCreate(now)
                    .withGmtModified(now));

            // Add a second prompt_info version to ensure hot tag counts deduplicate by characterUid
            prompts.insertSelective(new PromptInfo()
                    .withPromptUid("p-valid")
                    .withUserId("u-creator")
                    .withName("valid-prompt")
                    .withVisibility("private")
                    .withType("chat")
                    .withFormat("mustache")
                    .withVersion(2)
                    .withTemplate(validTemplate)
                    .withGmtCreate(now)
                    .withGmtModified(now));

            // Tags across healthy, broken, and guest characters
            insertCharTag(tags, "c-healthy-inline", "u-creator", "English", now);
            insertCharTag(tags, "c-healthy-named", "u-creator", "English", now);
            insertCharTag(tags, "c-healthy-ollama", "u-creator", "Chinese", now);
            insertCharTag(tags, "c-no-backend", "u-creator", "English", now);
            insertCharTag(tags, "c-no-backend", "u-creator", "broken-only", now);
            insertCharTag(tags, "c-missing-task", "u-creator", "Chinese", now);
            insertCharTag(tags, "c-disabled-key", "u-creator", "disabled-only", now);
            insertCharTag(tags, "c-retired-provider", "u-creator", "retired-only", now);
            insertCharTag(tags, "c-guest-pub", "u-guest", "x", now);
        }
    }

    private static void insertCharTag(
            TagMapper tags, String characterUid, String userId, String content, LocalDateTime now) {
        tags.insertSelective(new Tag()
                .withUserId(userId)
                .withReferType(InfoType.CHARACTER.text())
                .withReferId(characterUid)
                .withContent(content)
                .withGmtCreate(now)
                .withGmtModified(now));
    }

    private static void insertPublicChar(
            CharacterInfoMapper chars, String uid, String userId, String name, int priority, LocalDateTime now) {
        chars.insertSelective(new CharacterInfo()
                .withCharacterUid(uid)
                .withUserId(userId)
                .withName(name)
                .withVisibility(Visibility.PUBLIC.text())
                .withVersion(1)
                .withPriority(priority)
                .withLang("en")
                .withGmtCreate(now)
                .withGmtModified(now));
    }

    @Test
    void runnableOnlyPublicSearchAndCountExposeOnlyHealthyNonGuestCharacters() {
        CharacterService.Query query = CharacterService.queryBuilder()
                .where(CharacterService.Query.whereBuilder()
                        .visibility(Visibility.PUBLIC.text())
                        .runnableOnly(Boolean.TRUE)
                        .build())
                .orderBy(List.of("priority", "modifyTime"))
                .build();

        List<String> names = characterService.search(query, null).stream()
                .map(p -> p.getLeft().getName())
                .toList();
        long count = characterService.count(query, null);

        assertEquals(3, count);
        assertEquals(List.of("HealthyInline", "HealthyNamed", "HealthyOllama"), names);

        // Pagination stays exact (pageSize=2 -> 2 then 1)
        CharacterService.Query page1 = query.toBuilder().limit(2L).offset(0L).build();
        CharacterService.Query page2 = query.toBuilder().limit(2L).offset(2L).build();
        assertEquals(2, characterService.search(page1, null).size());
        assertEquals(1, characterService.search(page2, null).size());
    }

    @Test
    void findUnrunnableReasonMatchesExactHealthCriteria() {
        assertTrue(characterService.findUnrunnableReason("c-healthy-inline").isEmpty());
        assertTrue(characterService.findUnrunnableReason("c-healthy-named").isEmpty());
        assertTrue(characterService.findUnrunnableReason("c-healthy-ollama").isEmpty());

        assertTrue(characterService.findUnrunnableReason("c-no-backend").isPresent());
        assertTrue(characterService.findUnrunnableReason("c-missing-task").isPresent());
        assertTrue(characterService.findUnrunnableReason("c-disabled-key").isPresent());
        assertTrue(characterService.findUnrunnableReason("c-retired-provider").isPresent());
    }

    @Test
    void hotCharacterTagsAggregateOnlyHealthyNonGuestCharacters() {
        List<HotTag> hotTags = tagService.listHot(InfoType.CHARACTER, null, 20L);
        Map<String, Long> counts = hotTags.stream().collect(Collectors.toMap(HotTag::getContent, HotTag::getCount));

        assertEquals(Map.of("English", 2L, "Chinese", 1L), counts);
        assertEquals("English", hotTags.getFirst().getContent());

        // Keyword filter still works
        List<HotTag> filtered = tagService.listHot(InfoType.CHARACTER, "Chi", 20L);
        assertEquals(1, filtered.size());
        assertEquals("Chinese", filtered.getFirst().getContent());
        assertEquals(1L, filtered.getFirst().getCount());
    }
}
