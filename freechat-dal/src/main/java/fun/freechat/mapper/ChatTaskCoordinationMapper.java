package fun.freechat.mapper;

import fun.freechat.model.ChatRunDelivery;
import fun.freechat.model.ChatRunToolCall;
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
 * Handwritten S2 coordination mapper for {@code chat_run_tool_call}, {@code chat_run_delivery},
 * and task pause/checkpoint/retarget transitions on {@code chat_run}.
 */
@Mapper
public interface ChatTaskCoordinationMapper {

    // -------------------------------------------------------------------------
    // Task state transitions on chat_run
    // -------------------------------------------------------------------------

    @Update("""
            UPDATE chat_run
            SET state = #{waitState},
                phase = #{phase},
                claim_token = NULL,
                lease_until = NULL,
                next_wake_at = LEAST(COALESCE(#{wakeAt}, deadline), deadline),
                retry_at = #{retryAt},
                retry_count = COALESCE(#{retryCount}, retry_count),
                checkpoint_ref = COALESCE(#{checkpointRef}, checkpoint_ref),
                revision = revision + 1,
                gmt_modified = UTC_TIMESTAMP(6)
            WHERE run_id = #{runId}
              AND claim_token = #{claimToken}
              AND claim_epoch = #{claimEpoch}
              AND target_version = #{expectedTargetVersion}
              AND state NOT IN ('SUCCEEDED', 'PARTIAL', 'FAILED', 'CANCELLED', 'TIMED_OUT', 'UNKNOWN', 'NEEDS_RESTART')
            """)
    int pauseRunForWait(
            @Param("runId") String runId,
            @Param("claimToken") String claimToken,
            @Param("claimEpoch") long claimEpoch,
            @Param("expectedTargetVersion") long expectedTargetVersion,
            @Param("waitState") String waitState,
            @Param("phase") String phase,
            @Param("wakeAt") LocalDateTime wakeAt,
            @Param("retryAt") LocalDateTime retryAt,
            @Param("retryCount") Integer retryCount,
            @Param("checkpointRef") String checkpointRef);

    @Update("""
            UPDATE chat_run
            SET checkpoint_ref = #{checkpointRef},
                revision = revision + 1,
                gmt_modified = UTC_TIMESTAMP(6)
            WHERE run_id = #{runId}
              AND claim_token = #{claimToken}
              AND claim_epoch = #{claimEpoch}
              AND target_version = #{expectedTargetVersion}
            """)
    int updateRunCheckpoint(
            @Param("runId") String runId,
            @Param("claimToken") String claimToken,
            @Param("claimEpoch") long claimEpoch,
            @Param("expectedTargetVersion") long expectedTargetVersion,
            @Param("checkpointRef") String checkpointRef);

    @Update("""
            UPDATE chat_run
            SET state = 'QUEUED',
                phase = 'resumed',
                claim_token = NULL,
                lease_until = NULL,
                next_wake_at = UTC_TIMESTAMP(6),
                revision = revision + 1,
                gmt_modified = UTC_TIMESTAMP(6)
            WHERE run_id = #{runId}
              AND target_version = #{expectedTargetVersion}
              AND state IN ('WAITING_APPROVAL', 'WAITING_EXTERNAL', 'RETRY_WAIT')
            """)
    int resumeWaitingRun(
            @Param("runId") String runId, @Param("expectedTargetVersion") long expectedTargetVersion);

    @Update("""
            UPDATE chat_run
            SET target_version = target_version + 1,
                state = 'QUEUED',
                phase = 'retargeted',
                claim_token = NULL,
                lease_until = NULL,
                next_wake_at = UTC_TIMESTAMP(6),
                request_hash = #{newRequestHash},
                request_ref = #{newRequestRef},
                revision = revision + 1,
                gmt_modified = UTC_TIMESTAMP(6)
            WHERE run_id = #{runId}
              AND target_version = #{expectedTargetVersion}
              AND state NOT IN ('SUCCEEDED', 'PARTIAL', 'FAILED', 'CANCELLED', 'TIMED_OUT', 'UNKNOWN', 'NEEDS_RESTART')
            """)
    int retargetRun(
            @Param("runId") String runId,
            @Param("expectedTargetVersion") long expectedTargetVersion,
            @Param("newRequestHash") String newRequestHash,
            @Param("newRequestRef") String newRequestRef);

    // -------------------------------------------------------------------------
    // 6. chat_run_tool_call
    // -------------------------------------------------------------------------

    @Insert("""
            INSERT INTO chat_run_tool_call
                (tool_call_id, run_id, target_version, step_no, ordinal, provider_tool_id,
                 tool_name, capability_hash, arguments_hash, arguments_ref, effect, state,
                 idempotency_key, receipt_ref, result_ref, approval_hash, approval_expires_at,
                 approval_state, decision_user_id, decision_at, error_code, started_at, settled_at,
                 gmt_create, gmt_modified)
            VALUES (#{toolCallId}, #{runId}, #{targetVersion}, #{stepNo}, #{ordinal}, #{providerToolId},
                    #{toolName}, #{capabilityHash}, #{argumentsHash}, #{argumentsRef}, #{effect}, #{state},
                    #{idempotencyKey}, #{receiptRef}, #{resultRef}, #{approvalHash}, #{approvalExpiresAt},
                    #{approvalState}, #{decisionUserId}, #{decisionAt}, #{errorCode}, #{startedAt}, #{settledAt},
                    #{gmtCreate}, #{gmtModified})
            """)
    int insertToolCall(ChatRunToolCall call);

    @Select("SELECT * FROM chat_run_tool_call WHERE tool_call_id = #{toolCallId}")
    @Results(
            id = "ChatRunToolCallResult",
            value = {
                @Result(column = "tool_call_id", property = "toolCallId", jdbcType = JdbcType.CHAR, id = true),
                @Result(column = "run_id", property = "runId", jdbcType = JdbcType.CHAR),
                @Result(column = "target_version", property = "targetVersion", jdbcType = JdbcType.BIGINT),
                @Result(column = "step_no", property = "stepNo", jdbcType = JdbcType.INTEGER),
                @Result(column = "ordinal", property = "ordinal", jdbcType = JdbcType.INTEGER),
                @Result(column = "provider_tool_id", property = "providerToolId", jdbcType = JdbcType.VARCHAR),
                @Result(column = "tool_name", property = "toolName", jdbcType = JdbcType.VARCHAR),
                @Result(column = "capability_hash", property = "capabilityHash", jdbcType = JdbcType.CHAR),
                @Result(column = "arguments_hash", property = "argumentsHash", jdbcType = JdbcType.CHAR),
                @Result(column = "arguments_ref", property = "argumentsRef", jdbcType = JdbcType.VARCHAR),
                @Result(column = "effect", property = "effect", jdbcType = JdbcType.VARCHAR),
                @Result(column = "state", property = "state", jdbcType = JdbcType.VARCHAR),
                @Result(column = "idempotency_key", property = "idempotencyKey", jdbcType = JdbcType.VARCHAR),
                @Result(column = "receipt_ref", property = "receiptRef", jdbcType = JdbcType.VARCHAR),
                @Result(column = "result_ref", property = "resultRef", jdbcType = JdbcType.VARCHAR),
                @Result(column = "approval_hash", property = "approvalHash", jdbcType = JdbcType.CHAR),
                @Result(column = "approval_expires_at", property = "approvalExpiresAt", jdbcType = JdbcType.TIMESTAMP),
                @Result(column = "approval_state", property = "approvalState", jdbcType = JdbcType.VARCHAR),
                @Result(column = "decision_user_id", property = "decisionUserId", jdbcType = JdbcType.VARCHAR),
                @Result(column = "decision_at", property = "decisionAt", jdbcType = JdbcType.TIMESTAMP),
                @Result(column = "error_code", property = "errorCode", jdbcType = JdbcType.VARCHAR),
                @Result(column = "started_at", property = "startedAt", jdbcType = JdbcType.TIMESTAMP),
                @Result(column = "settled_at", property = "settledAt", jdbcType = JdbcType.TIMESTAMP),
                @Result(column = "gmt_create", property = "gmtCreate", jdbcType = JdbcType.TIMESTAMP),
                @Result(column = "gmt_modified", property = "gmtModified", jdbcType = JdbcType.TIMESTAMP)
            })
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    Optional<ChatRunToolCall> findToolCall(@Param("toolCallId") String toolCallId);

    @Select("SELECT * FROM chat_run_tool_call WHERE tool_call_id = #{toolCallId} FOR UPDATE")
    @ResultMap("ChatRunToolCallResult")
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    Optional<ChatRunToolCall> lockToolCall(@Param("toolCallId") String toolCallId);

    @Select("""
            SELECT * FROM chat_run_tool_call
            WHERE run_id = #{runId}
              AND target_version = #{targetVersion}
              AND step_no = #{stepNo}
            ORDER BY ordinal ASC
            """)
    @ResultMap("ChatRunToolCallResult")
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    List<ChatRunToolCall> listToolCallsForStep(
            @Param("runId") String runId,
            @Param("targetVersion") long targetVersion,
            @Param("stepNo") int stepNo);

    @Update("""
            UPDATE chat_run_tool_call
            SET state = 'DISPATCHED',
                idempotency_key = COALESCE(idempotency_key, #{idempotencyKey}),
                started_at = COALESCE(started_at, UTC_TIMESTAMP(6)),
                gmt_modified = UTC_TIMESTAMP(6)
            WHERE tool_call_id = #{toolCallId}
              AND state IN ('PREPARED', 'WAITING_APPROVAL')
              AND (approval_state = 'none' OR approval_state = 'approved')
            """)
    int markToolCallDispatched(
            @Param("toolCallId") String toolCallId, @Param("idempotencyKey") String idempotencyKey);

    @Update("""
            UPDATE chat_run_tool_call
            SET state = #{finalState},
                receipt_ref = COALESCE(#{receiptRef}, receipt_ref),
                result_ref = COALESCE(#{resultRef}, result_ref),
                error_code = #{errorCode},
                settled_at = UTC_TIMESTAMP(6),
                gmt_modified = UTC_TIMESTAMP(6)
            WHERE tool_call_id = #{toolCallId}
              AND state IN ('PREPARED', 'WAITING_APPROVAL', 'DISPATCHED')
            """)
    int recordToolCallReceipt(
            @Param("toolCallId") String toolCallId,
            @Param("finalState") String finalState,
            @Param("receiptRef") String receiptRef,
            @Param("resultRef") String resultRef,
            @Param("errorCode") String errorCode);

    @Update("""
            UPDATE chat_run_tool_call
            SET approval_state = #{decisionState},
                state = #{nextCallState},
                decision_user_id = #{decisionUserId},
                decision_at = UTC_TIMESTAMP(6),
                gmt_modified = UTC_TIMESTAMP(6)
            WHERE tool_call_id = #{toolCallId}
              AND run_id = #{runId}
              AND target_version = #{expectedTargetVersion}
              AND approval_hash = #{approvalHash}
              AND approval_state = 'pending'
              AND (approval_expires_at IS NULL OR approval_expires_at > UTC_TIMESTAMP(6))
            """)
    int decideToolCallApproval(
            @Param("toolCallId") String toolCallId,
            @Param("runId") String runId,
            @Param("expectedTargetVersion") long expectedTargetVersion,
            @Param("approvalHash") String approvalHash,
            @Param("decisionState") String decisionState,
            @Param("nextCallState") String nextCallState,
            @Param("decisionUserId") String decisionUserId);

    @Select("""
            SELECT COUNT(*) FROM chat_run_tool_call
            WHERE run_id = #{runId}
              AND target_version = #{targetVersion}
              AND approval_state = 'pending'
            """)
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    long countPendingApprovals(@Param("runId") String runId, @Param("targetVersion") long targetVersion);

    @Update("""
            UPDATE chat_run_tool_call
            SET state = CASE WHEN state = 'DISPATCHED' THEN 'UNKNOWN' ELSE 'SUPERSEDED' END,
                gmt_modified = UTC_TIMESTAMP(6)
            WHERE run_id = #{runId}
              AND target_version < #{newTargetVersion}
              AND state IN ('PREPARED', 'WAITING_APPROVAL', 'DISPATCHED')
            """)
    int supersedeOlderToolCalls(@Param("runId") String runId, @Param("newTargetVersion") long newTargetVersion);

    // -------------------------------------------------------------------------
    // 7. chat_run_delivery (outbox)
    // -------------------------------------------------------------------------

    @Insert("""
            INSERT IGNORE INTO chat_run_delivery
                (delivery_id, source_run_id, target_version, chat_id, generation, destination,
                 live_id, connection_generation, result_hash, payload_ref, state, due_at,
                 claim_token, lease_until, destination_run_id, destination_message_id,
                 provider_event_id, delegation_id, error_code, gc_after, gmt_create, gmt_modified)
            VALUES (#{deliveryId}, #{sourceRunId}, #{targetVersion}, #{chatId}, #{generation}, #{destination},
                    #{liveId}, #{connectionGeneration}, #{resultHash}, #{payloadRef}, #{state}, #{dueAt},
                    #{claimToken}, #{leaseUntil}, #{destinationRunId}, #{destinationMessageId},
                    #{providerEventId}, #{delegationId}, #{errorCode}, #{gcAfter}, #{gmtCreate}, #{gmtModified})
            """)
    int insertDeliveryIgnore(ChatRunDelivery delivery);

    @Select("SELECT * FROM chat_run_delivery WHERE delivery_id = #{deliveryId}")
    @Results(
            id = "ChatRunDeliveryResult",
            value = {
                @Result(column = "delivery_id", property = "deliveryId", jdbcType = JdbcType.CHAR, id = true),
                @Result(column = "source_run_id", property = "sourceRunId", jdbcType = JdbcType.CHAR),
                @Result(column = "target_version", property = "targetVersion", jdbcType = JdbcType.BIGINT),
                @Result(column = "chat_id", property = "chatId", jdbcType = JdbcType.VARCHAR),
                @Result(column = "generation", property = "generation", jdbcType = JdbcType.BIGINT),
                @Result(column = "destination", property = "destination", jdbcType = JdbcType.VARCHAR),
                @Result(column = "live_id", property = "liveId", jdbcType = JdbcType.CHAR),
                @Result(
                        column = "connection_generation",
                        property = "connectionGeneration",
                        jdbcType = JdbcType.BIGINT),
                @Result(column = "result_hash", property = "resultHash", jdbcType = JdbcType.CHAR),
                @Result(column = "payload_ref", property = "payloadRef", jdbcType = JdbcType.VARCHAR),
                @Result(column = "state", property = "state", jdbcType = JdbcType.VARCHAR),
                @Result(column = "due_at", property = "dueAt", jdbcType = JdbcType.TIMESTAMP),
                @Result(column = "claim_token", property = "claimToken", jdbcType = JdbcType.CHAR),
                @Result(column = "lease_until", property = "leaseUntil", jdbcType = JdbcType.TIMESTAMP),
                @Result(column = "destination_run_id", property = "destinationRunId", jdbcType = JdbcType.CHAR),
                @Result(
                        column = "destination_message_id",
                        property = "destinationMessageId",
                        jdbcType = JdbcType.BIGINT),
                @Result(column = "provider_event_id", property = "providerEventId", jdbcType = JdbcType.VARCHAR),
                @Result(column = "delegation_id", property = "delegationId", jdbcType = JdbcType.VARCHAR),
                @Result(column = "error_code", property = "errorCode", jdbcType = JdbcType.VARCHAR),
                @Result(column = "gc_after", property = "gcAfter", jdbcType = JdbcType.TIMESTAMP),
                @Result(column = "gmt_create", property = "gmtCreate", jdbcType = JdbcType.TIMESTAMP),
                @Result(column = "gmt_modified", property = "gmtModified", jdbcType = JdbcType.TIMESTAMP)
            })
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    Optional<ChatRunDelivery> findDelivery(@Param("deliveryId") String deliveryId);

    @Select("SELECT * FROM chat_run_delivery WHERE delivery_id = #{deliveryId} FOR UPDATE")
    @ResultMap("ChatRunDeliveryResult")
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    Optional<ChatRunDelivery> lockDelivery(@Param("deliveryId") String deliveryId);

    @Select("""
            SELECT delivery_id FROM chat_run_delivery
            WHERE state = 'PENDING'
              AND due_at <= UTC_TIMESTAMP(6)
            ORDER BY due_at, delivery_id
            LIMIT #{batchSize}
            FOR UPDATE SKIP LOCKED
            """)
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    List<String> selectDueDeliveryIds(@Param("batchSize") int batchSize);

    @Update("""
            UPDATE chat_run_delivery
            SET state = 'CLAIMED',
                claim_token = #{claimToken},
                lease_until = #{leaseUntil},
                gmt_modified = UTC_TIMESTAMP(6)
            WHERE delivery_id = #{deliveryId}
              AND (state = 'PENDING' OR (state = 'CLAIMED' AND lease_until <= UTC_TIMESTAMP(6)))
            """)
    int claimDelivery(
            @Param("deliveryId") String deliveryId,
            @Param("claimToken") String claimToken,
            @Param("leaseUntil") LocalDateTime leaseUntil);

    @Update("""
            UPDATE chat_run_delivery
            SET state = #{finalState},
                destination_run_id = COALESCE(#{destinationRunId}, destination_run_id),
                destination_message_id = COALESCE(#{destinationMessageId}, destination_message_id),
                provider_event_id = COALESCE(#{providerEventId}, provider_event_id),
                error_code = #{errorCode},
                gc_after = #{gcAfter},
                gmt_modified = UTC_TIMESTAMP(6)
            WHERE delivery_id = #{deliveryId}
              AND claim_token = #{claimToken}
            """)
    int completeDelivery(
            @Param("deliveryId") String deliveryId,
            @Param("claimToken") String claimToken,
            @Param("finalState") String finalState,
            @Param("destinationRunId") String destinationRunId,
            @Param("destinationMessageId") Long destinationMessageId,
            @Param("providerEventId") String providerEventId,
            @Param("errorCode") String errorCode,
            @Param("gcAfter") LocalDateTime gcAfter);

    @Update("""
            UPDATE chat_run_delivery
            SET state = 'SUPERSEDED',
                gc_after = COALESCE(gc_after, UTC_TIMESTAMP(6) + INTERVAL 7 DAY),
                gmt_modified = UTC_TIMESTAMP(6)
            WHERE source_run_id = #{sourceRunId}
              AND target_version < #{newTargetVersion}
              AND state IN ('PENDING', 'CLAIMED')
            """)
    int supersedeDeliveriesForRun(
            @Param("sourceRunId") String sourceRunId, @Param("newTargetVersion") long newTargetVersion);

    @Select("""
            SELECT delivery_id FROM chat_run_delivery
            WHERE gc_after IS NOT NULL
              AND gc_after <= UTC_TIMESTAMP(6)
            ORDER BY gc_after, delivery_id
            LIMIT #{batchSize}
            """)
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    List<String> selectGcEligibleDeliveryIds(@Param("batchSize") int batchSize);
}
