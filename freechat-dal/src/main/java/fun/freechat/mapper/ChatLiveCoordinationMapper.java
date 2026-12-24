package fun.freechat.mapper;

import fun.freechat.model.ChatLiveSegment;
import fun.freechat.model.ChatLiveSession;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Result;
import org.apache.ibatis.annotations.ResultMap;
import org.apache.ibatis.annotations.Results;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.type.JdbcType;

/**
 * Handwritten coordination mapper for FreeChat Harness S3 Live tables:
 * {@code chat_live_session}, {@code chat_live_segment}, and lazy {@code chat_context} Live quota backfill.
 */
@Mapper
public interface ChatLiveCoordinationMapper {

    // -------------------------------------------------------------------------
    // 1. chat_context lazy Live quota backfill (L12)
    // -------------------------------------------------------------------------

    @Update("""
            UPDATE chat_context
            SET live_quota = #{liveQuota},
                live_quota_type = #{liveQuotaType},
                gmt_modified = NOW()
            WHERE chat_id = #{chatId}
              AND live_quota_type IS NULL
            """)
    int backfillLiveQuotaIfNull(
            @Param("chatId") String chatId,
            @Param("liveQuota") long liveQuota,
            @Param("liveQuotaType") String liveQuotaType);

    /**
     * Synchronizes a chat row whose live quota was never initialized (either {@code live_quota_type IS NULL} or
     * initialized to {@code 0 seconds} before the creator enabled Live on the backend) with the backend's updated
     * trial quota.
     */
    @Update("""
            UPDATE chat_context
            SET live_quota = #{liveQuota},
                live_quota_type = #{liveQuotaType},
                gmt_modified = NOW()
            WHERE chat_id = #{chatId}
              AND (live_quota_type IS NULL
                   OR (live_quota_type = 'seconds' AND (live_quota IS NULL OR live_quota = 0)))
            """)
    int syncUninitializedLiveQuota(
            @Param("chatId") String chatId,
            @Param("liveQuota") long liveQuota,
            @Param("liveQuotaType") String liveQuotaType);

    // -------------------------------------------------------------------------
    // 2. chat_live_session
    // -------------------------------------------------------------------------

    @Select("""
            SELECT COALESCE(MAX(connection_generation), 0) + 1
            FROM chat_live_session
            WHERE chat_id = #{chatId}
              AND generation = #{generation}
            """)
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    long nextConnectionGeneration(@Param("chatId") String chatId, @Param("generation") long generation);

    @Insert("""
            INSERT INTO chat_live_session
                (live_id, run_id, chat_id, generation, connection_generation,
                 client_request_id, request_hash, provider, model_id, provider_session_id,
                 state, capability_hash, prompt_binding, consent_version,
                 audio_input, video_input, screen_input, billing_mode,
                 usage_seconds, usage_status, reserved_slice_seconds,
                 quota_subject, chat_quota_subject, quota_released,
                 last_provider_seq, claim_token, lease_until, deadline,
                 close_requested_at, closed_at, error_code,
                 gmt_create, gmt_modified)
            VALUES (#{liveId}, #{runId}, #{chatId}, #{generation}, #{connectionGeneration},
                    #{clientRequestId}, #{requestHash}, #{provider}, #{modelId}, #{providerSessionId},
                    #{state}, #{capabilityHash}, #{promptBinding}, #{consentVersion},
                    #{audioInput}, #{videoInput}, #{screenInput}, #{billingMode},
                    #{usageSeconds}, #{usageStatus}, #{reservedSliceSeconds},
                    #{quotaSubject}, #{chatQuotaSubject}, #{quotaReleased},
                    #{lastProviderSeq}, #{claimToken}, #{leaseUntil}, #{deadline},
                    #{closeRequestedAt}, #{closedAt}, #{errorCode},
                    UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))
            """)
    int insertSession(ChatLiveSession session);

    @Select("SELECT * FROM chat_live_session WHERE live_id = #{liveId}")
    @Results(
            id = "ChatLiveSessionResult",
            value = {
                @Result(column = "live_id", property = "liveId", jdbcType = JdbcType.CHAR, id = true),
                @Result(column = "run_id", property = "runId", jdbcType = JdbcType.CHAR),
                @Result(column = "chat_id", property = "chatId", jdbcType = JdbcType.VARCHAR),
                @Result(column = "generation", property = "generation", jdbcType = JdbcType.BIGINT),
                @Result(
                        column = "connection_generation",
                        property = "connectionGeneration",
                        jdbcType = JdbcType.BIGINT),
                @Result(column = "client_request_id", property = "clientRequestId", jdbcType = JdbcType.VARCHAR),
                @Result(column = "request_hash", property = "requestHash", jdbcType = JdbcType.CHAR),
                @Result(column = "provider", property = "provider", jdbcType = JdbcType.VARCHAR),
                @Result(column = "model_id", property = "modelId", jdbcType = JdbcType.VARCHAR),
                @Result(column = "provider_session_id", property = "providerSessionId", jdbcType = JdbcType.VARCHAR),
                @Result(column = "state", property = "state", jdbcType = JdbcType.VARCHAR),
                @Result(column = "capability_hash", property = "capabilityHash", jdbcType = JdbcType.CHAR),
                @Result(column = "prompt_binding", property = "promptBinding", jdbcType = JdbcType.LONGVARCHAR),
                @Result(column = "consent_version", property = "consentVersion", jdbcType = JdbcType.VARCHAR),
                @Result(column = "audio_input", property = "audioInput", jdbcType = JdbcType.TINYINT),
                @Result(column = "video_input", property = "videoInput", jdbcType = JdbcType.TINYINT),
                @Result(column = "screen_input", property = "screenInput", jdbcType = JdbcType.TINYINT),
                @Result(column = "billing_mode", property = "billingMode", jdbcType = JdbcType.VARCHAR),
                @Result(column = "usage_seconds", property = "usageSeconds", jdbcType = JdbcType.DECIMAL),
                @Result(column = "usage_status", property = "usageStatus", jdbcType = JdbcType.VARCHAR),
                @Result(
                        column = "reserved_slice_seconds",
                        property = "reservedSliceSeconds",
                        jdbcType = JdbcType.DECIMAL),
                @Result(column = "quota_subject", property = "quotaSubject", jdbcType = JdbcType.VARCHAR),
                @Result(column = "chat_quota_subject", property = "chatQuotaSubject", jdbcType = JdbcType.VARCHAR),
                @Result(column = "quota_released", property = "quotaReleased", jdbcType = JdbcType.TINYINT),
                @Result(column = "last_provider_seq", property = "lastProviderSeq", jdbcType = JdbcType.BIGINT),
                @Result(column = "claim_token", property = "claimToken", jdbcType = JdbcType.CHAR),
                @Result(column = "lease_until", property = "leaseUntil", jdbcType = JdbcType.TIMESTAMP),
                @Result(column = "deadline", property = "deadline", jdbcType = JdbcType.TIMESTAMP),
                @Result(column = "close_requested_at", property = "closeRequestedAt", jdbcType = JdbcType.TIMESTAMP),
                @Result(column = "closed_at", property = "closedAt", jdbcType = JdbcType.TIMESTAMP),
                @Result(column = "error_code", property = "errorCode", jdbcType = JdbcType.VARCHAR),
                @Result(column = "gmt_create", property = "gmtCreate", jdbcType = JdbcType.TIMESTAMP),
                @Result(column = "gmt_modified", property = "gmtModified", jdbcType = JdbcType.TIMESTAMP)
            })
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    Optional<ChatLiveSession> findSession(@Param("liveId") String liveId);

    @Select("SELECT * FROM chat_live_session WHERE live_id = #{liveId} FOR UPDATE")
    @ResultMap("ChatLiveSessionResult")
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    Optional<ChatLiveSession> lockSession(@Param("liveId") String liveId);

    @Select("""
            SELECT * FROM chat_live_session
            WHERE chat_id = #{chatId}
              AND generation = #{generation}
              AND client_request_id = #{clientRequestId}
            """)
    @ResultMap("ChatLiveSessionResult")
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    Optional<ChatLiveSession> findByClientRequestId(
            @Param("chatId") String chatId,
            @Param("generation") long generation,
            @Param("clientRequestId") String clientRequestId);

    @Update("""
            UPDATE chat_live_session
            SET state = 'ACTIVE',
                provider_session_id = #{providerSessionId},
                lease_until = #{leaseUntil},
                deadline = #{deadline},
                gmt_modified = UTC_TIMESTAMP(6)
            WHERE live_id = #{liveId}
              AND claim_token = #{claimToken}
              AND state IN ('CREATING', 'IDLE')
            """)
    int activateSession(
            @Param("liveId") String liveId,
            @Param("claimToken") String claimToken,
            @Param("providerSessionId") String providerSessionId,
            @Param("leaseUntil") LocalDateTime leaseUntil,
            @Param("deadline") LocalDateTime deadline);

    @Update("""
            UPDATE chat_live_session
            SET video_input = COALESCE(#{videoInput}, video_input),
                screen_input = COALESCE(#{screenInput}, screen_input),
                audio_input = COALESCE(#{audioInput}, audio_input),
                gmt_modified = UTC_TIMESTAMP(6)
            WHERE live_id = #{liveId}
              AND state IN ('CREATING', 'ACTIVE', 'IDLE')
            """)
    int updateMediaFlags(
            @Param("liveId") String liveId,
            @Param("audioInput") Byte audioInput,
            @Param("videoInput") Byte videoInput,
            @Param("screenInput") Byte screenInput);

    @Update("""
            UPDATE chat_live_session
            SET lease_until = #{leaseUntil},
                gmt_modified = UTC_TIMESTAMP(6)
            WHERE live_id = #{liveId}
              AND claim_token = #{claimToken}
              AND state IN ('CREATING', 'ACTIVE', 'IDLE', 'CLOSE_REQUESTED')
            """)
    int renewLease(
            @Param("liveId") String liveId,
            @Param("claimToken") String claimToken,
            @Param("leaseUntil") LocalDateTime leaseUntil);

    /**
     * Monotonic cumulative usage update (L07): never decreases {@code usage_seconds} on duplicate/out-of-order
     * provider events.
     */
    @Update("""
            UPDATE chat_live_session
            SET usage_seconds = GREATEST(usage_seconds, #{usageSeconds}),
                last_provider_seq = GREATEST(last_provider_seq, #{providerSeq}),
                gmt_modified = UTC_TIMESTAMP(6)
            WHERE live_id = #{liveId}
              AND state IN ('CREATING', 'ACTIVE', 'IDLE', 'CLOSE_REQUESTED')
            """)
    int recordMonotonicUsage(
            @Param("liveId") String liveId,
            @Param("usageSeconds") BigDecimal usageSeconds,
            @Param("providerSeq") long providerSeq);

    @Update("""
            UPDATE chat_live_session
            SET state = 'CLOSE_REQUESTED',
                close_requested_at = COALESCE(close_requested_at, UTC_TIMESTAMP(6)),
                error_code = COALESCE(#{errorCode}, error_code),
                gmt_modified = UTC_TIMESTAMP(6)
            WHERE live_id = #{liveId}
              AND state IN ('CREATING', 'ACTIVE', 'IDLE')
            """)
    int markCloseRequested(@Param("liveId") String liveId, @Param("errorCode") String errorCode);

    /**
     * Terminal close + CAS quota_released=0->1 guard so quota settlement executes at most once even under
     * concurrent close/recovery races.
     */
    @Update("""
            UPDATE chat_live_session
            SET state = #{terminalState},
                usage_seconds = GREATEST(usage_seconds, #{finalUsageSeconds}),
                usage_status = #{usageStatus},
                quota_released = 1,
                closed_at = COALESCE(closed_at, UTC_TIMESTAMP(6)),
                error_code = COALESCE(#{errorCode}, error_code),
                claim_token = NULL,
                lease_until = NULL,
                gmt_modified = UTC_TIMESTAMP(6)
            WHERE live_id = #{liveId}
              AND quota_released = 0
            """)
    int closeAndReleaseQuotaCas(
            @Param("liveId") String liveId,
            @Param("terminalState") String terminalState,
            @Param("finalUsageSeconds") BigDecimal finalUsageSeconds,
            @Param("usageStatus") String usageStatus,
            @Param("errorCode") String errorCode);

    @Update("""
            UPDATE chat_run
            SET state = #{terminalState},
                phase = #{phase},
                error_code = COALESCE(#{errorCode}, error_code),
                next_wake_at = NULL,
                claim_token = NULL,
                lease_until = NULL,
                completed_at = COALESCE(completed_at, UTC_TIMESTAMP(6)),
                gc_after = COALESCE(gc_after, #{gcAfter}),
                revision = revision + 1,
                gmt_modified = UTC_TIMESTAMP(6)
            WHERE run_id = #{runId}
              AND state NOT IN ('SUCCEEDED', 'PARTIAL', 'FAILED', 'CANCELLED', 'TIMED_OUT', 'UNKNOWN', 'NEEDS_RESTART')
            """)
    int finishLiveRun(
            @Param("runId") String runId,
            @Param("terminalState") String terminalState,
            @Param("phase") String phase,
            @Param("errorCode") String errorCode,
            @Param("gcAfter") LocalDateTime gcAfter);

    @Select("""
            SELECT * FROM chat_live_session
            WHERE state IN ('CREATING', 'ACTIVE', 'IDLE', 'CLOSE_REQUESTED')
              AND lease_until IS NOT NULL
              AND lease_until <= #{now}
            ORDER BY lease_until ASC, live_id ASC
            LIMIT #{limit}
            FOR UPDATE SKIP LOCKED
            """)
    @ResultMap("ChatLiveSessionResult")
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    List<ChatLiveSession> findExpiredLeaseSessions(@Param("now") LocalDateTime now, @Param("limit") int limit);

    @Select("""
            SELECT * FROM chat_live_session
            WHERE chat_id = #{chatId}
              AND state IN ('CREATING', 'ACTIVE', 'IDLE', 'CLOSE_REQUESTED')
            ORDER BY connection_generation DESC
            """)
    @ResultMap("ChatLiveSessionResult")
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    List<ChatLiveSession> findActiveSessionsByChat(@Param("chatId") String chatId);

    // -------------------------------------------------------------------------
    // 3. chat_live_segment (batched UPSERT on boundary flushes, L09)
    // -------------------------------------------------------------------------

    @Insert("""
            <script>
            INSERT INTO chat_live_segment
                (live_id, segment_seq, direction, start_ms, end_ms,
                 text_ref, text_hash, segment_state, confirmation_kind,
                 transcript_revision, confirmed_message_id, playback_state, playback_evidence,
                 gmt_create, gmt_modified)
            VALUES
            <foreach collection="segments" item="s" separator=",">
                (#{s.liveId}, #{s.segmentSeq}, #{s.direction}, #{s.startMs}, #{s.endMs},
                 #{s.textRef}, #{s.textHash}, #{s.segmentState}, #{s.confirmationKind},
                 #{s.transcriptRevision}, #{s.confirmedMessageId}, #{s.playbackState}, #{s.playbackEvidence},
                 UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))
            </foreach>
            ON DUPLICATE KEY UPDATE
                end_ms = VALUES(end_ms),
                text_ref = VALUES(text_ref),
                text_hash = VALUES(text_hash),
                segment_state = VALUES(segment_state),
                confirmation_kind = COALESCE(VALUES(confirmation_kind), confirmation_kind),
                transcript_revision = GREATEST(transcript_revision, VALUES(transcript_revision)),
                confirmed_message_id = COALESCE(VALUES(confirmed_message_id), confirmed_message_id),
                playback_state = VALUES(playback_state),
                playback_evidence = COALESCE(VALUES(playback_evidence), playback_evidence),
                gmt_modified = UTC_TIMESTAMP(6)
            </script>
            """)
    int batchUpsertSegments(@Param("segments") List<ChatLiveSegment> segments);

    @Select("""
            SELECT * FROM chat_live_segment
            WHERE live_id = #{liveId}
            ORDER BY segment_seq ASC
            """)
    @Results(
            id = "ChatLiveSegmentResult",
            value = {
                @Result(column = "live_id", property = "liveId", jdbcType = JdbcType.CHAR, id = true),
                @Result(column = "segment_seq", property = "segmentSeq", jdbcType = JdbcType.BIGINT, id = true),
                @Result(column = "direction", property = "direction", jdbcType = JdbcType.VARCHAR),
                @Result(column = "start_ms", property = "startMs", jdbcType = JdbcType.BIGINT),
                @Result(column = "end_ms", property = "endMs", jdbcType = JdbcType.BIGINT),
                @Result(column = "text_ref", property = "textRef", jdbcType = JdbcType.VARCHAR),
                @Result(column = "text_hash", property = "textHash", jdbcType = JdbcType.CHAR),
                @Result(column = "segment_state", property = "segmentState", jdbcType = JdbcType.VARCHAR),
                @Result(column = "confirmation_kind", property = "confirmationKind", jdbcType = JdbcType.VARCHAR),
                @Result(column = "transcript_revision", property = "transcriptRevision", jdbcType = JdbcType.BIGINT),
                @Result(column = "confirmed_message_id", property = "confirmedMessageId", jdbcType = JdbcType.BIGINT),
                @Result(column = "playback_state", property = "playbackState", jdbcType = JdbcType.VARCHAR),
                @Result(column = "playback_evidence", property = "playbackEvidence", jdbcType = JdbcType.LONGVARCHAR),
                @Result(column = "gmt_create", property = "gmtCreate", jdbcType = JdbcType.TIMESTAMP),
                @Result(column = "gmt_modified", property = "gmtModified", jdbcType = JdbcType.TIMESTAMP)
            })
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    List<ChatLiveSegment> listSegments(@Param("liveId") String liveId);
}
