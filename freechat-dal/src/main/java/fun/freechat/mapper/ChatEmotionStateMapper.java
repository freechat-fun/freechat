package fun.freechat.mapper;

import static fun.freechat.mapper.ChatEmotionStateDynamicSqlSupport.*;
import static org.mybatis.dynamic.sql.SqlBuilder.isEqualTo;

import fun.freechat.model.ChatEmotionState;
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
public interface ChatEmotionStateMapper extends CommonCountMapper, CommonDeleteMapper, CommonInsertMapper<ChatEmotionState>, CommonUpdateMapper {
    BasicColumn[] selectList = BasicColumn.columnList(chatId, backendId, roleProfileId, generation, version, turnIndex, lastCommittedMessageId, lastRequestId, lastTurnAt, postDopamine, postCortisol, postOxytocin, postArousal, postAttachmentGap, postSelfWorth, displayDopamine, displayCortisol, displayOxytocin, displayArousal, displayAttachmentGap, displaySelfWorth, bondIntimacy, guardedness, romanticPull, primaryImbalanceKey, tensionEnergy, activeDriveCode, boundaryGuardLevel, guidanceLang, lastEncodeStatus, safetyIntercepted, interceptReason, gmtCreate, gmtModified, displayExplanation, stimulusInterpretation);

    @SelectProvider(type=SqlProviderAdapter.class, method="select")
    @Results(id="ChatEmotionStateResult", value = {
        @Result(column="chat_id", property="chatId", jdbcType=JdbcType.VARCHAR, id=true),
        @Result(column="backend_id", property="backendId", jdbcType=JdbcType.VARCHAR),
        @Result(column="role_profile_id", property="roleProfileId", jdbcType=JdbcType.VARCHAR),
        @Result(column="generation", property="generation", jdbcType=JdbcType.BIGINT),
        @Result(column="version", property="version", jdbcType=JdbcType.BIGINT),
        @Result(column="turn_index", property="turnIndex", jdbcType=JdbcType.INTEGER),
        @Result(column="last_committed_message_id", property="lastCommittedMessageId", jdbcType=JdbcType.BIGINT),
        @Result(column="last_request_id", property="lastRequestId", jdbcType=JdbcType.VARCHAR),
        @Result(column="last_turn_at", property="lastTurnAt", jdbcType=JdbcType.TIMESTAMP),
        @Result(column="post_dopamine", property="postDopamine", jdbcType=JdbcType.DECIMAL),
        @Result(column="post_cortisol", property="postCortisol", jdbcType=JdbcType.DECIMAL),
        @Result(column="post_oxytocin", property="postOxytocin", jdbcType=JdbcType.DECIMAL),
        @Result(column="post_arousal", property="postArousal", jdbcType=JdbcType.DECIMAL),
        @Result(column="post_attachment_gap", property="postAttachmentGap", jdbcType=JdbcType.DECIMAL),
        @Result(column="post_self_worth", property="postSelfWorth", jdbcType=JdbcType.DECIMAL),
        @Result(column="display_dopamine", property="displayDopamine", jdbcType=JdbcType.DECIMAL),
        @Result(column="display_cortisol", property="displayCortisol", jdbcType=JdbcType.DECIMAL),
        @Result(column="display_oxytocin", property="displayOxytocin", jdbcType=JdbcType.DECIMAL),
        @Result(column="display_arousal", property="displayArousal", jdbcType=JdbcType.DECIMAL),
        @Result(column="display_attachment_gap", property="displayAttachmentGap", jdbcType=JdbcType.DECIMAL),
        @Result(column="display_self_worth", property="displaySelfWorth", jdbcType=JdbcType.DECIMAL),
        @Result(column="bond_intimacy", property="bondIntimacy", jdbcType=JdbcType.DECIMAL),
        @Result(column="guardedness", property="guardedness", jdbcType=JdbcType.DECIMAL),
        @Result(column="romantic_pull", property="romanticPull", jdbcType=JdbcType.DECIMAL),
        @Result(column="primary_imbalance_key", property="primaryImbalanceKey", jdbcType=JdbcType.VARCHAR),
        @Result(column="tension_energy", property="tensionEnergy", jdbcType=JdbcType.DECIMAL),
        @Result(column="active_drive_code", property="activeDriveCode", jdbcType=JdbcType.VARCHAR),
        @Result(column="boundary_guard_level", property="boundaryGuardLevel", jdbcType=JdbcType.VARCHAR),
        @Result(column="guidance_lang", property="guidanceLang", jdbcType=JdbcType.VARCHAR),
        @Result(column="last_encode_status", property="lastEncodeStatus", jdbcType=JdbcType.VARCHAR),
        @Result(column="safety_intercepted", property="safetyIntercepted", jdbcType=JdbcType.TINYINT),
        @Result(column="intercept_reason", property="interceptReason", jdbcType=JdbcType.VARCHAR),
        @Result(column="gmt_create", property="gmtCreate", jdbcType=JdbcType.TIMESTAMP),
        @Result(column="gmt_modified", property="gmtModified", jdbcType=JdbcType.TIMESTAMP),
        @Result(column="display_explanation", property="displayExplanation", jdbcType=JdbcType.LONGVARCHAR),
        @Result(column="stimulus_interpretation", property="stimulusInterpretation", jdbcType=JdbcType.LONGVARCHAR)
    })
    List<ChatEmotionState> selectMany(SelectStatementProvider selectStatement);

    @SelectProvider(type=SqlProviderAdapter.class, method="select")
    @ResultMap("ChatEmotionStateResult")
    Optional<ChatEmotionState> selectOne(SelectStatementProvider selectStatement);

    default long count(CountDSLCompleter completer) {
        return MyBatis3Utils.countFrom(this::count, chatEmotionState, completer);
    }

    default int delete(DeleteDSLCompleter completer) {
        return MyBatis3Utils.deleteFrom(this::delete, chatEmotionState, completer);
    }

    default int deleteByPrimaryKey(String chatId_) {
        return delete(c -> 
            c.where(chatId, isEqualTo(chatId_))
        );
    }

    default int insert(ChatEmotionState row) {
        return MyBatis3Utils.insert(this::insert, row, chatEmotionState, c ->
            c.withMappedColumn(chatId)
            .withMappedColumn(backendId)
            .withMappedColumn(roleProfileId)
            .withMappedColumn(generation)
            .withMappedColumn(version)
            .withMappedColumn(turnIndex)
            .withMappedColumn(lastCommittedMessageId)
            .withMappedColumn(lastRequestId)
            .withMappedColumn(lastTurnAt)
            .withMappedColumn(postDopamine)
            .withMappedColumn(postCortisol)
            .withMappedColumn(postOxytocin)
            .withMappedColumn(postArousal)
            .withMappedColumn(postAttachmentGap)
            .withMappedColumn(postSelfWorth)
            .withMappedColumn(displayDopamine)
            .withMappedColumn(displayCortisol)
            .withMappedColumn(displayOxytocin)
            .withMappedColumn(displayArousal)
            .withMappedColumn(displayAttachmentGap)
            .withMappedColumn(displaySelfWorth)
            .withMappedColumn(bondIntimacy)
            .withMappedColumn(guardedness)
            .withMappedColumn(romanticPull)
            .withMappedColumn(primaryImbalanceKey)
            .withMappedColumn(tensionEnergy)
            .withMappedColumn(activeDriveCode)
            .withMappedColumn(boundaryGuardLevel)
            .withMappedColumn(guidanceLang)
            .withMappedColumn(lastEncodeStatus)
            .withMappedColumn(safetyIntercepted)
            .withMappedColumn(interceptReason)
            .withMappedColumn(gmtCreate)
            .withMappedColumn(gmtModified)
            .withMappedColumn(displayExplanation)
            .withMappedColumn(stimulusInterpretation)
        );
    }

    default int insertMultiple(Collection<ChatEmotionState> records) {
        return MyBatis3Utils.insertMultiple(this::insertMultiple, records, chatEmotionState, c ->
            c.withMappedColumn(chatId)
            .withMappedColumn(backendId)
            .withMappedColumn(roleProfileId)
            .withMappedColumn(generation)
            .withMappedColumn(version)
            .withMappedColumn(turnIndex)
            .withMappedColumn(lastCommittedMessageId)
            .withMappedColumn(lastRequestId)
            .withMappedColumn(lastTurnAt)
            .withMappedColumn(postDopamine)
            .withMappedColumn(postCortisol)
            .withMappedColumn(postOxytocin)
            .withMappedColumn(postArousal)
            .withMappedColumn(postAttachmentGap)
            .withMappedColumn(postSelfWorth)
            .withMappedColumn(displayDopamine)
            .withMappedColumn(displayCortisol)
            .withMappedColumn(displayOxytocin)
            .withMappedColumn(displayArousal)
            .withMappedColumn(displayAttachmentGap)
            .withMappedColumn(displaySelfWorth)
            .withMappedColumn(bondIntimacy)
            .withMappedColumn(guardedness)
            .withMappedColumn(romanticPull)
            .withMappedColumn(primaryImbalanceKey)
            .withMappedColumn(tensionEnergy)
            .withMappedColumn(activeDriveCode)
            .withMappedColumn(boundaryGuardLevel)
            .withMappedColumn(guidanceLang)
            .withMappedColumn(lastEncodeStatus)
            .withMappedColumn(safetyIntercepted)
            .withMappedColumn(interceptReason)
            .withMappedColumn(gmtCreate)
            .withMappedColumn(gmtModified)
            .withMappedColumn(displayExplanation)
            .withMappedColumn(stimulusInterpretation)
        );
    }

    default int insertSelective(ChatEmotionState row) {
        return MyBatis3Utils.insert(this::insert, row, chatEmotionState, c ->
            c.withMappedColumnWhenPresent(chatId, row::getChatId)
            .withMappedColumnWhenPresent(backendId, row::getBackendId)
            .withMappedColumnWhenPresent(roleProfileId, row::getRoleProfileId)
            .withMappedColumnWhenPresent(generation, row::getGeneration)
            .withMappedColumnWhenPresent(version, row::getVersion)
            .withMappedColumnWhenPresent(turnIndex, row::getTurnIndex)
            .withMappedColumnWhenPresent(lastCommittedMessageId, row::getLastCommittedMessageId)
            .withMappedColumnWhenPresent(lastRequestId, row::getLastRequestId)
            .withMappedColumnWhenPresent(lastTurnAt, row::getLastTurnAt)
            .withMappedColumnWhenPresent(postDopamine, row::getPostDopamine)
            .withMappedColumnWhenPresent(postCortisol, row::getPostCortisol)
            .withMappedColumnWhenPresent(postOxytocin, row::getPostOxytocin)
            .withMappedColumnWhenPresent(postArousal, row::getPostArousal)
            .withMappedColumnWhenPresent(postAttachmentGap, row::getPostAttachmentGap)
            .withMappedColumnWhenPresent(postSelfWorth, row::getPostSelfWorth)
            .withMappedColumnWhenPresent(displayDopamine, row::getDisplayDopamine)
            .withMappedColumnWhenPresent(displayCortisol, row::getDisplayCortisol)
            .withMappedColumnWhenPresent(displayOxytocin, row::getDisplayOxytocin)
            .withMappedColumnWhenPresent(displayArousal, row::getDisplayArousal)
            .withMappedColumnWhenPresent(displayAttachmentGap, row::getDisplayAttachmentGap)
            .withMappedColumnWhenPresent(displaySelfWorth, row::getDisplaySelfWorth)
            .withMappedColumnWhenPresent(bondIntimacy, row::getBondIntimacy)
            .withMappedColumnWhenPresent(guardedness, row::getGuardedness)
            .withMappedColumnWhenPresent(romanticPull, row::getRomanticPull)
            .withMappedColumnWhenPresent(primaryImbalanceKey, row::getPrimaryImbalanceKey)
            .withMappedColumnWhenPresent(tensionEnergy, row::getTensionEnergy)
            .withMappedColumnWhenPresent(activeDriveCode, row::getActiveDriveCode)
            .withMappedColumnWhenPresent(boundaryGuardLevel, row::getBoundaryGuardLevel)
            .withMappedColumnWhenPresent(guidanceLang, row::getGuidanceLang)
            .withMappedColumnWhenPresent(lastEncodeStatus, row::getLastEncodeStatus)
            .withMappedColumnWhenPresent(safetyIntercepted, row::getSafetyIntercepted)
            .withMappedColumnWhenPresent(interceptReason, row::getInterceptReason)
            .withMappedColumnWhenPresent(gmtCreate, row::getGmtCreate)
            .withMappedColumnWhenPresent(gmtModified, row::getGmtModified)
            .withMappedColumnWhenPresent(displayExplanation, row::getDisplayExplanation)
            .withMappedColumnWhenPresent(stimulusInterpretation, row::getStimulusInterpretation)
        );
    }

    default Optional<ChatEmotionState> selectOne(SelectDSLCompleter completer) {
        return MyBatis3Utils.selectOne(this::selectOne, selectList, chatEmotionState, completer);
    }

    default List<ChatEmotionState> select(SelectDSLCompleter completer) {
        return MyBatis3Utils.selectList(this::selectMany, selectList, chatEmotionState, completer);
    }

    default List<ChatEmotionState> selectDistinct(SelectDSLCompleter completer) {
        return MyBatis3Utils.selectDistinct(this::selectMany, selectList, chatEmotionState, completer);
    }

    default Optional<ChatEmotionState> selectByPrimaryKey(String chatId_) {
        return selectOne(c ->
            c.where(chatId, isEqualTo(chatId_))
        );
    }

    default int update(UpdateDSLCompleter completer) {
        return MyBatis3Utils.update(this::update, chatEmotionState, completer);
    }

    static UpdateDSL updateAllColumns(ChatEmotionState row, UpdateDSL dsl) {
        return dsl.set(chatId).equalTo(row::getChatId)
                .set(backendId).equalTo(row::getBackendId)
                .set(roleProfileId).equalTo(row::getRoleProfileId)
                .set(generation).equalTo(row::getGeneration)
                .set(version).equalTo(row::getVersion)
                .set(turnIndex).equalTo(row::getTurnIndex)
                .set(lastCommittedMessageId).equalTo(row::getLastCommittedMessageId)
                .set(lastRequestId).equalTo(row::getLastRequestId)
                .set(lastTurnAt).equalTo(row::getLastTurnAt)
                .set(postDopamine).equalTo(row::getPostDopamine)
                .set(postCortisol).equalTo(row::getPostCortisol)
                .set(postOxytocin).equalTo(row::getPostOxytocin)
                .set(postArousal).equalTo(row::getPostArousal)
                .set(postAttachmentGap).equalTo(row::getPostAttachmentGap)
                .set(postSelfWorth).equalTo(row::getPostSelfWorth)
                .set(displayDopamine).equalTo(row::getDisplayDopamine)
                .set(displayCortisol).equalTo(row::getDisplayCortisol)
                .set(displayOxytocin).equalTo(row::getDisplayOxytocin)
                .set(displayArousal).equalTo(row::getDisplayArousal)
                .set(displayAttachmentGap).equalTo(row::getDisplayAttachmentGap)
                .set(displaySelfWorth).equalTo(row::getDisplaySelfWorth)
                .set(bondIntimacy).equalTo(row::getBondIntimacy)
                .set(guardedness).equalTo(row::getGuardedness)
                .set(romanticPull).equalTo(row::getRomanticPull)
                .set(primaryImbalanceKey).equalTo(row::getPrimaryImbalanceKey)
                .set(tensionEnergy).equalTo(row::getTensionEnergy)
                .set(activeDriveCode).equalTo(row::getActiveDriveCode)
                .set(boundaryGuardLevel).equalTo(row::getBoundaryGuardLevel)
                .set(guidanceLang).equalTo(row::getGuidanceLang)
                .set(lastEncodeStatus).equalTo(row::getLastEncodeStatus)
                .set(safetyIntercepted).equalTo(row::getSafetyIntercepted)
                .set(interceptReason).equalTo(row::getInterceptReason)
                .set(gmtCreate).equalTo(row::getGmtCreate)
                .set(gmtModified).equalTo(row::getGmtModified)
                .set(displayExplanation).equalTo(row::getDisplayExplanation)
                .set(stimulusInterpretation).equalTo(row::getStimulusInterpretation);
    }

    static UpdateDSL updateSelectiveColumns(ChatEmotionState row, UpdateDSL dsl) {
        return dsl.set(chatId).equalToWhenPresent(row::getChatId)
                .set(backendId).equalToWhenPresent(row::getBackendId)
                .set(roleProfileId).equalToWhenPresent(row::getRoleProfileId)
                .set(generation).equalToWhenPresent(row::getGeneration)
                .set(version).equalToWhenPresent(row::getVersion)
                .set(turnIndex).equalToWhenPresent(row::getTurnIndex)
                .set(lastCommittedMessageId).equalToWhenPresent(row::getLastCommittedMessageId)
                .set(lastRequestId).equalToWhenPresent(row::getLastRequestId)
                .set(lastTurnAt).equalToWhenPresent(row::getLastTurnAt)
                .set(postDopamine).equalToWhenPresent(row::getPostDopamine)
                .set(postCortisol).equalToWhenPresent(row::getPostCortisol)
                .set(postOxytocin).equalToWhenPresent(row::getPostOxytocin)
                .set(postArousal).equalToWhenPresent(row::getPostArousal)
                .set(postAttachmentGap).equalToWhenPresent(row::getPostAttachmentGap)
                .set(postSelfWorth).equalToWhenPresent(row::getPostSelfWorth)
                .set(displayDopamine).equalToWhenPresent(row::getDisplayDopamine)
                .set(displayCortisol).equalToWhenPresent(row::getDisplayCortisol)
                .set(displayOxytocin).equalToWhenPresent(row::getDisplayOxytocin)
                .set(displayArousal).equalToWhenPresent(row::getDisplayArousal)
                .set(displayAttachmentGap).equalToWhenPresent(row::getDisplayAttachmentGap)
                .set(displaySelfWorth).equalToWhenPresent(row::getDisplaySelfWorth)
                .set(bondIntimacy).equalToWhenPresent(row::getBondIntimacy)
                .set(guardedness).equalToWhenPresent(row::getGuardedness)
                .set(romanticPull).equalToWhenPresent(row::getRomanticPull)
                .set(primaryImbalanceKey).equalToWhenPresent(row::getPrimaryImbalanceKey)
                .set(tensionEnergy).equalToWhenPresent(row::getTensionEnergy)
                .set(activeDriveCode).equalToWhenPresent(row::getActiveDriveCode)
                .set(boundaryGuardLevel).equalToWhenPresent(row::getBoundaryGuardLevel)
                .set(guidanceLang).equalToWhenPresent(row::getGuidanceLang)
                .set(lastEncodeStatus).equalToWhenPresent(row::getLastEncodeStatus)
                .set(safetyIntercepted).equalToWhenPresent(row::getSafetyIntercepted)
                .set(interceptReason).equalToWhenPresent(row::getInterceptReason)
                .set(gmtCreate).equalToWhenPresent(row::getGmtCreate)
                .set(gmtModified).equalToWhenPresent(row::getGmtModified)
                .set(displayExplanation).equalToWhenPresent(row::getDisplayExplanation)
                .set(stimulusInterpretation).equalToWhenPresent(row::getStimulusInterpretation);
    }

    default int updateByPrimaryKey(ChatEmotionState row) {
        return update(c ->
            c.set(backendId).equalTo(row::getBackendId)
            .set(roleProfileId).equalTo(row::getRoleProfileId)
            .set(generation).equalTo(row::getGeneration)
            .set(version).equalTo(row::getVersion)
            .set(turnIndex).equalTo(row::getTurnIndex)
            .set(lastCommittedMessageId).equalTo(row::getLastCommittedMessageId)
            .set(lastRequestId).equalTo(row::getLastRequestId)
            .set(lastTurnAt).equalTo(row::getLastTurnAt)
            .set(postDopamine).equalTo(row::getPostDopamine)
            .set(postCortisol).equalTo(row::getPostCortisol)
            .set(postOxytocin).equalTo(row::getPostOxytocin)
            .set(postArousal).equalTo(row::getPostArousal)
            .set(postAttachmentGap).equalTo(row::getPostAttachmentGap)
            .set(postSelfWorth).equalTo(row::getPostSelfWorth)
            .set(displayDopamine).equalTo(row::getDisplayDopamine)
            .set(displayCortisol).equalTo(row::getDisplayCortisol)
            .set(displayOxytocin).equalTo(row::getDisplayOxytocin)
            .set(displayArousal).equalTo(row::getDisplayArousal)
            .set(displayAttachmentGap).equalTo(row::getDisplayAttachmentGap)
            .set(displaySelfWorth).equalTo(row::getDisplaySelfWorth)
            .set(bondIntimacy).equalTo(row::getBondIntimacy)
            .set(guardedness).equalTo(row::getGuardedness)
            .set(romanticPull).equalTo(row::getRomanticPull)
            .set(primaryImbalanceKey).equalTo(row::getPrimaryImbalanceKey)
            .set(tensionEnergy).equalTo(row::getTensionEnergy)
            .set(activeDriveCode).equalTo(row::getActiveDriveCode)
            .set(boundaryGuardLevel).equalTo(row::getBoundaryGuardLevel)
            .set(guidanceLang).equalTo(row::getGuidanceLang)
            .set(lastEncodeStatus).equalTo(row::getLastEncodeStatus)
            .set(safetyIntercepted).equalTo(row::getSafetyIntercepted)
            .set(interceptReason).equalTo(row::getInterceptReason)
            .set(gmtCreate).equalTo(row::getGmtCreate)
            .set(gmtModified).equalTo(row::getGmtModified)
            .set(displayExplanation).equalTo(row::getDisplayExplanation)
            .set(stimulusInterpretation).equalTo(row::getStimulusInterpretation)
            .where(chatId, isEqualTo(row::getChatId))
        );
    }

    default int updateByPrimaryKeySelective(ChatEmotionState row) {
        return update(c ->
            c.set(backendId).equalToWhenPresent(row::getBackendId)
            .set(roleProfileId).equalToWhenPresent(row::getRoleProfileId)
            .set(generation).equalToWhenPresent(row::getGeneration)
            .set(version).equalToWhenPresent(row::getVersion)
            .set(turnIndex).equalToWhenPresent(row::getTurnIndex)
            .set(lastCommittedMessageId).equalToWhenPresent(row::getLastCommittedMessageId)
            .set(lastRequestId).equalToWhenPresent(row::getLastRequestId)
            .set(lastTurnAt).equalToWhenPresent(row::getLastTurnAt)
            .set(postDopamine).equalToWhenPresent(row::getPostDopamine)
            .set(postCortisol).equalToWhenPresent(row::getPostCortisol)
            .set(postOxytocin).equalToWhenPresent(row::getPostOxytocin)
            .set(postArousal).equalToWhenPresent(row::getPostArousal)
            .set(postAttachmentGap).equalToWhenPresent(row::getPostAttachmentGap)
            .set(postSelfWorth).equalToWhenPresent(row::getPostSelfWorth)
            .set(displayDopamine).equalToWhenPresent(row::getDisplayDopamine)
            .set(displayCortisol).equalToWhenPresent(row::getDisplayCortisol)
            .set(displayOxytocin).equalToWhenPresent(row::getDisplayOxytocin)
            .set(displayArousal).equalToWhenPresent(row::getDisplayArousal)
            .set(displayAttachmentGap).equalToWhenPresent(row::getDisplayAttachmentGap)
            .set(displaySelfWorth).equalToWhenPresent(row::getDisplaySelfWorth)
            .set(bondIntimacy).equalToWhenPresent(row::getBondIntimacy)
            .set(guardedness).equalToWhenPresent(row::getGuardedness)
            .set(romanticPull).equalToWhenPresent(row::getRomanticPull)
            .set(primaryImbalanceKey).equalToWhenPresent(row::getPrimaryImbalanceKey)
            .set(tensionEnergy).equalToWhenPresent(row::getTensionEnergy)
            .set(activeDriveCode).equalToWhenPresent(row::getActiveDriveCode)
            .set(boundaryGuardLevel).equalToWhenPresent(row::getBoundaryGuardLevel)
            .set(guidanceLang).equalToWhenPresent(row::getGuidanceLang)
            .set(lastEncodeStatus).equalToWhenPresent(row::getLastEncodeStatus)
            .set(safetyIntercepted).equalToWhenPresent(row::getSafetyIntercepted)
            .set(interceptReason).equalToWhenPresent(row::getInterceptReason)
            .set(gmtCreate).equalToWhenPresent(row::getGmtCreate)
            .set(gmtModified).equalToWhenPresent(row::getGmtModified)
            .set(displayExplanation).equalToWhenPresent(row::getDisplayExplanation)
            .set(stimulusInterpretation).equalToWhenPresent(row::getStimulusInterpretation)
            .where(chatId, isEqualTo(row::getChatId))
        );
    }
}