package fun.freechat.service.common.impl;

import static org.mybatis.dynamic.sql.SqlBuilder.and;
import static org.mybatis.dynamic.sql.SqlBuilder.count;
import static org.mybatis.dynamic.sql.SqlBuilder.countDistinct;
import static org.mybatis.dynamic.sql.SqlBuilder.isEqualTo;
import static org.mybatis.dynamic.sql.SqlBuilder.isGreaterThan;
import static org.mybatis.dynamic.sql.SqlBuilder.isLike;
import static org.mybatis.dynamic.sql.SqlBuilder.isNotEqualTo;
import static org.mybatis.dynamic.sql.SqlBuilder.isNotLike;
import static org.mybatis.dynamic.sql.SqlBuilder.isNotNull;
import static org.mybatis.dynamic.sql.SqlBuilder.isNull;
import static org.mybatis.dynamic.sql.SqlBuilder.or;
import static org.mybatis.dynamic.sql.SqlBuilder.select;
import static org.mybatis.dynamic.sql.SqlBuilder.sortColumn;

import fun.freechat.mapper.AgentInfoDynamicSqlSupport;
import fun.freechat.mapper.AiApiKeyDynamicSqlSupport;
import fun.freechat.mapper.CharacterBackendDynamicSqlSupport;
import fun.freechat.mapper.CharacterInfoDynamicSqlSupport;
import fun.freechat.mapper.HotTagMapper;
import fun.freechat.mapper.PluginInfoDynamicSqlSupport;
import fun.freechat.mapper.PromptInfoDynamicSqlSupport;
import fun.freechat.mapper.PromptTaskDynamicSqlSupport;
import fun.freechat.mapper.TagDynamicSqlSupport;
import fun.freechat.mapper.TagMapper;
import fun.freechat.mapper.UserDynamicSqlSupport;
import fun.freechat.model.HotTag;
import fun.freechat.model.Tag;
import fun.freechat.model.User;
import fun.freechat.service.common.TagService;
import fun.freechat.service.enums.InfoType;
import fun.freechat.service.enums.Visibility;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.apache.commons.lang3.StringUtils;
import org.mybatis.dynamic.sql.SqlColumn;
import org.mybatis.dynamic.sql.render.RenderingStrategies;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
@SuppressWarnings("unused")
public class TagServiceImpl implements TagService {
    @Autowired
    private TagMapper tagMapper;

    @Autowired
    private HotTagMapper hotTagMapper;

    @Override
    public boolean create(User user, InfoType referType, String referId, String content) {
        Tag existedTag = tagMapper
                .selectOne(c -> c.where(TagDynamicSqlSupport.referType, isEqualTo(referType.text()))
                        .and(TagDynamicSqlSupport.referId, isEqualTo(referId))
                        .and(TagDynamicSqlSupport.content, isEqualTo(content)))
                .orElse(null);
        if (existedTag != null) {
            return true;
        }
        LocalDateTime now = LocalDateTime.now();
        Tag newTag = new Tag()
                .withGmtCreate(now)
                .withGmtModified(now)
                .withUserId(user.getUserId())
                .withReferType(referType.text())
                .withReferId(referId)
                .withContent(content);

        int rows = tagMapper.insert(newTag);
        return rows > 0;
    }

    @Override
    public boolean delete(User user, InfoType referType, String referId, String content) {
        int rows = tagMapper.delete(c -> c.where(TagDynamicSqlSupport.referType, isEqualTo(referType.text()))
                .and(TagDynamicSqlSupport.referId, isEqualTo(referId))
                .and(TagDynamicSqlSupport.content, isEqualTo(content)));
        return rows > 0;
    }

    @Override
    public List<Tag> list(User user, InfoType referType) {
        return tagMapper.select(c -> c.where(TagDynamicSqlSupport.userId, isEqualTo(user.getUserId()))
                .and(TagDynamicSqlSupport.referType, isEqualTo(referType.text())));
    }

    @Override
    public List<Tag> get(InfoType referType, String referId) {
        return tagMapper.select(c -> c.where(TagDynamicSqlSupport.referId, isEqualTo(referId))
                .and(TagDynamicSqlSupport.referType, isEqualTo(referType.text())));
    }

    @Override
    public List<HotTag> listHot(InfoType referType, String text, Long limit) {
        if (referType == InfoType.CHARACTER) {
            return listHotCharacterTags(text, limit);
        }
        var statement = select(
                        TagDynamicSqlSupport.content,
                        count(TagDynamicSqlSupport.content).as("count"))
                .from(TagDynamicSqlSupport.tag);

        SqlColumn<String> visibilityColumn;
        switch (referType) {
            case PROMPT -> {
                statement
                        .leftJoin(PromptInfoDynamicSqlSupport.promptInfo, "i")
                        .on(TagDynamicSqlSupport.referId, isEqualTo(PromptInfoDynamicSqlSupport.promptUid));
                visibilityColumn = PromptInfoDynamicSqlSupport.visibility;
            }
            case AGENT -> {
                statement
                        .leftJoin(AgentInfoDynamicSqlSupport.agentInfo, "i")
                        .on(TagDynamicSqlSupport.referId, isEqualTo(AgentInfoDynamicSqlSupport.agentUid));
                visibilityColumn = AgentInfoDynamicSqlSupport.visibility;
            }
            case PLUGIN -> {
                statement
                        .leftJoin(PluginInfoDynamicSqlSupport.pluginInfo, "i")
                        .on(TagDynamicSqlSupport.referId, isEqualTo(PluginInfoDynamicSqlSupport.pluginUid));
                visibilityColumn = PluginInfoDynamicSqlSupport.visibility;
            }
            default -> {
                return Collections.emptyList();
            }
        }
        statement
                .where(TagDynamicSqlSupport.content, isNotNull())
                .and(
                        TagDynamicSqlSupport.content,
                        isLike(text).filter(StringUtils::isNotBlank).map(s -> "%" + s + "%"))
                .and(visibilityColumn, isEqualTo(Visibility.PUBLIC.text()))
                .groupBy(TagDynamicSqlSupport.content)
                .orderBy(sortColumn("count").descending());
        Optional.ofNullable(limit).filter(l -> l > 0).ifPresent(statement::limit);
        return hotTagMapper.selectHotTags(statement.build().render(RenderingStrategies.MYBATIS3));
    }

    private List<HotTag> listHotCharacterTags(String text, Long limit) {
        var statement = select(
                        TagDynamicSqlSupport.content,
                        countDistinct(CharacterInfoDynamicSqlSupport.characterUid)
                                .as("count"))
                .from(TagDynamicSqlSupport.tag, "t")
                .join(CharacterInfoDynamicSqlSupport.characterInfo, "i")
                .on(TagDynamicSqlSupport.referId, isEqualTo(CharacterInfoDynamicSqlSupport.characterUid))
                .join(UserDynamicSqlSupport.user, "u")
                .on(CharacterInfoDynamicSqlSupport.userId, isEqualTo(UserDynamicSqlSupport.userId))
                .join(CharacterBackendDynamicSqlSupport.characterBackend, "cb")
                .on(
                        CharacterInfoDynamicSqlSupport.characterUid,
                        isEqualTo(CharacterBackendDynamicSqlSupport.characterUid))
                .and(CharacterBackendDynamicSqlSupport.isDefault, isEqualTo((byte) 1))
                .join(PromptTaskDynamicSqlSupport.promptTask, "pt")
                .on(CharacterBackendDynamicSqlSupport.chatPromptTaskId, isEqualTo(PromptTaskDynamicSqlSupport.taskId))
                .join(PromptInfoDynamicSqlSupport.promptInfo, "pi")
                .on(PromptTaskDynamicSqlSupport.promptUid, isEqualTo(PromptInfoDynamicSqlSupport.promptUid))
                .leftJoin(AiApiKeyDynamicSqlSupport.aiApiKey, "ak")
                .on(CharacterInfoDynamicSqlSupport.userId, isEqualTo(AiApiKeyDynamicSqlSupport.userId))
                .and(PromptTaskDynamicSqlSupport.apiKeyName, isEqualTo(AiApiKeyDynamicSqlSupport.name))
                .and(AiApiKeyDynamicSqlSupport.enabled, isEqualTo((byte) 1))
                .where(TagDynamicSqlSupport.content, isNotNull())
                .and(TagDynamicSqlSupport.referType, isEqualTo(InfoType.CHARACTER.text()))
                .and(
                        TagDynamicSqlSupport.content,
                        isLike(text).filter(StringUtils::isNotBlank).map(s -> "%" + s + "%"))
                .and(CharacterInfoDynamicSqlSupport.visibility, isEqualTo(Visibility.PUBLIC.text()))
                .and(CharacterInfoDynamicSqlSupport.priority, isGreaterThan(0))
                .and(CharacterInfoDynamicSqlSupport.version, isGreaterThan(0))
                .and(
                        UserDynamicSqlSupport.platform,
                        isNull(),
                        or(UserDynamicSqlSupport.platform, isNotEqualTo("guest")))
                .and(UserDynamicSqlSupport.username, isNotLike("%@guest"))
                .and(
                        PromptTaskDynamicSqlSupport.modelId,
                        isLike("[open_ai]%"),
                        or(PromptTaskDynamicSqlSupport.modelId, isLike("[google_ai]%")),
                        or(PromptTaskDynamicSqlSupport.modelId, isLike("[dash_scope]%")),
                        or(PromptTaskDynamicSqlSupport.modelId, isLike("[ollama]%")))
                .and(
                        PromptTaskDynamicSqlSupport.modelId,
                        isLike("[ollama]%"),
                        or(
                                PromptTaskDynamicSqlSupport.apiKeyValue,
                                isNotNull(),
                                and(PromptTaskDynamicSqlSupport.apiKeyValue, isNotEqualTo(""))),
                        or(AiApiKeyDynamicSqlSupport.id, isNotNull()))
                .and(
                        PromptInfoDynamicSqlSupport.template,
                        isNotNull(),
                        and(PromptInfoDynamicSqlSupport.template, isNotEqualTo("")),
                        or(
                                PromptInfoDynamicSqlSupport.draft,
                                isNotNull(),
                                and(PromptInfoDynamicSqlSupport.draft, isNotEqualTo(""))))
                .groupBy(TagDynamicSqlSupport.content)
                .orderBy(sortColumn("count").descending());
        Optional.ofNullable(limit).filter(l -> l > 0).ifPresent(statement::limit);
        return hotTagMapper.selectHotTags(statement.build().render(RenderingStrategies.MYBATIS3));
    }
}
