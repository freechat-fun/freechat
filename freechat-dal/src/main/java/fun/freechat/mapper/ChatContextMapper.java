package fun.freechat.mapper;

import static fun.freechat.mapper.ChatContextDynamicSqlSupport.*;
import static org.mybatis.dynamic.sql.SqlBuilder.isEqualTo;

import fun.freechat.model.ChatContext;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Result;
import org.apache.ibatis.annotations.ResultMap;
import org.apache.ibatis.annotations.Results;
import org.apache.ibatis.annotations.SelectProvider;
import org.apache.ibatis.type.JdbcType;
import org.mybatis.dynamic.sql.BasicColumn;
import org.mybatis.dynamic.sql.dsl.CountDSLCompleter;
import org.mybatis.dynamic.sql.dsl.DeleteDSLCompleter;
import org.mybatis.dynamic.sql.dsl.SelectDSLCompleter;
import org.mybatis.dynamic.sql.dsl.UpdateDSL;
import org.mybatis.dynamic.sql.dsl.UpdateDSLCompleter;
import org.mybatis.dynamic.sql.select.render.SelectStatementProvider;
import org.mybatis.dynamic.sql.util.SqlProviderAdapter;
import org.mybatis.dynamic.sql.util.mybatis3.CommonCountMapper;
import org.mybatis.dynamic.sql.util.mybatis3.CommonDeleteMapper;
import org.mybatis.dynamic.sql.util.mybatis3.CommonInsertMapper;
import org.mybatis.dynamic.sql.util.mybatis3.CommonUpdateMapper;
import org.mybatis.dynamic.sql.util.mybatis3.MyBatis3Utils;

@Mapper
public interface ChatContextMapper extends CommonCountMapper, CommonDeleteMapper, CommonInsertMapper<ChatContext>, CommonUpdateMapper {
    BasicColumn[] selectList = BasicColumn.columnList(chatId, gmtCreate, gmtModified, gmtRead, chatType, userId, userNickname, backendId, characterNickname, apiKeyName, quota, quotaType, liveApiKeyName, liveApiKeyValue, liveQuota, liveQuotaType, tgUserId, tgChatId, userProfile, about, apiKeyValue, ext);

    @SelectProvider(type=SqlProviderAdapter.class, method="select")
    @Results(id="ChatContextResult", value = {
        @Result(column="chat_id", property="chatId", jdbcType=JdbcType.VARCHAR, id=true),
        @Result(column="gmt_create", property="gmtCreate", jdbcType=JdbcType.TIMESTAMP),
        @Result(column="gmt_modified", property="gmtModified", jdbcType=JdbcType.TIMESTAMP),
        @Result(column="gmt_read", property="gmtRead", jdbcType=JdbcType.TIMESTAMP),
        @Result(column="chat_type", property="chatType", jdbcType=JdbcType.VARCHAR),
        @Result(column="user_id", property="userId", jdbcType=JdbcType.VARCHAR),
        @Result(column="user_nickname", property="userNickname", jdbcType=JdbcType.VARCHAR),
        @Result(column="backend_id", property="backendId", jdbcType=JdbcType.VARCHAR),
        @Result(column="character_nickname", property="characterNickname", jdbcType=JdbcType.VARCHAR),
        @Result(column="api_key_name", property="apiKeyName", jdbcType=JdbcType.VARCHAR),
        @Result(column="quota", property="quota", jdbcType=JdbcType.BIGINT),
        @Result(column="quota_type", property="quotaType", jdbcType=JdbcType.VARCHAR),
        @Result(column="live_api_key_name", property="liveApiKeyName", jdbcType=JdbcType.VARCHAR),
        @Result(column="live_api_key_value", property="liveApiKeyValue", jdbcType=JdbcType.LONGVARCHAR),
        @Result(column="live_quota", property="liveQuota", jdbcType=JdbcType.BIGINT),
        @Result(column="live_quota_type", property="liveQuotaType", jdbcType=JdbcType.VARCHAR),
        @Result(column="tg_user_id", property="tgUserId", jdbcType=JdbcType.BIGINT),
        @Result(column="tg_chat_id", property="tgChatId", jdbcType=JdbcType.BIGINT),
        @Result(column="user_profile", property="userProfile", jdbcType=JdbcType.LONGVARCHAR),
        @Result(column="about", property="about", jdbcType=JdbcType.LONGVARCHAR),
        @Result(column="api_key_value", property="apiKeyValue", jdbcType=JdbcType.LONGVARCHAR),
        @Result(column="ext", property="ext", jdbcType=JdbcType.LONGVARCHAR)
    })
    List<ChatContext> selectMany(SelectStatementProvider selectStatement);

    @SelectProvider(type=SqlProviderAdapter.class, method="select")
    @ResultMap("ChatContextResult")
    Optional<ChatContext> selectOne(SelectStatementProvider selectStatement);

    default long count(CountDSLCompleter completer) {
        return MyBatis3Utils.countFrom(this::count, chatContext, completer);
    }

    default int delete(DeleteDSLCompleter completer) {
        return MyBatis3Utils.deleteFrom(this::delete, chatContext, completer);
    }

    default int deleteByPrimaryKey(String chatId_) {
        return delete(c -> 
            c.where(chatId, isEqualTo(chatId_))
        );
    }

    default int insert(ChatContext row) {
        return MyBatis3Utils.insert(this::insert, row, chatContext, c ->
            c.withMappedColumn(chatId)
            .withMappedColumn(gmtCreate)
            .withMappedColumn(gmtModified)
            .withMappedColumn(gmtRead)
            .withMappedColumn(chatType)
            .withMappedColumn(userId)
            .withMappedColumn(userNickname)
            .withMappedColumn(backendId)
            .withMappedColumn(characterNickname)
            .withMappedColumn(apiKeyName)
            .withMappedColumn(quota)
            .withMappedColumn(quotaType)
            .withMappedColumn(liveApiKeyName)
            .withMappedColumn(liveApiKeyValue)
            .withMappedColumn(liveQuota)
            .withMappedColumn(liveQuotaType)
            .withMappedColumn(tgUserId)
            .withMappedColumn(tgChatId)
            .withMappedColumn(userProfile)
            .withMappedColumn(about)
            .withMappedColumn(apiKeyValue)
            .withMappedColumn(ext)
        );
    }

    default int insertMultiple(Collection<ChatContext> records) {
        return MyBatis3Utils.insertMultiple(this::insertMultiple, records, chatContext, c ->
            c.withMappedColumn(chatId)
            .withMappedColumn(gmtCreate)
            .withMappedColumn(gmtModified)
            .withMappedColumn(gmtRead)
            .withMappedColumn(chatType)
            .withMappedColumn(userId)
            .withMappedColumn(userNickname)
            .withMappedColumn(backendId)
            .withMappedColumn(characterNickname)
            .withMappedColumn(apiKeyName)
            .withMappedColumn(quota)
            .withMappedColumn(quotaType)
            .withMappedColumn(liveApiKeyName)
            .withMappedColumn(liveApiKeyValue)
            .withMappedColumn(liveQuota)
            .withMappedColumn(liveQuotaType)
            .withMappedColumn(tgUserId)
            .withMappedColumn(tgChatId)
            .withMappedColumn(userProfile)
            .withMappedColumn(about)
            .withMappedColumn(apiKeyValue)
            .withMappedColumn(ext)
        );
    }

    default int insertSelective(ChatContext row) {
        return MyBatis3Utils.insert(this::insert, row, chatContext, c ->
            c.withMappedColumnWhenPresent(chatId, row::getChatId)
            .withMappedColumnWhenPresent(gmtCreate, row::getGmtCreate)
            .withMappedColumnWhenPresent(gmtModified, row::getGmtModified)
            .withMappedColumnWhenPresent(gmtRead, row::getGmtRead)
            .withMappedColumnWhenPresent(chatType, row::getChatType)
            .withMappedColumnWhenPresent(userId, row::getUserId)
            .withMappedColumnWhenPresent(userNickname, row::getUserNickname)
            .withMappedColumnWhenPresent(backendId, row::getBackendId)
            .withMappedColumnWhenPresent(characterNickname, row::getCharacterNickname)
            .withMappedColumnWhenPresent(apiKeyName, row::getApiKeyName)
            .withMappedColumnWhenPresent(quota, row::getQuota)
            .withMappedColumnWhenPresent(quotaType, row::getQuotaType)
            .withMappedColumnWhenPresent(liveApiKeyName, row::getLiveApiKeyName)
            .withMappedColumnWhenPresent(liveApiKeyValue, row::getLiveApiKeyValue)
            .withMappedColumnWhenPresent(liveQuota, row::getLiveQuota)
            .withMappedColumnWhenPresent(liveQuotaType, row::getLiveQuotaType)
            .withMappedColumnWhenPresent(tgUserId, row::getTgUserId)
            .withMappedColumnWhenPresent(tgChatId, row::getTgChatId)
            .withMappedColumnWhenPresent(userProfile, row::getUserProfile)
            .withMappedColumnWhenPresent(about, row::getAbout)
            .withMappedColumnWhenPresent(apiKeyValue, row::getApiKeyValue)
            .withMappedColumnWhenPresent(ext, row::getExt)
        );
    }

    default Optional<ChatContext> selectOne(SelectDSLCompleter completer) {
        return MyBatis3Utils.selectOne(this::selectOne, selectList, chatContext, completer);
    }

    default List<ChatContext> select(SelectDSLCompleter completer) {
        return MyBatis3Utils.selectList(this::selectMany, selectList, chatContext, completer);
    }

    default List<ChatContext> selectDistinct(SelectDSLCompleter completer) {
        return MyBatis3Utils.selectDistinct(this::selectMany, selectList, chatContext, completer);
    }

    default Optional<ChatContext> selectByPrimaryKey(String chatId_) {
        return selectOne(c ->
            c.where(chatId, isEqualTo(chatId_))
        );
    }

    default int update(UpdateDSLCompleter completer) {
        return MyBatis3Utils.update(this::update, chatContext, completer);
    }

    static UpdateDSL updateAllColumns(ChatContext row, UpdateDSL dsl) {
        return dsl.set(chatId).equalTo(row::getChatId)
                .set(gmtCreate).equalTo(row::getGmtCreate)
                .set(gmtModified).equalTo(row::getGmtModified)
                .set(gmtRead).equalTo(row::getGmtRead)
                .set(chatType).equalTo(row::getChatType)
                .set(userId).equalTo(row::getUserId)
                .set(userNickname).equalTo(row::getUserNickname)
                .set(backendId).equalTo(row::getBackendId)
                .set(characterNickname).equalTo(row::getCharacterNickname)
                .set(apiKeyName).equalTo(row::getApiKeyName)
                .set(quota).equalTo(row::getQuota)
                .set(quotaType).equalTo(row::getQuotaType)
                .set(liveApiKeyName).equalTo(row::getLiveApiKeyName)
                .set(liveApiKeyValue).equalTo(row::getLiveApiKeyValue)
                .set(liveQuota).equalTo(row::getLiveQuota)
                .set(liveQuotaType).equalTo(row::getLiveQuotaType)
                .set(tgUserId).equalTo(row::getTgUserId)
                .set(tgChatId).equalTo(row::getTgChatId)
                .set(userProfile).equalTo(row::getUserProfile)
                .set(about).equalTo(row::getAbout)
                .set(apiKeyValue).equalTo(row::getApiKeyValue)
                .set(ext).equalTo(row::getExt);
    }

    static UpdateDSL updateSelectiveColumns(ChatContext row, UpdateDSL dsl) {
        return dsl.set(chatId).equalToWhenPresent(row::getChatId)
                .set(gmtCreate).equalToWhenPresent(row::getGmtCreate)
                .set(gmtModified).equalToWhenPresent(row::getGmtModified)
                .set(gmtRead).equalToWhenPresent(row::getGmtRead)
                .set(chatType).equalToWhenPresent(row::getChatType)
                .set(userId).equalToWhenPresent(row::getUserId)
                .set(userNickname).equalToWhenPresent(row::getUserNickname)
                .set(backendId).equalToWhenPresent(row::getBackendId)
                .set(characterNickname).equalToWhenPresent(row::getCharacterNickname)
                .set(apiKeyName).equalToWhenPresent(row::getApiKeyName)
                .set(quota).equalToWhenPresent(row::getQuota)
                .set(quotaType).equalToWhenPresent(row::getQuotaType)
                .set(liveApiKeyName).equalToWhenPresent(row::getLiveApiKeyName)
                .set(liveApiKeyValue).equalToWhenPresent(row::getLiveApiKeyValue)
                .set(liveQuota).equalToWhenPresent(row::getLiveQuota)
                .set(liveQuotaType).equalToWhenPresent(row::getLiveQuotaType)
                .set(tgUserId).equalToWhenPresent(row::getTgUserId)
                .set(tgChatId).equalToWhenPresent(row::getTgChatId)
                .set(userProfile).equalToWhenPresent(row::getUserProfile)
                .set(about).equalToWhenPresent(row::getAbout)
                .set(apiKeyValue).equalToWhenPresent(row::getApiKeyValue)
                .set(ext).equalToWhenPresent(row::getExt);
    }

    default int updateByPrimaryKey(ChatContext row) {
        return update(c ->
            c.set(gmtCreate).equalTo(row::getGmtCreate)
            .set(gmtModified).equalTo(row::getGmtModified)
            .set(gmtRead).equalTo(row::getGmtRead)
            .set(chatType).equalTo(row::getChatType)
            .set(userId).equalTo(row::getUserId)
            .set(userNickname).equalTo(row::getUserNickname)
            .set(backendId).equalTo(row::getBackendId)
            .set(characterNickname).equalTo(row::getCharacterNickname)
            .set(apiKeyName).equalTo(row::getApiKeyName)
            .set(quota).equalTo(row::getQuota)
            .set(quotaType).equalTo(row::getQuotaType)
            .set(liveApiKeyName).equalTo(row::getLiveApiKeyName)
            .set(liveApiKeyValue).equalTo(row::getLiveApiKeyValue)
            .set(liveQuota).equalTo(row::getLiveQuota)
            .set(liveQuotaType).equalTo(row::getLiveQuotaType)
            .set(tgUserId).equalTo(row::getTgUserId)
            .set(tgChatId).equalTo(row::getTgChatId)
            .set(userProfile).equalTo(row::getUserProfile)
            .set(about).equalTo(row::getAbout)
            .set(apiKeyValue).equalTo(row::getApiKeyValue)
            .set(ext).equalTo(row::getExt)
            .where(chatId, isEqualTo(row::getChatId))
        );
    }

    default int updateByPrimaryKeySelective(ChatContext row) {
        return update(c ->
            c.set(gmtCreate).equalToWhenPresent(row::getGmtCreate)
            .set(gmtModified).equalToWhenPresent(row::getGmtModified)
            .set(gmtRead).equalToWhenPresent(row::getGmtRead)
            .set(chatType).equalToWhenPresent(row::getChatType)
            .set(userId).equalToWhenPresent(row::getUserId)
            .set(userNickname).equalToWhenPresent(row::getUserNickname)
            .set(backendId).equalToWhenPresent(row::getBackendId)
            .set(characterNickname).equalToWhenPresent(row::getCharacterNickname)
            .set(apiKeyName).equalToWhenPresent(row::getApiKeyName)
            .set(quota).equalToWhenPresent(row::getQuota)
            .set(quotaType).equalToWhenPresent(row::getQuotaType)
            .set(liveApiKeyName).equalToWhenPresent(row::getLiveApiKeyName)
            .set(liveApiKeyValue).equalToWhenPresent(row::getLiveApiKeyValue)
            .set(liveQuota).equalToWhenPresent(row::getLiveQuota)
            .set(liveQuotaType).equalToWhenPresent(row::getLiveQuotaType)
            .set(tgUserId).equalToWhenPresent(row::getTgUserId)
            .set(tgChatId).equalToWhenPresent(row::getTgChatId)
            .set(userProfile).equalToWhenPresent(row::getUserProfile)
            .set(about).equalToWhenPresent(row::getAbout)
            .set(apiKeyValue).equalToWhenPresent(row::getApiKeyValue)
            .set(ext).equalToWhenPresent(row::getExt)
            .where(chatId, isEqualTo(row::getChatId))
        );
    }
}