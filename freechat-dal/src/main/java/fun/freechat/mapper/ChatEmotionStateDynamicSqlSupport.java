package fun.freechat.mapper;

import java.math.BigDecimal;
import java.sql.JDBCType;
import java.time.LocalDateTime;
import org.mybatis.dynamic.sql.AliasableSqlTable;
import org.mybatis.dynamic.sql.SqlColumn;

public final class ChatEmotionStateDynamicSqlSupport {
    public static final ChatEmotionState chatEmotionState = new ChatEmotionState();

    public static final SqlColumn<String> chatId = chatEmotionState.chatId;

    public static final SqlColumn<String> backendId = chatEmotionState.backendId;

    public static final SqlColumn<String> roleProfileId = chatEmotionState.roleProfileId;

    public static final SqlColumn<Long> generation = chatEmotionState.generation;

    public static final SqlColumn<Long> version = chatEmotionState.version;

    public static final SqlColumn<Integer> turnIndex = chatEmotionState.turnIndex;

    public static final SqlColumn<Long> lastCommittedMessageId = chatEmotionState.lastCommittedMessageId;

    public static final SqlColumn<String> lastRequestId = chatEmotionState.lastRequestId;

    public static final SqlColumn<LocalDateTime> lastTurnAt = chatEmotionState.lastTurnAt;

    public static final SqlColumn<BigDecimal> postDopamine = chatEmotionState.postDopamine;

    public static final SqlColumn<BigDecimal> postCortisol = chatEmotionState.postCortisol;

    public static final SqlColumn<BigDecimal> postOxytocin = chatEmotionState.postOxytocin;

    public static final SqlColumn<BigDecimal> postArousal = chatEmotionState.postArousal;

    public static final SqlColumn<BigDecimal> postAttachmentGap = chatEmotionState.postAttachmentGap;

    public static final SqlColumn<BigDecimal> postSelfWorth = chatEmotionState.postSelfWorth;

    public static final SqlColumn<BigDecimal> displayDopamine = chatEmotionState.displayDopamine;

    public static final SqlColumn<BigDecimal> displayCortisol = chatEmotionState.displayCortisol;

    public static final SqlColumn<BigDecimal> displayOxytocin = chatEmotionState.displayOxytocin;

    public static final SqlColumn<BigDecimal> displayArousal = chatEmotionState.displayArousal;

    public static final SqlColumn<BigDecimal> displayAttachmentGap = chatEmotionState.displayAttachmentGap;

    public static final SqlColumn<BigDecimal> displaySelfWorth = chatEmotionState.displaySelfWorth;

    public static final SqlColumn<BigDecimal> bondIntimacy = chatEmotionState.bondIntimacy;

    public static final SqlColumn<BigDecimal> guardedness = chatEmotionState.guardedness;

    public static final SqlColumn<BigDecimal> romanticPull = chatEmotionState.romanticPull;

    public static final SqlColumn<String> primaryImbalanceKey = chatEmotionState.primaryImbalanceKey;

    public static final SqlColumn<BigDecimal> tensionEnergy = chatEmotionState.tensionEnergy;

    public static final SqlColumn<String> activeDriveCode = chatEmotionState.activeDriveCode;

    public static final SqlColumn<String> boundaryGuardLevel = chatEmotionState.boundaryGuardLevel;

    public static final SqlColumn<String> guidanceLang = chatEmotionState.guidanceLang;

    public static final SqlColumn<String> lastEncodeStatus = chatEmotionState.lastEncodeStatus;

    public static final SqlColumn<Byte> safetyIntercepted = chatEmotionState.safetyIntercepted;

    public static final SqlColumn<String> interceptReason = chatEmotionState.interceptReason;

    public static final SqlColumn<LocalDateTime> gmtCreate = chatEmotionState.gmtCreate;

    public static final SqlColumn<LocalDateTime> gmtModified = chatEmotionState.gmtModified;

    public static final SqlColumn<String> displayExplanation = chatEmotionState.displayExplanation;

    public static final SqlColumn<String> stimulusInterpretation = chatEmotionState.stimulusInterpretation;

    public static final class ChatEmotionState extends AliasableSqlTable<ChatEmotionState> {
        public final SqlColumn<String> chatId = column("chat_id", JDBCType.VARCHAR).withJavaProperty("chatId");

        public final SqlColumn<String> backendId = column("backend_id", JDBCType.VARCHAR).withJavaProperty("backendId");

        public final SqlColumn<String> roleProfileId = column("role_profile_id", JDBCType.VARCHAR).withJavaProperty("roleProfileId");

        public final SqlColumn<Long> generation = column("generation", JDBCType.BIGINT).withJavaProperty("generation");

        public final SqlColumn<Long> version = column("version", JDBCType.BIGINT).withJavaProperty("version");

        public final SqlColumn<Integer> turnIndex = column("turn_index", JDBCType.INTEGER).withJavaProperty("turnIndex");

        public final SqlColumn<Long> lastCommittedMessageId = column("last_committed_message_id", JDBCType.BIGINT).withJavaProperty("lastCommittedMessageId");

        public final SqlColumn<String> lastRequestId = column("last_request_id", JDBCType.VARCHAR).withJavaProperty("lastRequestId");

        public final SqlColumn<LocalDateTime> lastTurnAt = column("last_turn_at", JDBCType.TIMESTAMP).withJavaProperty("lastTurnAt");

        public final SqlColumn<BigDecimal> postDopamine = column("post_dopamine", JDBCType.DECIMAL).withJavaProperty("postDopamine");

        public final SqlColumn<BigDecimal> postCortisol = column("post_cortisol", JDBCType.DECIMAL).withJavaProperty("postCortisol");

        public final SqlColumn<BigDecimal> postOxytocin = column("post_oxytocin", JDBCType.DECIMAL).withJavaProperty("postOxytocin");

        public final SqlColumn<BigDecimal> postArousal = column("post_arousal", JDBCType.DECIMAL).withJavaProperty("postArousal");

        public final SqlColumn<BigDecimal> postAttachmentGap = column("post_attachment_gap", JDBCType.DECIMAL).withJavaProperty("postAttachmentGap");

        public final SqlColumn<BigDecimal> postSelfWorth = column("post_self_worth", JDBCType.DECIMAL).withJavaProperty("postSelfWorth");

        public final SqlColumn<BigDecimal> displayDopamine = column("display_dopamine", JDBCType.DECIMAL).withJavaProperty("displayDopamine");

        public final SqlColumn<BigDecimal> displayCortisol = column("display_cortisol", JDBCType.DECIMAL).withJavaProperty("displayCortisol");

        public final SqlColumn<BigDecimal> displayOxytocin = column("display_oxytocin", JDBCType.DECIMAL).withJavaProperty("displayOxytocin");

        public final SqlColumn<BigDecimal> displayArousal = column("display_arousal", JDBCType.DECIMAL).withJavaProperty("displayArousal");

        public final SqlColumn<BigDecimal> displayAttachmentGap = column("display_attachment_gap", JDBCType.DECIMAL).withJavaProperty("displayAttachmentGap");

        public final SqlColumn<BigDecimal> displaySelfWorth = column("display_self_worth", JDBCType.DECIMAL).withJavaProperty("displaySelfWorth");

        public final SqlColumn<BigDecimal> bondIntimacy = column("bond_intimacy", JDBCType.DECIMAL).withJavaProperty("bondIntimacy");

        public final SqlColumn<BigDecimal> guardedness = column("guardedness", JDBCType.DECIMAL).withJavaProperty("guardedness");

        public final SqlColumn<BigDecimal> romanticPull = column("romantic_pull", JDBCType.DECIMAL).withJavaProperty("romanticPull");

        public final SqlColumn<String> primaryImbalanceKey = column("primary_imbalance_key", JDBCType.VARCHAR).withJavaProperty("primaryImbalanceKey");

        public final SqlColumn<BigDecimal> tensionEnergy = column("tension_energy", JDBCType.DECIMAL).withJavaProperty("tensionEnergy");

        public final SqlColumn<String> activeDriveCode = column("active_drive_code", JDBCType.VARCHAR).withJavaProperty("activeDriveCode");

        public final SqlColumn<String> boundaryGuardLevel = column("boundary_guard_level", JDBCType.VARCHAR).withJavaProperty("boundaryGuardLevel");

        public final SqlColumn<String> guidanceLang = column("guidance_lang", JDBCType.VARCHAR).withJavaProperty("guidanceLang");

        public final SqlColumn<String> lastEncodeStatus = column("last_encode_status", JDBCType.VARCHAR).withJavaProperty("lastEncodeStatus");

        public final SqlColumn<Byte> safetyIntercepted = column("safety_intercepted", JDBCType.TINYINT).withJavaProperty("safetyIntercepted");

        public final SqlColumn<String> interceptReason = column("intercept_reason", JDBCType.VARCHAR).withJavaProperty("interceptReason");

        public final SqlColumn<LocalDateTime> gmtCreate = column("gmt_create", JDBCType.TIMESTAMP).withJavaProperty("gmtCreate");

        public final SqlColumn<LocalDateTime> gmtModified = column("gmt_modified", JDBCType.TIMESTAMP).withJavaProperty("gmtModified");

        public final SqlColumn<String> displayExplanation = column("display_explanation", JDBCType.LONGVARCHAR).withJavaProperty("displayExplanation");

        public final SqlColumn<String> stimulusInterpretation = column("stimulus_interpretation", JDBCType.LONGVARCHAR).withJavaProperty("stimulusInterpretation");

        public ChatEmotionState() {
            super("chat_emotion_state", ChatEmotionState::new);
        }
    }
}