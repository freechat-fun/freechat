package fun.freechat.mapper;

import static fun.freechat.mapper.ChatEmotionHistoryDynamicSqlSupport.*;
import static org.mybatis.dynamic.sql.SqlBuilder.isEqualTo;

import fun.freechat.model.ChatEmotionHistory;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.InsertProvider;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Result;
import org.apache.ibatis.annotations.ResultMap;
import org.apache.ibatis.annotations.Results;
import org.apache.ibatis.annotations.SelectKey;
import org.apache.ibatis.annotations.SelectProvider;
import org.apache.ibatis.type.JdbcType;
import org.mybatis.dynamic.sql.BasicColumn;
import org.mybatis.dynamic.sql.dsl.CountDSLCompleter;
import org.mybatis.dynamic.sql.dsl.DeleteDSLCompleter;
import org.mybatis.dynamic.sql.dsl.SelectDSLCompleter;
import org.mybatis.dynamic.sql.dsl.UpdateDSL;
import org.mybatis.dynamic.sql.dsl.UpdateDSLCompleter;
import org.mybatis.dynamic.sql.insert.render.InsertStatementProvider;
import org.mybatis.dynamic.sql.select.render.SelectStatementProvider;
import org.mybatis.dynamic.sql.util.SqlProviderAdapter;
import org.mybatis.dynamic.sql.util.mybatis3.CommonCountMapper;
import org.mybatis.dynamic.sql.util.mybatis3.CommonDeleteMapper;
import org.mybatis.dynamic.sql.util.mybatis3.CommonUpdateMapper;
import org.mybatis.dynamic.sql.util.mybatis3.MyBatis3Utils;

@Mapper
public interface ChatEmotionHistoryMapper extends CommonCountMapper, CommonDeleteMapper, CommonUpdateMapper {
    BasicColumn[] selectList = BasicColumn.columnList(id, chatId, generation, turnIndex, chatHistoryId, requestId, active, roleProfileId, turnAt, hoursSinceLast, encodeStatus, relationalOxytocinBoost, primaryImbalanceKey, tensionEnergy, activeDriveCode, boundaryGuardLevel, catharsisRelief, safetyIntercepted, interceptReason, decisionModelId, decisionLatencyMs, guidanceLang, gmtCreate, stateBeforeJson, stateDecayJson, stimulusJson, stateFastAfterJson, stateAfterJson, statePostReplyJson, driftJson, relationalBeforeJson, relationalAfterJson, displayExplanation, stimulusInterpretation);

    @InsertProvider(type=SqlProviderAdapter.class, method="insert")
    @SelectKey(statement="SELECT LAST_INSERT_ID()", keyProperty="row.id", before=false, resultType=Long.class)
    int insert(InsertStatementProvider<ChatEmotionHistory> insertStatement);

    @SelectProvider(type=SqlProviderAdapter.class, method="select")
    @Results(id="ChatEmotionHistoryResult", value = {
        @Result(column="id", property="id", jdbcType=JdbcType.BIGINT, id=true),
        @Result(column="chat_id", property="chatId", jdbcType=JdbcType.VARCHAR),
        @Result(column="generation", property="generation", jdbcType=JdbcType.BIGINT),
        @Result(column="turn_index", property="turnIndex", jdbcType=JdbcType.INTEGER),
        @Result(column="chat_history_id", property="chatHistoryId", jdbcType=JdbcType.BIGINT),
        @Result(column="request_id", property="requestId", jdbcType=JdbcType.VARCHAR),
        @Result(column="active", property="active", jdbcType=JdbcType.TINYINT),
        @Result(column="role_profile_id", property="roleProfileId", jdbcType=JdbcType.VARCHAR),
        @Result(column="turn_at", property="turnAt", jdbcType=JdbcType.TIMESTAMP),
        @Result(column="hours_since_last", property="hoursSinceLast", jdbcType=JdbcType.DECIMAL),
        @Result(column="encode_status", property="encodeStatus", jdbcType=JdbcType.VARCHAR),
        @Result(column="relational_oxytocin_boost", property="relationalOxytocinBoost", jdbcType=JdbcType.DECIMAL),
        @Result(column="primary_imbalance_key", property="primaryImbalanceKey", jdbcType=JdbcType.VARCHAR),
        @Result(column="tension_energy", property="tensionEnergy", jdbcType=JdbcType.DECIMAL),
        @Result(column="active_drive_code", property="activeDriveCode", jdbcType=JdbcType.VARCHAR),
        @Result(column="boundary_guard_level", property="boundaryGuardLevel", jdbcType=JdbcType.VARCHAR),
        @Result(column="catharsis_relief", property="catharsisRelief", jdbcType=JdbcType.DECIMAL),
        @Result(column="safety_intercepted", property="safetyIntercepted", jdbcType=JdbcType.TINYINT),
        @Result(column="intercept_reason", property="interceptReason", jdbcType=JdbcType.VARCHAR),
        @Result(column="decision_model_id", property="decisionModelId", jdbcType=JdbcType.VARCHAR),
        @Result(column="decision_latency_ms", property="decisionLatencyMs", jdbcType=JdbcType.INTEGER),
        @Result(column="guidance_lang", property="guidanceLang", jdbcType=JdbcType.VARCHAR),
        @Result(column="gmt_create", property="gmtCreate", jdbcType=JdbcType.TIMESTAMP),
        @Result(column="state_before_json", property="stateBeforeJson", jdbcType=JdbcType.LONGVARCHAR),
        @Result(column="state_decay_json", property="stateDecayJson", jdbcType=JdbcType.LONGVARCHAR),
        @Result(column="stimulus_json", property="stimulusJson", jdbcType=JdbcType.LONGVARCHAR),
        @Result(column="state_fast_after_json", property="stateFastAfterJson", jdbcType=JdbcType.LONGVARCHAR),
        @Result(column="state_after_json", property="stateAfterJson", jdbcType=JdbcType.LONGVARCHAR),
        @Result(column="state_post_reply_json", property="statePostReplyJson", jdbcType=JdbcType.LONGVARCHAR),
        @Result(column="drift_json", property="driftJson", jdbcType=JdbcType.LONGVARCHAR),
        @Result(column="relational_before_json", property="relationalBeforeJson", jdbcType=JdbcType.LONGVARCHAR),
        @Result(column="relational_after_json", property="relationalAfterJson", jdbcType=JdbcType.LONGVARCHAR),
        @Result(column="display_explanation", property="displayExplanation", jdbcType=JdbcType.LONGVARCHAR),
        @Result(column="stimulus_interpretation", property="stimulusInterpretation", jdbcType=JdbcType.LONGVARCHAR)
    })
    List<ChatEmotionHistory> selectMany(SelectStatementProvider selectStatement);

    @SelectProvider(type=SqlProviderAdapter.class, method="select")
    @ResultMap("ChatEmotionHistoryResult")
    Optional<ChatEmotionHistory> selectOne(SelectStatementProvider selectStatement);

    default long count(CountDSLCompleter completer) {
        return MyBatis3Utils.countFrom(this::count, chatEmotionHistory, completer);
    }

    default int delete(DeleteDSLCompleter completer) {
        return MyBatis3Utils.deleteFrom(this::delete, chatEmotionHistory, completer);
    }

    default int deleteByPrimaryKey(Long id_) {
        return delete(c -> 
            c.where(id, isEqualTo(id_))
        );
    }

    default int insert(ChatEmotionHistory row) {
        return MyBatis3Utils.insert(this::insert, row, chatEmotionHistory, c ->
            c.withMappedColumn(chatId)
            .withMappedColumn(generation)
            .withMappedColumn(turnIndex)
            .withMappedColumn(chatHistoryId)
            .withMappedColumn(requestId)
            .withMappedColumn(active)
            .withMappedColumn(roleProfileId)
            .withMappedColumn(turnAt)
            .withMappedColumn(hoursSinceLast)
            .withMappedColumn(encodeStatus)
            .withMappedColumn(relationalOxytocinBoost)
            .withMappedColumn(primaryImbalanceKey)
            .withMappedColumn(tensionEnergy)
            .withMappedColumn(activeDriveCode)
            .withMappedColumn(boundaryGuardLevel)
            .withMappedColumn(catharsisRelief)
            .withMappedColumn(safetyIntercepted)
            .withMappedColumn(interceptReason)
            .withMappedColumn(decisionModelId)
            .withMappedColumn(decisionLatencyMs)
            .withMappedColumn(guidanceLang)
            .withMappedColumn(gmtCreate)
            .withMappedColumn(stateBeforeJson)
            .withMappedColumn(stateDecayJson)
            .withMappedColumn(stimulusJson)
            .withMappedColumn(stateFastAfterJson)
            .withMappedColumn(stateAfterJson)
            .withMappedColumn(statePostReplyJson)
            .withMappedColumn(driftJson)
            .withMappedColumn(relationalBeforeJson)
            .withMappedColumn(relationalAfterJson)
            .withMappedColumn(displayExplanation)
            .withMappedColumn(stimulusInterpretation)
        );
    }

    default int insertSelective(ChatEmotionHistory row) {
        return MyBatis3Utils.insert(this::insert, row, chatEmotionHistory, c ->
            c.withMappedColumnWhenPresent(chatId, row::getChatId)
            .withMappedColumnWhenPresent(generation, row::getGeneration)
            .withMappedColumnWhenPresent(turnIndex, row::getTurnIndex)
            .withMappedColumnWhenPresent(chatHistoryId, row::getChatHistoryId)
            .withMappedColumnWhenPresent(requestId, row::getRequestId)
            .withMappedColumnWhenPresent(active, row::getActive)
            .withMappedColumnWhenPresent(roleProfileId, row::getRoleProfileId)
            .withMappedColumnWhenPresent(turnAt, row::getTurnAt)
            .withMappedColumnWhenPresent(hoursSinceLast, row::getHoursSinceLast)
            .withMappedColumnWhenPresent(encodeStatus, row::getEncodeStatus)
            .withMappedColumnWhenPresent(relationalOxytocinBoost, row::getRelationalOxytocinBoost)
            .withMappedColumnWhenPresent(primaryImbalanceKey, row::getPrimaryImbalanceKey)
            .withMappedColumnWhenPresent(tensionEnergy, row::getTensionEnergy)
            .withMappedColumnWhenPresent(activeDriveCode, row::getActiveDriveCode)
            .withMappedColumnWhenPresent(boundaryGuardLevel, row::getBoundaryGuardLevel)
            .withMappedColumnWhenPresent(catharsisRelief, row::getCatharsisRelief)
            .withMappedColumnWhenPresent(safetyIntercepted, row::getSafetyIntercepted)
            .withMappedColumnWhenPresent(interceptReason, row::getInterceptReason)
            .withMappedColumnWhenPresent(decisionModelId, row::getDecisionModelId)
            .withMappedColumnWhenPresent(decisionLatencyMs, row::getDecisionLatencyMs)
            .withMappedColumnWhenPresent(guidanceLang, row::getGuidanceLang)
            .withMappedColumnWhenPresent(gmtCreate, row::getGmtCreate)
            .withMappedColumnWhenPresent(stateBeforeJson, row::getStateBeforeJson)
            .withMappedColumnWhenPresent(stateDecayJson, row::getStateDecayJson)
            .withMappedColumnWhenPresent(stimulusJson, row::getStimulusJson)
            .withMappedColumnWhenPresent(stateFastAfterJson, row::getStateFastAfterJson)
            .withMappedColumnWhenPresent(stateAfterJson, row::getStateAfterJson)
            .withMappedColumnWhenPresent(statePostReplyJson, row::getStatePostReplyJson)
            .withMappedColumnWhenPresent(driftJson, row::getDriftJson)
            .withMappedColumnWhenPresent(relationalBeforeJson, row::getRelationalBeforeJson)
            .withMappedColumnWhenPresent(relationalAfterJson, row::getRelationalAfterJson)
            .withMappedColumnWhenPresent(displayExplanation, row::getDisplayExplanation)
            .withMappedColumnWhenPresent(stimulusInterpretation, row::getStimulusInterpretation)
        );
    }

    default Optional<ChatEmotionHistory> selectOne(SelectDSLCompleter completer) {
        return MyBatis3Utils.selectOne(this::selectOne, selectList, chatEmotionHistory, completer);
    }

    default List<ChatEmotionHistory> select(SelectDSLCompleter completer) {
        return MyBatis3Utils.selectList(this::selectMany, selectList, chatEmotionHistory, completer);
    }

    default List<ChatEmotionHistory> selectDistinct(SelectDSLCompleter completer) {
        return MyBatis3Utils.selectDistinct(this::selectMany, selectList, chatEmotionHistory, completer);
    }

    default Optional<ChatEmotionHistory> selectByPrimaryKey(Long id_) {
        return selectOne(c ->
            c.where(id, isEqualTo(id_))
        );
    }

    default int update(UpdateDSLCompleter completer) {
        return MyBatis3Utils.update(this::update, chatEmotionHistory, completer);
    }

    static UpdateDSL updateAllColumns(ChatEmotionHistory row, UpdateDSL dsl) {
        return dsl.set(id).equalTo(row::getId)
                .set(chatId).equalTo(row::getChatId)
                .set(generation).equalTo(row::getGeneration)
                .set(turnIndex).equalTo(row::getTurnIndex)
                .set(chatHistoryId).equalTo(row::getChatHistoryId)
                .set(requestId).equalTo(row::getRequestId)
                .set(active).equalTo(row::getActive)
                .set(roleProfileId).equalTo(row::getRoleProfileId)
                .set(turnAt).equalTo(row::getTurnAt)
                .set(hoursSinceLast).equalTo(row::getHoursSinceLast)
                .set(encodeStatus).equalTo(row::getEncodeStatus)
                .set(relationalOxytocinBoost).equalTo(row::getRelationalOxytocinBoost)
                .set(primaryImbalanceKey).equalTo(row::getPrimaryImbalanceKey)
                .set(tensionEnergy).equalTo(row::getTensionEnergy)
                .set(activeDriveCode).equalTo(row::getActiveDriveCode)
                .set(boundaryGuardLevel).equalTo(row::getBoundaryGuardLevel)
                .set(catharsisRelief).equalTo(row::getCatharsisRelief)
                .set(safetyIntercepted).equalTo(row::getSafetyIntercepted)
                .set(interceptReason).equalTo(row::getInterceptReason)
                .set(decisionModelId).equalTo(row::getDecisionModelId)
                .set(decisionLatencyMs).equalTo(row::getDecisionLatencyMs)
                .set(guidanceLang).equalTo(row::getGuidanceLang)
                .set(gmtCreate).equalTo(row::getGmtCreate)
                .set(stateBeforeJson).equalTo(row::getStateBeforeJson)
                .set(stateDecayJson).equalTo(row::getStateDecayJson)
                .set(stimulusJson).equalTo(row::getStimulusJson)
                .set(stateFastAfterJson).equalTo(row::getStateFastAfterJson)
                .set(stateAfterJson).equalTo(row::getStateAfterJson)
                .set(statePostReplyJson).equalTo(row::getStatePostReplyJson)
                .set(driftJson).equalTo(row::getDriftJson)
                .set(relationalBeforeJson).equalTo(row::getRelationalBeforeJson)
                .set(relationalAfterJson).equalTo(row::getRelationalAfterJson)
                .set(displayExplanation).equalTo(row::getDisplayExplanation)
                .set(stimulusInterpretation).equalTo(row::getStimulusInterpretation);
    }

    static UpdateDSL updateSelectiveColumns(ChatEmotionHistory row, UpdateDSL dsl) {
        return dsl.set(id).equalToWhenPresent(row::getId)
                .set(chatId).equalToWhenPresent(row::getChatId)
                .set(generation).equalToWhenPresent(row::getGeneration)
                .set(turnIndex).equalToWhenPresent(row::getTurnIndex)
                .set(chatHistoryId).equalToWhenPresent(row::getChatHistoryId)
                .set(requestId).equalToWhenPresent(row::getRequestId)
                .set(active).equalToWhenPresent(row::getActive)
                .set(roleProfileId).equalToWhenPresent(row::getRoleProfileId)
                .set(turnAt).equalToWhenPresent(row::getTurnAt)
                .set(hoursSinceLast).equalToWhenPresent(row::getHoursSinceLast)
                .set(encodeStatus).equalToWhenPresent(row::getEncodeStatus)
                .set(relationalOxytocinBoost).equalToWhenPresent(row::getRelationalOxytocinBoost)
                .set(primaryImbalanceKey).equalToWhenPresent(row::getPrimaryImbalanceKey)
                .set(tensionEnergy).equalToWhenPresent(row::getTensionEnergy)
                .set(activeDriveCode).equalToWhenPresent(row::getActiveDriveCode)
                .set(boundaryGuardLevel).equalToWhenPresent(row::getBoundaryGuardLevel)
                .set(catharsisRelief).equalToWhenPresent(row::getCatharsisRelief)
                .set(safetyIntercepted).equalToWhenPresent(row::getSafetyIntercepted)
                .set(interceptReason).equalToWhenPresent(row::getInterceptReason)
                .set(decisionModelId).equalToWhenPresent(row::getDecisionModelId)
                .set(decisionLatencyMs).equalToWhenPresent(row::getDecisionLatencyMs)
                .set(guidanceLang).equalToWhenPresent(row::getGuidanceLang)
                .set(gmtCreate).equalToWhenPresent(row::getGmtCreate)
                .set(stateBeforeJson).equalToWhenPresent(row::getStateBeforeJson)
                .set(stateDecayJson).equalToWhenPresent(row::getStateDecayJson)
                .set(stimulusJson).equalToWhenPresent(row::getStimulusJson)
                .set(stateFastAfterJson).equalToWhenPresent(row::getStateFastAfterJson)
                .set(stateAfterJson).equalToWhenPresent(row::getStateAfterJson)
                .set(statePostReplyJson).equalToWhenPresent(row::getStatePostReplyJson)
                .set(driftJson).equalToWhenPresent(row::getDriftJson)
                .set(relationalBeforeJson).equalToWhenPresent(row::getRelationalBeforeJson)
                .set(relationalAfterJson).equalToWhenPresent(row::getRelationalAfterJson)
                .set(displayExplanation).equalToWhenPresent(row::getDisplayExplanation)
                .set(stimulusInterpretation).equalToWhenPresent(row::getStimulusInterpretation);
    }

    default int updateByPrimaryKey(ChatEmotionHistory row) {
        return update(c ->
            c.set(chatId).equalTo(row::getChatId)
            .set(generation).equalTo(row::getGeneration)
            .set(turnIndex).equalTo(row::getTurnIndex)
            .set(chatHistoryId).equalTo(row::getChatHistoryId)
            .set(requestId).equalTo(row::getRequestId)
            .set(active).equalTo(row::getActive)
            .set(roleProfileId).equalTo(row::getRoleProfileId)
            .set(turnAt).equalTo(row::getTurnAt)
            .set(hoursSinceLast).equalTo(row::getHoursSinceLast)
            .set(encodeStatus).equalTo(row::getEncodeStatus)
            .set(relationalOxytocinBoost).equalTo(row::getRelationalOxytocinBoost)
            .set(primaryImbalanceKey).equalTo(row::getPrimaryImbalanceKey)
            .set(tensionEnergy).equalTo(row::getTensionEnergy)
            .set(activeDriveCode).equalTo(row::getActiveDriveCode)
            .set(boundaryGuardLevel).equalTo(row::getBoundaryGuardLevel)
            .set(catharsisRelief).equalTo(row::getCatharsisRelief)
            .set(safetyIntercepted).equalTo(row::getSafetyIntercepted)
            .set(interceptReason).equalTo(row::getInterceptReason)
            .set(decisionModelId).equalTo(row::getDecisionModelId)
            .set(decisionLatencyMs).equalTo(row::getDecisionLatencyMs)
            .set(guidanceLang).equalTo(row::getGuidanceLang)
            .set(gmtCreate).equalTo(row::getGmtCreate)
            .set(stateBeforeJson).equalTo(row::getStateBeforeJson)
            .set(stateDecayJson).equalTo(row::getStateDecayJson)
            .set(stimulusJson).equalTo(row::getStimulusJson)
            .set(stateFastAfterJson).equalTo(row::getStateFastAfterJson)
            .set(stateAfterJson).equalTo(row::getStateAfterJson)
            .set(statePostReplyJson).equalTo(row::getStatePostReplyJson)
            .set(driftJson).equalTo(row::getDriftJson)
            .set(relationalBeforeJson).equalTo(row::getRelationalBeforeJson)
            .set(relationalAfterJson).equalTo(row::getRelationalAfterJson)
            .set(displayExplanation).equalTo(row::getDisplayExplanation)
            .set(stimulusInterpretation).equalTo(row::getStimulusInterpretation)
            .where(id, isEqualTo(row::getId))
        );
    }

    default int updateByPrimaryKeySelective(ChatEmotionHistory row) {
        return update(c ->
            c.set(chatId).equalToWhenPresent(row::getChatId)
            .set(generation).equalToWhenPresent(row::getGeneration)
            .set(turnIndex).equalToWhenPresent(row::getTurnIndex)
            .set(chatHistoryId).equalToWhenPresent(row::getChatHistoryId)
            .set(requestId).equalToWhenPresent(row::getRequestId)
            .set(active).equalToWhenPresent(row::getActive)
            .set(roleProfileId).equalToWhenPresent(row::getRoleProfileId)
            .set(turnAt).equalToWhenPresent(row::getTurnAt)
            .set(hoursSinceLast).equalToWhenPresent(row::getHoursSinceLast)
            .set(encodeStatus).equalToWhenPresent(row::getEncodeStatus)
            .set(relationalOxytocinBoost).equalToWhenPresent(row::getRelationalOxytocinBoost)
            .set(primaryImbalanceKey).equalToWhenPresent(row::getPrimaryImbalanceKey)
            .set(tensionEnergy).equalToWhenPresent(row::getTensionEnergy)
            .set(activeDriveCode).equalToWhenPresent(row::getActiveDriveCode)
            .set(boundaryGuardLevel).equalToWhenPresent(row::getBoundaryGuardLevel)
            .set(catharsisRelief).equalToWhenPresent(row::getCatharsisRelief)
            .set(safetyIntercepted).equalToWhenPresent(row::getSafetyIntercepted)
            .set(interceptReason).equalToWhenPresent(row::getInterceptReason)
            .set(decisionModelId).equalToWhenPresent(row::getDecisionModelId)
            .set(decisionLatencyMs).equalToWhenPresent(row::getDecisionLatencyMs)
            .set(guidanceLang).equalToWhenPresent(row::getGuidanceLang)
            .set(gmtCreate).equalToWhenPresent(row::getGmtCreate)
            .set(stateBeforeJson).equalToWhenPresent(row::getStateBeforeJson)
            .set(stateDecayJson).equalToWhenPresent(row::getStateDecayJson)
            .set(stimulusJson).equalToWhenPresent(row::getStimulusJson)
            .set(stateFastAfterJson).equalToWhenPresent(row::getStateFastAfterJson)
            .set(stateAfterJson).equalToWhenPresent(row::getStateAfterJson)
            .set(statePostReplyJson).equalToWhenPresent(row::getStatePostReplyJson)
            .set(driftJson).equalToWhenPresent(row::getDriftJson)
            .set(relationalBeforeJson).equalToWhenPresent(row::getRelationalBeforeJson)
            .set(relationalAfterJson).equalToWhenPresent(row::getRelationalAfterJson)
            .set(displayExplanation).equalToWhenPresent(row::getDisplayExplanation)
            .set(stimulusInterpretation).equalToWhenPresent(row::getStimulusInterpretation)
            .where(id, isEqualTo(row::getId))
        );
    }
}