package fun.freechat.mapper;

import java.math.BigDecimal;
import java.sql.JDBCType;
import java.time.LocalDateTime;
import org.mybatis.dynamic.sql.AliasableSqlTable;
import org.mybatis.dynamic.sql.SqlColumn;

public final class ChatEmotionHistoryDynamicSqlSupport {
    public static final ChatEmotionHistory chatEmotionHistory = new ChatEmotionHistory();

    public static final SqlColumn<Long> id = chatEmotionHistory.id;

    public static final SqlColumn<String> chatId = chatEmotionHistory.chatId;

    public static final SqlColumn<Long> generation = chatEmotionHistory.generation;

    public static final SqlColumn<Integer> turnIndex = chatEmotionHistory.turnIndex;

    public static final SqlColumn<Long> chatHistoryId = chatEmotionHistory.chatHistoryId;

    public static final SqlColumn<String> requestId = chatEmotionHistory.requestId;

    public static final SqlColumn<Byte> active = chatEmotionHistory.active;

    public static final SqlColumn<String> roleProfileId = chatEmotionHistory.roleProfileId;

    public static final SqlColumn<LocalDateTime> turnAt = chatEmotionHistory.turnAt;

    public static final SqlColumn<BigDecimal> hoursSinceLast = chatEmotionHistory.hoursSinceLast;

    public static final SqlColumn<String> encodeStatus = chatEmotionHistory.encodeStatus;

    public static final SqlColumn<BigDecimal> relationalOxytocinBoost = chatEmotionHistory.relationalOxytocinBoost;

    public static final SqlColumn<String> primaryImbalanceKey = chatEmotionHistory.primaryImbalanceKey;

    public static final SqlColumn<BigDecimal> tensionEnergy = chatEmotionHistory.tensionEnergy;

    public static final SqlColumn<String> activeDriveCode = chatEmotionHistory.activeDriveCode;

    public static final SqlColumn<String> boundaryGuardLevel = chatEmotionHistory.boundaryGuardLevel;

    public static final SqlColumn<BigDecimal> catharsisRelief = chatEmotionHistory.catharsisRelief;

    public static final SqlColumn<Byte> safetyIntercepted = chatEmotionHistory.safetyIntercepted;

    public static final SqlColumn<String> interceptReason = chatEmotionHistory.interceptReason;

    public static final SqlColumn<String> decisionModelId = chatEmotionHistory.decisionModelId;

    public static final SqlColumn<Integer> decisionLatencyMs = chatEmotionHistory.decisionLatencyMs;

    public static final SqlColumn<String> guidanceLang = chatEmotionHistory.guidanceLang;

    public static final SqlColumn<LocalDateTime> gmtCreate = chatEmotionHistory.gmtCreate;

    public static final SqlColumn<String> stateBeforeJson = chatEmotionHistory.stateBeforeJson;

    public static final SqlColumn<String> stateDecayJson = chatEmotionHistory.stateDecayJson;

    public static final SqlColumn<String> stimulusJson = chatEmotionHistory.stimulusJson;

    public static final SqlColumn<String> stateFastAfterJson = chatEmotionHistory.stateFastAfterJson;

    public static final SqlColumn<String> stateAfterJson = chatEmotionHistory.stateAfterJson;

    public static final SqlColumn<String> statePostReplyJson = chatEmotionHistory.statePostReplyJson;

    public static final SqlColumn<String> driftJson = chatEmotionHistory.driftJson;

    public static final SqlColumn<String> relationalBeforeJson = chatEmotionHistory.relationalBeforeJson;

    public static final SqlColumn<String> relationalAfterJson = chatEmotionHistory.relationalAfterJson;

    public static final SqlColumn<String> displayExplanation = chatEmotionHistory.displayExplanation;

    public static final SqlColumn<String> stimulusInterpretation = chatEmotionHistory.stimulusInterpretation;

    public static final class ChatEmotionHistory extends AliasableSqlTable<ChatEmotionHistory> {
        public final SqlColumn<Long> id = column("id", JDBCType.BIGINT).withJavaProperty("id");

        public final SqlColumn<String> chatId = column("chat_id", JDBCType.VARCHAR).withJavaProperty("chatId");

        public final SqlColumn<Long> generation = column("generation", JDBCType.BIGINT).withJavaProperty("generation");

        public final SqlColumn<Integer> turnIndex = column("turn_index", JDBCType.INTEGER).withJavaProperty("turnIndex");

        public final SqlColumn<Long> chatHistoryId = column("chat_history_id", JDBCType.BIGINT).withJavaProperty("chatHistoryId");

        public final SqlColumn<String> requestId = column("request_id", JDBCType.VARCHAR).withJavaProperty("requestId");

        public final SqlColumn<Byte> active = column("active", JDBCType.TINYINT).withJavaProperty("active");

        public final SqlColumn<String> roleProfileId = column("role_profile_id", JDBCType.VARCHAR).withJavaProperty("roleProfileId");

        public final SqlColumn<LocalDateTime> turnAt = column("turn_at", JDBCType.TIMESTAMP).withJavaProperty("turnAt");

        public final SqlColumn<BigDecimal> hoursSinceLast = column("hours_since_last", JDBCType.DECIMAL).withJavaProperty("hoursSinceLast");

        public final SqlColumn<String> encodeStatus = column("encode_status", JDBCType.VARCHAR).withJavaProperty("encodeStatus");

        public final SqlColumn<BigDecimal> relationalOxytocinBoost = column("relational_oxytocin_boost", JDBCType.DECIMAL).withJavaProperty("relationalOxytocinBoost");

        public final SqlColumn<String> primaryImbalanceKey = column("primary_imbalance_key", JDBCType.VARCHAR).withJavaProperty("primaryImbalanceKey");

        public final SqlColumn<BigDecimal> tensionEnergy = column("tension_energy", JDBCType.DECIMAL).withJavaProperty("tensionEnergy");

        public final SqlColumn<String> activeDriveCode = column("active_drive_code", JDBCType.VARCHAR).withJavaProperty("activeDriveCode");

        public final SqlColumn<String> boundaryGuardLevel = column("boundary_guard_level", JDBCType.VARCHAR).withJavaProperty("boundaryGuardLevel");

        public final SqlColumn<BigDecimal> catharsisRelief = column("catharsis_relief", JDBCType.DECIMAL).withJavaProperty("catharsisRelief");

        public final SqlColumn<Byte> safetyIntercepted = column("safety_intercepted", JDBCType.TINYINT).withJavaProperty("safetyIntercepted");

        public final SqlColumn<String> interceptReason = column("intercept_reason", JDBCType.VARCHAR).withJavaProperty("interceptReason");

        public final SqlColumn<String> decisionModelId = column("decision_model_id", JDBCType.VARCHAR).withJavaProperty("decisionModelId");

        public final SqlColumn<Integer> decisionLatencyMs = column("decision_latency_ms", JDBCType.INTEGER).withJavaProperty("decisionLatencyMs");

        public final SqlColumn<String> guidanceLang = column("guidance_lang", JDBCType.VARCHAR).withJavaProperty("guidanceLang");

        public final SqlColumn<LocalDateTime> gmtCreate = column("gmt_create", JDBCType.TIMESTAMP).withJavaProperty("gmtCreate");

        public final SqlColumn<String> stateBeforeJson = column("state_before_json", JDBCType.LONGVARCHAR).withJavaProperty("stateBeforeJson");

        public final SqlColumn<String> stateDecayJson = column("state_decay_json", JDBCType.LONGVARCHAR).withJavaProperty("stateDecayJson");

        public final SqlColumn<String> stimulusJson = column("stimulus_json", JDBCType.LONGVARCHAR).withJavaProperty("stimulusJson");

        public final SqlColumn<String> stateFastAfterJson = column("state_fast_after_json", JDBCType.LONGVARCHAR).withJavaProperty("stateFastAfterJson");

        public final SqlColumn<String> stateAfterJson = column("state_after_json", JDBCType.LONGVARCHAR).withJavaProperty("stateAfterJson");

        public final SqlColumn<String> statePostReplyJson = column("state_post_reply_json", JDBCType.LONGVARCHAR).withJavaProperty("statePostReplyJson");

        public final SqlColumn<String> driftJson = column("drift_json", JDBCType.LONGVARCHAR).withJavaProperty("driftJson");

        public final SqlColumn<String> relationalBeforeJson = column("relational_before_json", JDBCType.LONGVARCHAR).withJavaProperty("relationalBeforeJson");

        public final SqlColumn<String> relationalAfterJson = column("relational_after_json", JDBCType.LONGVARCHAR).withJavaProperty("relationalAfterJson");

        public final SqlColumn<String> displayExplanation = column("display_explanation", JDBCType.LONGVARCHAR).withJavaProperty("displayExplanation");

        public final SqlColumn<String> stimulusInterpretation = column("stimulus_interpretation", JDBCType.LONGVARCHAR).withJavaProperty("stimulusInterpretation");

        public ChatEmotionHistory() {
            super("chat_emotion_history", ChatEmotionHistory::new);
        }
    }
}