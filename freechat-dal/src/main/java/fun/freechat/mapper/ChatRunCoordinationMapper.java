package fun.freechat.mapper;

import fun.freechat.model.ChatRunAttempt;
import fun.freechat.model.ChatRunEventRecord;
import fun.freechat.model.ChatRunQuota;
import fun.freechat.model.ChatRunRecord;
import fun.freechat.model.ChatRunScope;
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
 * Handwritten coordination, locking, CAS, and UTC clock mapper for FreeChat Harness S1 tables:
 * {@code chat_run_scope}, {@code chat_run_quota}, {@code chat_run}, {@code chat_run_event}, and
 * {@code chat_run_attempt}.
 */
@Mapper
public interface ChatRunCoordinationMapper {

    // -------------------------------------------------------------------------
    // Database UTC clock
    // -------------------------------------------------------------------------

    @Select("SELECT UTC_TIMESTAMP(6)")
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    LocalDateTime databaseNow();

    // -------------------------------------------------------------------------
    // 1. chat_run_scope
    // -------------------------------------------------------------------------

    @Insert("""
            INSERT INTO chat_run_scope
                (chat_id, user_id, character_uid, generation, status, revision,
                 gmt_create, gmt_modified)
            VALUES (#{chatId}, #{userId}, #{characterUid}, 1, 'active', 0,
                    UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))
            ON DUPLICATE KEY UPDATE chat_id = chat_id
            """)
    int initializeScope(
            @Param("chatId") String chatId,
            @Param("userId") String userId,
            @Param("characterUid") String characterUid);

    @Select("SELECT * FROM chat_run_scope WHERE chat_id = #{chatId}")
    @Results(
            id = "ChatRunScopeResult",
            value = {
                @Result(column = "chat_id", property = "chatId", jdbcType = JdbcType.VARCHAR, id = true),
                @Result(column = "user_id", property = "userId", jdbcType = JdbcType.VARCHAR),
                @Result(column = "character_uid", property = "characterUid", jdbcType = JdbcType.VARCHAR),
                @Result(column = "generation", property = "generation", jdbcType = JdbcType.BIGINT),
                @Result(column = "status", property = "status", jdbcType = JdbcType.VARCHAR),
                @Result(column = "revision", property = "revision", jdbcType = JdbcType.BIGINT),
                @Result(column = "active_run_id", property = "activeRunId", jdbcType = JdbcType.CHAR),
                @Result(column = "active_lease_until", property = "activeLeaseUntil", jdbcType = JdbcType.TIMESTAMP),
                @Result(column = "gmt_create", property = "gmtCreate", jdbcType = JdbcType.TIMESTAMP),
                @Result(column = "gmt_modified", property = "gmtModified", jdbcType = JdbcType.TIMESTAMP)
            })
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    Optional<ChatRunScope> findScope(@Param("chatId") String chatId);

    @Select("SELECT * FROM chat_run_scope WHERE chat_id = #{chatId} FOR UPDATE")
    @ResultMap("ChatRunScopeResult")
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    Optional<ChatRunScope> lockScope(@Param("chatId") String chatId);

    @Update("""
            UPDATE chat_run_scope
            SET active_run_id = #{runId},
                active_lease_until = #{leaseUntil},
                revision = revision + 1,
                gmt_modified = UTC_TIMESTAMP(6)
            WHERE chat_id = #{chatId}
              AND generation = #{expectedGeneration}
              AND status = 'active'
              AND (active_run_id IS NULL
                   OR active_run_id = #{runId}
                   OR active_lease_until IS NULL
                   OR active_lease_until <= UTC_TIMESTAMP(6))
            """)
    int setActiveRun(
            @Param("chatId") String chatId,
            @Param("expectedGeneration") long expectedGeneration,
            @Param("runId") String runId,
            @Param("leaseUntil") LocalDateTime leaseUntil);

    @Update("""
            UPDATE chat_run_scope
            SET active_run_id = NULL,
                active_lease_until = NULL,
                revision = revision + 1,
                gmt_modified = UTC_TIMESTAMP(6)
            WHERE chat_id = #{chatId}
              AND active_run_id = #{runId}
            """)
    int releaseActiveRun(@Param("chatId") String chatId, @Param("runId") String runId);

    @Update("""
            UPDATE chat_run_scope
            SET generation = generation + 1,
                status = COALESCE(#{newStatus}, status),
                active_run_id = NULL,
                active_lease_until = NULL,
                revision = revision + 1,
                gmt_modified = UTC_TIMESTAMP(6)
            WHERE chat_id = #{chatId}
            """)
    int advanceScopeGeneration(@Param("chatId") String chatId, @Param("newStatus") String newStatus);

    // -------------------------------------------------------------------------
    // 2. chat_run_quota (O(1) materialized ledger)
    // -------------------------------------------------------------------------

    @Insert("""
            INSERT INTO chat_run_quota
                (quota_subject, gmt_create, gmt_modified)
            VALUES (#{quotaSubject}, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))
            ON DUPLICATE KEY UPDATE quota_subject = quota_subject
            """)
    int initializeQuota(@Param("quotaSubject") String quotaSubject);

    @Insert("""
            INSERT INTO chat_run_quota
                (quota_subject, seeded, settled_tokens, settled_messages, revision,
                 gmt_create, gmt_modified)
            VALUES (#{quotaSubject}, 1, #{settledTokens}, #{settledMessages}, 1,
                    UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))
            ON DUPLICATE KEY UPDATE
                settled_tokens = IF(seeded = 0, VALUES(settled_tokens), settled_tokens),
                settled_messages = IF(seeded = 0, VALUES(settled_messages), settled_messages),
                revision = IF(seeded = 0, revision + 1, revision),
                gmt_modified = IF(seeded = 0, UTC_TIMESTAMP(6), gmt_modified),
                seeded = 1
            """)
    int seedQuotaIfUnseeded(
            @Param("quotaSubject") String quotaSubject,
            @Param("settledTokens") long settledTokens,
            @Param("settledMessages") long settledMessages);

    @Select("SELECT * FROM chat_run_quota WHERE quota_subject = #{quotaSubject}")
    @Results(
            id = "ChatRunQuotaResult",
            value = {
                @Result(column = "quota_subject", property = "quotaSubject", jdbcType = JdbcType.VARCHAR, id = true),
                @Result(column = "seeded", property = "seeded", jdbcType = JdbcType.TINYINT),
                @Result(column = "settled_tokens", property = "settledTokens", jdbcType = JdbcType.BIGINT),
                @Result(column = "settled_messages", property = "settledMessages", jdbcType = JdbcType.BIGINT),
                @Result(column = "reserved_tokens", property = "reservedTokens", jdbcType = JdbcType.BIGINT),
                @Result(column = "reserved_messages", property = "reservedMessages", jdbcType = JdbcType.BIGINT),
                @Result(column = "settled_live_seconds", property = "settledLiveSeconds", jdbcType = JdbcType.DECIMAL),
                @Result(
                        column = "reserved_live_seconds",
                        property = "reservedLiveSeconds",
                        jdbcType = JdbcType.DECIMAL),
                @Result(
                        column = "active_live_connections",
                        property = "activeLiveConnections",
                        jdbcType = JdbcType.INTEGER),
                @Result(column = "revision", property = "revision", jdbcType = JdbcType.BIGINT),
                @Result(column = "gmt_create", property = "gmtCreate", jdbcType = JdbcType.TIMESTAMP),
                @Result(column = "gmt_modified", property = "gmtModified", jdbcType = JdbcType.TIMESTAMP)
            })
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    Optional<ChatRunQuota> findQuota(@Param("quotaSubject") String quotaSubject);

    @Select("SELECT * FROM chat_run_quota WHERE quota_subject = #{quotaSubject} FOR UPDATE")
    @ResultMap("ChatRunQuotaResult")
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    Optional<ChatRunQuota> lockQuota(@Param("quotaSubject") String quotaSubject);

    @Update("""
            UPDATE chat_run_quota
            SET settled_tokens = GREATEST(0, CAST(settled_tokens AS SIGNED) + #{deltaSettledTokens}),
                settled_messages = GREATEST(0, CAST(settled_messages AS SIGNED) + #{deltaSettledMessages}),
                reserved_tokens = GREATEST(0, CAST(reserved_tokens AS SIGNED) + #{deltaReservedTokens}),
                reserved_messages = GREATEST(0, CAST(reserved_messages AS SIGNED) + #{deltaReservedMessages}),
                settled_live_seconds = GREATEST(0.000, settled_live_seconds + #{deltaSettledLiveSeconds}),
                reserved_live_seconds = GREATEST(0.000, reserved_live_seconds + #{deltaReservedLiveSeconds}),
                active_live_connections = GREATEST(0, CAST(active_live_connections AS SIGNED) + #{deltaActiveLiveConnections}),
                revision = revision + 1,
                gmt_modified = UTC_TIMESTAMP(6)
            WHERE quota_subject = #{quotaSubject}
            """)
    int adjustQuota(
            @Param("quotaSubject") String quotaSubject,
            @Param("deltaSettledTokens") long deltaSettledTokens,
            @Param("deltaSettledMessages") long deltaSettledMessages,
            @Param("deltaReservedTokens") long deltaReservedTokens,
            @Param("deltaReservedMessages") long deltaReservedMessages,
            @Param("deltaSettledLiveSeconds") BigDecimal deltaSettledLiveSeconds,
            @Param("deltaReservedLiveSeconds") BigDecimal deltaReservedLiveSeconds,
            @Param("deltaActiveLiveConnections") int deltaActiveLiveConnections);

    @Update("""
            UPDATE chat_run_quota
            SET seeded = 1,
                settled_tokens = #{settledTokens},
                settled_messages = #{settledMessages},
                revision = revision + 1,
                gmt_modified = UTC_TIMESTAMP(6)
            WHERE quota_subject = #{quotaSubject}
            """)
    int reconcileTextQuota(
            @Param("quotaSubject") String quotaSubject,
            @Param("settledTokens") long settledTokens,
            @Param("settledMessages") long settledMessages);

    // -------------------------------------------------------------------------
    // 3. chat_run
    // -------------------------------------------------------------------------

    @Insert("""
            INSERT INTO chat_run
                (run_id, chat_id, user_id, character_uid, backend_id, generation,
                 driver, causal_run_id, root_run_id, client_request_id, request_hash, request_ref,
                 source_live_id, connection_generation, delegation_id, target_version,
                 state, phase, revision, last_seq, claim_token, claim_epoch, lease_until,
                 deadline, next_wake_at, retry_at, retry_count, cancel_requested_at,
                 memory_turn_id, source_message_id, result_message_id,
                 prompt_binding, budget_limits, budget_reserved, budget_reported,
                 checkpoint_ref, result_ref, error_code, completed_at, gc_after,
                 gmt_create, gmt_modified)
            VALUES (#{runId}, #{chatId}, #{userId}, #{characterUid}, #{backendId}, #{generation},
                    #{driver}, #{causalRunId}, #{rootRunId}, #{clientRequestId}, #{requestHash}, #{requestRef},
                    #{sourceLiveId}, #{connectionGeneration}, #{delegationId}, #{targetVersion},
                    #{state}, #{phase}, #{revision}, #{lastSeq}, #{claimToken}, #{claimEpoch}, #{leaseUntil},
                    #{deadline}, #{nextWakeAt}, #{retryAt}, #{retryCount}, #{cancelRequestedAt},
                    #{memoryTurnId}, #{sourceMessageId}, #{resultMessageId},
                    #{promptBinding}, #{budgetLimits}, #{budgetReserved}, #{budgetReported},
                    #{checkpointRef}, #{resultRef}, #{errorCode}, #{completedAt}, #{gcAfter},
                    #{gmtCreate}, #{gmtModified})
            """)
    int insertRun(ChatRunRecord run);

    @Select("SELECT * FROM chat_run WHERE run_id = #{runId}")
    @Results(
            id = "ChatRunRecordResult",
            value = {
                @Result(column = "run_id", property = "runId", jdbcType = JdbcType.CHAR, id = true),
                @Result(column = "chat_id", property = "chatId", jdbcType = JdbcType.VARCHAR),
                @Result(column = "user_id", property = "userId", jdbcType = JdbcType.VARCHAR),
                @Result(column = "character_uid", property = "characterUid", jdbcType = JdbcType.VARCHAR),
                @Result(column = "backend_id", property = "backendId", jdbcType = JdbcType.VARCHAR),
                @Result(column = "generation", property = "generation", jdbcType = JdbcType.BIGINT),
                @Result(column = "driver", property = "driver", jdbcType = JdbcType.VARCHAR),
                @Result(column = "causal_run_id", property = "causalRunId", jdbcType = JdbcType.CHAR),
                @Result(column = "root_run_id", property = "rootRunId", jdbcType = JdbcType.CHAR),
                @Result(column = "client_request_id", property = "clientRequestId", jdbcType = JdbcType.VARCHAR),
                @Result(column = "request_hash", property = "requestHash", jdbcType = JdbcType.CHAR),
                @Result(column = "request_ref", property = "requestRef", jdbcType = JdbcType.VARCHAR),
                @Result(column = "source_live_id", property = "sourceLiveId", jdbcType = JdbcType.CHAR),
                @Result(
                        column = "connection_generation",
                        property = "connectionGeneration",
                        jdbcType = JdbcType.BIGINT),
                @Result(column = "delegation_id", property = "delegationId", jdbcType = JdbcType.VARCHAR),
                @Result(column = "target_version", property = "targetVersion", jdbcType = JdbcType.BIGINT),
                @Result(column = "state", property = "state", jdbcType = JdbcType.VARCHAR),
                @Result(column = "phase", property = "phase", jdbcType = JdbcType.VARCHAR),
                @Result(column = "revision", property = "revision", jdbcType = JdbcType.BIGINT),
                @Result(column = "last_seq", property = "lastSeq", jdbcType = JdbcType.BIGINT),
                @Result(column = "claim_token", property = "claimToken", jdbcType = JdbcType.CHAR),
                @Result(column = "claim_epoch", property = "claimEpoch", jdbcType = JdbcType.BIGINT),
                @Result(column = "lease_until", property = "leaseUntil", jdbcType = JdbcType.TIMESTAMP),
                @Result(column = "deadline", property = "deadline", jdbcType = JdbcType.TIMESTAMP),
                @Result(column = "next_wake_at", property = "nextWakeAt", jdbcType = JdbcType.TIMESTAMP),
                @Result(column = "retry_at", property = "retryAt", jdbcType = JdbcType.TIMESTAMP),
                @Result(column = "retry_count", property = "retryCount", jdbcType = JdbcType.INTEGER),
                @Result(column = "cancel_requested_at", property = "cancelRequestedAt", jdbcType = JdbcType.TIMESTAMP),
                @Result(column = "memory_turn_id", property = "memoryTurnId", jdbcType = JdbcType.CHAR),
                @Result(column = "source_message_id", property = "sourceMessageId", jdbcType = JdbcType.BIGINT),
                @Result(column = "result_message_id", property = "resultMessageId", jdbcType = JdbcType.BIGINT),
                @Result(column = "prompt_binding", property = "promptBinding", jdbcType = JdbcType.LONGVARCHAR),
                @Result(column = "budget_limits", property = "budgetLimits", jdbcType = JdbcType.LONGVARCHAR),
                @Result(column = "budget_reserved", property = "budgetReserved", jdbcType = JdbcType.LONGVARCHAR),
                @Result(column = "budget_reported", property = "budgetReported", jdbcType = JdbcType.LONGVARCHAR),
                @Result(column = "checkpoint_ref", property = "checkpointRef", jdbcType = JdbcType.VARCHAR),
                @Result(column = "result_ref", property = "resultRef", jdbcType = JdbcType.VARCHAR),
                @Result(column = "error_code", property = "errorCode", jdbcType = JdbcType.VARCHAR),
                @Result(column = "completed_at", property = "completedAt", jdbcType = JdbcType.TIMESTAMP),
                @Result(column = "gc_after", property = "gcAfter", jdbcType = JdbcType.TIMESTAMP),
                @Result(column = "gmt_create", property = "gmtCreate", jdbcType = JdbcType.TIMESTAMP),
                @Result(column = "gmt_modified", property = "gmtModified", jdbcType = JdbcType.TIMESTAMP)
            })
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    Optional<ChatRunRecord> findRun(@Param("runId") String runId);

    @Select("SELECT * FROM chat_run WHERE run_id = #{runId} FOR UPDATE")
    @ResultMap("ChatRunRecordResult")
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    Optional<ChatRunRecord> lockRun(@Param("runId") String runId);

    @Select("""
            SELECT * FROM chat_run
            WHERE chat_id = #{chatId}
              AND generation = #{generation}
              AND client_request_id = #{clientRequestId}
            """)
    @ResultMap("ChatRunRecordResult")
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    Optional<ChatRunRecord> findRunByClientRequest(
            @Param("chatId") String chatId,
            @Param("generation") long generation,
            @Param("clientRequestId") String clientRequestId);

    @Select("""
            SELECT * FROM chat_run
            WHERE source_live_id = #{sourceLiveId}
              AND connection_generation = #{connectionGeneration}
              AND delegation_id = #{delegationId}
            """)
    @ResultMap("ChatRunRecordResult")
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    Optional<ChatRunRecord> findRunByLiveDelegation(
            @Param("sourceLiveId") String sourceLiveId,
            @Param("connectionGeneration") long connectionGeneration,
            @Param("delegationId") String delegationId);

    @Select("""
            SELECT run_id FROM chat_run
            WHERE state IN ('QUEUED', 'RETRY_WAIT', 'RUNNING', 'WAITING_APPROVAL', 'WAITING_EXTERNAL')
              AND driver IN ('TASK', 'LIVE_DELEGATION')
              AND next_wake_at IS NOT NULL
              AND next_wake_at <= UTC_TIMESTAMP(6)
            ORDER BY next_wake_at, run_id
            LIMIT #{batchSize}
            FOR UPDATE SKIP LOCKED
            """)
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    List<String> selectWakeableTaskRunIds(@Param("batchSize") int batchSize);

    @Select("""
            SELECT run_id FROM chat_run
            WHERE state = 'QUEUED'
              AND driver = 'FOREGROUND'
              AND next_wake_at IS NOT NULL
              AND next_wake_at <= UTC_TIMESTAMP(6)
            ORDER BY next_wake_at, run_id
            LIMIT #{batchSize}
            FOR UPDATE SKIP LOCKED
            """)
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    List<String> selectWakeableForegroundRunIds(@Param("batchSize") int batchSize);

    @Update("""
            UPDATE chat_run
            SET state = 'RUNNING',
                phase = #{phase},
                claim_token = #{claimToken},
                claim_epoch = claim_epoch + 1,
                lease_until = #{leaseUntil},
                next_wake_at = LEAST(#{leaseUntil}, deadline),
                memory_turn_id = COALESCE(#{memoryTurnId}, memory_turn_id),
                source_message_id = COALESCE(#{sourceMessageId}, source_message_id),
                revision = revision + 1,
                gmt_modified = UTC_TIMESTAMP(6)
            WHERE run_id = #{runId}
              AND generation = #{expectedGeneration}
              AND revision = #{expectedRevision}
              AND state IN ('QUEUED', 'RETRY_WAIT', 'RUNNING', 'WAITING_APPROVAL', 'WAITING_EXTERNAL')
              AND (claim_token IS NULL OR lease_until IS NULL OR lease_until <= UTC_TIMESTAMP(6))
            """)
    int claimRun(
            @Param("runId") String runId,
            @Param("expectedGeneration") long expectedGeneration,
            @Param("expectedRevision") long expectedRevision,
            @Param("claimToken") String claimToken,
            @Param("leaseUntil") LocalDateTime leaseUntil,
            @Param("phase") String phase,
            @Param("memoryTurnId") String memoryTurnId,
            @Param("sourceMessageId") Long sourceMessageId);

    @Update("""
            UPDATE chat_run
            SET lease_until = LEAST(#{leaseUntil}, deadline),
                next_wake_at = LEAST(#{leaseUntil}, deadline),
                revision = revision + 1,
                gmt_modified = UTC_TIMESTAMP(6)
            WHERE run_id = #{runId}
              AND claim_token = #{claimToken}
              AND claim_epoch = #{claimEpoch}
              AND state NOT IN ('SUCCEEDED', 'FAILED', 'CANCELLED', 'TIMED_OUT', 'NEEDS_RESTART')
              AND deadline > UTC_TIMESTAMP(6)
            """)
    int renewRunLease(
            @Param("runId") String runId,
            @Param("claimToken") String claimToken,
            @Param("claimEpoch") long claimEpoch,
            @Param("leaseUntil") LocalDateTime leaseUntil);

    @Update("""
            UPDATE chat_run
            SET cancel_requested_at = COALESCE(cancel_requested_at, UTC_TIMESTAMP(6)),
                revision = revision + 1,
                gmt_modified = UTC_TIMESTAMP(6)
            WHERE run_id = #{runId}
              AND target_version = #{expectedTargetVersion}
              AND state NOT IN ('SUCCEEDED', 'FAILED', 'CANCELLED', 'TIMED_OUT', 'NEEDS_RESTART')
            """)
    int requestRunCancel(
            @Param("runId") String runId, @Param("expectedTargetVersion") long expectedTargetVersion);

    @Update("""
            UPDATE chat_run
            SET state = 'CANCELLED',
                phase = 'cancelled',
                cancel_requested_at = COALESCE(cancel_requested_at, UTC_TIMESTAMP(6)),
                next_wake_at = NULL,
                completed_at = UTC_TIMESTAMP(6),
                gc_after = #{gcAfter},
                revision = revision + 1,
                gmt_modified = UTC_TIMESTAMP(6)
            WHERE run_id = #{runId}
              AND target_version = #{expectedTargetVersion}
              AND state = 'QUEUED'
              AND claim_token IS NULL
            """)
    int cancelQueuedRun(
            @Param("runId") String runId,
            @Param("expectedTargetVersion") long expectedTargetVersion,
            @Param("gcAfter") LocalDateTime gcAfter);

    @Update("""
            UPDATE chat_run
            SET state = #{terminalState},
                phase = #{phase},
                result_message_id = COALESCE(#{resultMessageId}, result_message_id),
                result_ref = COALESCE(#{resultRef}, result_ref),
                error_code = #{errorCode},
                budget_reserved = COALESCE(#{budgetReserved}, budget_reserved),
                budget_reported = COALESCE(#{budgetReported}, budget_reported),
                next_wake_at = NULL,
                completed_at = UTC_TIMESTAMP(6),
                gc_after = #{gcAfter},
                revision = revision + 1,
                gmt_modified = UTC_TIMESTAMP(6)
            WHERE run_id = #{runId}
              AND claim_token = #{claimToken}
              AND claim_epoch = #{claimEpoch}
              AND target_version = #{expectedTargetVersion}
              AND state NOT IN ('SUCCEEDED', 'FAILED', 'CANCELLED', 'TIMED_OUT', 'NEEDS_RESTART')
            """)
    int completeRun(
            @Param("runId") String runId,
            @Param("claimToken") String claimToken,
            @Param("claimEpoch") long claimEpoch,
            @Param("expectedTargetVersion") long expectedTargetVersion,
            @Param("terminalState") String terminalState,
            @Param("phase") String phase,
            @Param("resultMessageId") Long resultMessageId,
            @Param("resultRef") String resultRef,
            @Param("errorCode") String errorCode,
            @Param("budgetReserved") String budgetReserved,
            @Param("budgetReported") String budgetReported,
            @Param("gcAfter") LocalDateTime gcAfter);

    @Update("""
            UPDATE chat_run
            SET state = 'FAILED',
                phase = 'submit_failed',
                error_code = #{errorCode},
                next_wake_at = NULL,
                completed_at = UTC_TIMESTAMP(6),
                gc_after = #{gcAfter},
                revision = revision + 1,
                gmt_modified = UTC_TIMESTAMP(6)
            WHERE run_id = #{runId}
              AND state = 'QUEUED'
              AND claim_token IS NULL
            """)
    int failQueuedRun(
            @Param("runId") String runId,
            @Param("errorCode") String errorCode,
            @Param("gcAfter") LocalDateTime gcAfter);

    @Update("""
            UPDATE chat_run
            SET last_seq = #{seq},
                gmt_modified = UTC_TIMESTAMP(6)
            WHERE run_id = #{runId}
              AND last_seq < #{seq}
            """)
    int advanceRunLastSeq(@Param("runId") String runId, @Param("seq") long seq);

    @Select("""
            SELECT run_id FROM chat_run
            WHERE gc_after IS NOT NULL
              AND gc_after <= UTC_TIMESTAMP(6)
            ORDER BY gc_after, run_id
            LIMIT #{batchSize}
            """)
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    List<String> selectGcEligibleRunIds(@Param("batchSize") int batchSize);

    // -------------------------------------------------------------------------
    // 4. chat_run_event (coarse lifecycle checkpoints only)
    // -------------------------------------------------------------------------

    @Insert("""
            INSERT IGNORE INTO chat_run_event
                (run_id, seq, event_key, event_type, schema_version, visibility,
                 payload, timestamp, gmt_create, gmt_modified)
            VALUES (#{runId}, #{seq}, #{eventKey}, #{eventType}, #{schemaVersion}, #{visibility},
                    #{payload}, #{timestamp}, #{gmtCreate}, #{gmtModified})
            """)
    int insertEventIgnore(ChatRunEventRecord event);

    @Select("SELECT * FROM chat_run_event WHERE run_id = #{runId} AND event_key = #{eventKey}")
    @Results(
            id = "ChatRunEventRecordResult",
            value = {
                @Result(column = "run_id", property = "runId", jdbcType = JdbcType.CHAR, id = true),
                @Result(column = "seq", property = "seq", jdbcType = JdbcType.BIGINT, id = true),
                @Result(column = "event_key", property = "eventKey", jdbcType = JdbcType.VARCHAR),
                @Result(column = "event_type", property = "eventType", jdbcType = JdbcType.VARCHAR),
                @Result(column = "schema_version", property = "schemaVersion", jdbcType = JdbcType.INTEGER),
                @Result(column = "visibility", property = "visibility", jdbcType = JdbcType.VARCHAR),
                @Result(column = "payload", property = "payload", jdbcType = JdbcType.LONGVARCHAR),
                @Result(column = "timestamp", property = "timestamp", jdbcType = JdbcType.TIMESTAMP),
                @Result(column = "gmt_create", property = "gmtCreate", jdbcType = JdbcType.TIMESTAMP),
                @Result(column = "gmt_modified", property = "gmtModified", jdbcType = JdbcType.TIMESTAMP)
            })
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    Optional<ChatRunEventRecord> findEventByKey(@Param("runId") String runId, @Param("eventKey") String eventKey);

    @Select("""
            SELECT * FROM chat_run_event
            WHERE run_id = #{runId}
              AND seq > #{afterSeq}
            ORDER BY seq ASC
            LIMIT #{limit}
            """)
    @ResultMap("ChatRunEventRecordResult")
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    List<ChatRunEventRecord> listEventsAfterSeq(
            @Param("runId") String runId, @Param("afterSeq") long afterSeq, @Param("limit") int limit);

    @Select("""
            SELECT * FROM chat_run_event
            WHERE run_id = #{runId}
              AND visibility = #{visibility}
              AND seq > #{afterSeq}
            ORDER BY seq ASC
            LIMIT #{limit}
            """)
    @ResultMap("ChatRunEventRecordResult")
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    List<ChatRunEventRecord> listVisibleEventsAfterSeq(
            @Param("runId") String runId,
            @Param("visibility") String visibility,
            @Param("afterSeq") long afterSeq,
            @Param("limit") int limit);

    @Select("SELECT COUNT(*) FROM chat_run_event WHERE run_id = #{runId}")
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    long countEventsByRun(@Param("runId") String runId);

    // -------------------------------------------------------------------------
    // 5. chat_run_attempt
    // -------------------------------------------------------------------------

    @Insert("""
            INSERT INTO chat_run_attempt
                (attempt_id, run_id, target_version, step_no, attempt_no, state,
                 model_id, capability_hash, request_hash, request_ref, provider_request_id,
                 quota_subject, reservation, reported_usage, usage_status,
                 error_code, diagnostic_ref, dispatch_at, completed_at,
                 gmt_create, gmt_modified)
            VALUES (#{attemptId}, #{runId}, #{targetVersion}, #{stepNo}, #{attemptNo}, #{state},
                    #{modelId}, #{capabilityHash}, #{requestHash}, #{requestRef}, #{providerRequestId},
                    #{quotaSubject}, #{reservation}, #{reportedUsage}, #{usageStatus},
                    #{errorCode}, #{diagnosticRef}, #{dispatchAt}, #{completedAt},
                    #{gmtCreate}, #{gmtModified})
            """)
    int insertAttempt(ChatRunAttempt attempt);

    @Select("SELECT * FROM chat_run_attempt WHERE attempt_id = #{attemptId}")
    @Results(
            id = "ChatRunAttemptResult",
            value = {
                @Result(column = "attempt_id", property = "attemptId", jdbcType = JdbcType.CHAR, id = true),
                @Result(column = "run_id", property = "runId", jdbcType = JdbcType.CHAR),
                @Result(column = "target_version", property = "targetVersion", jdbcType = JdbcType.BIGINT),
                @Result(column = "step_no", property = "stepNo", jdbcType = JdbcType.INTEGER),
                @Result(column = "attempt_no", property = "attemptNo", jdbcType = JdbcType.INTEGER),
                @Result(column = "state", property = "state", jdbcType = JdbcType.VARCHAR),
                @Result(column = "model_id", property = "modelId", jdbcType = JdbcType.VARCHAR),
                @Result(column = "capability_hash", property = "capabilityHash", jdbcType = JdbcType.CHAR),
                @Result(column = "request_hash", property = "requestHash", jdbcType = JdbcType.CHAR),
                @Result(column = "request_ref", property = "requestRef", jdbcType = JdbcType.VARCHAR),
                @Result(column = "provider_request_id", property = "providerRequestId", jdbcType = JdbcType.VARCHAR),
                @Result(column = "quota_subject", property = "quotaSubject", jdbcType = JdbcType.VARCHAR),
                @Result(column = "reservation", property = "reservation", jdbcType = JdbcType.LONGVARCHAR),
                @Result(column = "reported_usage", property = "reportedUsage", jdbcType = JdbcType.LONGVARCHAR),
                @Result(column = "usage_status", property = "usageStatus", jdbcType = JdbcType.VARCHAR),
                @Result(column = "error_code", property = "errorCode", jdbcType = JdbcType.VARCHAR),
                @Result(column = "diagnostic_ref", property = "diagnosticRef", jdbcType = JdbcType.VARCHAR),
                @Result(column = "dispatch_at", property = "dispatchAt", jdbcType = JdbcType.TIMESTAMP),
                @Result(column = "completed_at", property = "completedAt", jdbcType = JdbcType.TIMESTAMP),
                @Result(column = "gmt_create", property = "gmtCreate", jdbcType = JdbcType.TIMESTAMP),
                @Result(column = "gmt_modified", property = "gmtModified", jdbcType = JdbcType.TIMESTAMP)
            })
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    Optional<ChatRunAttempt> findAttempt(@Param("attemptId") String attemptId);

    @Select("SELECT * FROM chat_run_attempt WHERE attempt_id = #{attemptId} FOR UPDATE")
    @ResultMap("ChatRunAttemptResult")
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    Optional<ChatRunAttempt> lockAttempt(@Param("attemptId") String attemptId);

    @Select("""
            SELECT * FROM chat_run_attempt
            WHERE run_id = #{runId}
              AND target_version = #{targetVersion}
              AND step_no = #{stepNo}
              AND attempt_no = #{attemptNo}
            """)
    @ResultMap("ChatRunAttemptResult")
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    Optional<ChatRunAttempt> findAttemptByIdentity(
            @Param("runId") String runId,
            @Param("targetVersion") long targetVersion,
            @Param("stepNo") int stepNo,
            @Param("attemptNo") int attemptNo);

    @Update("""
            UPDATE chat_run_attempt
            SET state = #{state},
                provider_request_id = COALESCE(#{providerRequestId}, provider_request_id),
                reported_usage = COALESCE(#{reportedUsage}, reported_usage),
                usage_status = #{usageStatus},
                error_code = COALESCE(#{errorCode}, error_code),
                diagnostic_ref = COALESCE(#{diagnosticRef}, diagnostic_ref),
                completed_at = COALESCE(completed_at, UTC_TIMESTAMP(6)),
                gmt_modified = UTC_TIMESTAMP(6)
            WHERE attempt_id = #{attemptId}
              AND usage_status IN ('PENDING', 'UNKNOWN')
            """)
    int settleAttempt(
            @Param("attemptId") String attemptId,
            @Param("state") String state,
            @Param("providerRequestId") String providerRequestId,
            @Param("reportedUsage") String reportedUsage,
            @Param("usageStatus") String usageStatus,
            @Param("errorCode") String errorCode,
            @Param("diagnosticRef") String diagnosticRef);

    @Select("""
            SELECT * FROM chat_run_attempt
            WHERE quota_subject = #{quotaSubject}
              AND state IN ('DISPATCH_INTENT', 'IN_FLIGHT', 'UNKNOWN')
            ORDER BY attempt_id ASC
            LIMIT #{limit}
            """)
    @ResultMap("ChatRunAttemptResult")
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    List<ChatRunAttempt> listUnsettledAttemptsByQuotaSubject(
            @Param("quotaSubject") String quotaSubject, @Param("limit") int limit);
}
