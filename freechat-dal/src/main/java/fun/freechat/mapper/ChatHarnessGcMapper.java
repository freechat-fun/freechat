package fun.freechat.mapper;

import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * Index-backed batched garbage collection mapper for FreeChat Harness tables (§5 / §15 / §16 / X01).
 * Every lookup/delete query is bounded by {@code LIMIT} and backed by {@code idx_timestamp_run},
 * {@code idx_gc_delivery}, or {@code idx_gc_run} to avoid table locks and full-table scans.
 */
@Mapper
public interface ChatHarnessGcMapper {

    /**
     * Deletes a bounded batch of expired {@code chat_run_event} rows using {@code idx_timestamp_run (timestamp, run_id)}.
     */
    @Delete("""
            DELETE FROM chat_run_event
            WHERE timestamp <= #{cutoff}
            ORDER BY timestamp ASC, run_id ASC
            LIMIT #{batchSize}
            """)
    int deleteExpiredEventsBatch(@Param("cutoff") LocalDateTime cutoff, @Param("batchSize") int batchSize);

    /**
     * Selects a bounded batch of expired {@code chat_run_delivery} IDs using {@code idx_gc_delivery (gc_after, delivery_id)}.
     */
    @Select("""
            SELECT delivery_id
            FROM chat_run_delivery
            WHERE gc_after IS NOT NULL
              AND gc_after <= #{now}
            ORDER BY gc_after ASC, delivery_id ASC
            LIMIT #{batchSize}
            """)
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    List<String> selectExpiredDeliveryIds(@Param("now") LocalDateTime now, @Param("batchSize") int batchSize);

    @Delete("""
            <script>
            DELETE FROM chat_run_delivery
            WHERE delivery_id IN
            <foreach collection="ids" item="id" open="(" separator="," close=")">
                #{id}
            </foreach>
            </script>
            """)
    int deleteDeliveriesByIds(@Param("ids") List<String> ids);

    /**
     * Selects a bounded batch of expired terminal {@code chat_run} IDs using {@code idx_gc_run (gc_after, run_id)}.
     */
    @Select("""
            SELECT run_id
            FROM chat_run
            WHERE gc_after IS NOT NULL
              AND gc_after <= #{now}
            ORDER BY gc_after ASC, run_id ASC
            LIMIT #{batchSize}
            """)
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    List<String> selectExpiredRunIds(@Param("now") LocalDateTime now, @Param("batchSize") int batchSize);

    @Select("""
            <script>
            SELECT live_id
            FROM chat_live_session
            WHERE run_id IN
            <foreach collection="runIds" item="id" open="(" separator="," close=")">
                #{id}
            </foreach>
            </script>
            """)
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    List<String> selectLiveIdsByRunIds(@Param("runIds") List<String> runIds);

    @Delete("""
            <script>
            DELETE FROM chat_live_segment
            WHERE live_id IN
            <foreach collection="liveIds" item="id" open="(" separator="," close=")">
                #{id}
            </foreach>
            </script>
            """)
    int deleteLiveSegmentsByLiveIds(@Param("liveIds") List<String> liveIds);

    @Delete("""
            <script>
            DELETE FROM chat_live_session
            WHERE run_id IN
            <foreach collection="runIds" item="id" open="(" separator="," close=")">
                #{id}
            </foreach>
            </script>
            """)
    int deleteLiveSessionsByRunIds(@Param("runIds") List<String> runIds);

    @Delete("""
            <script>
            DELETE FROM chat_run_tool_call
            WHERE run_id IN
            <foreach collection="runIds" item="id" open="(" separator="," close=")">
                #{id}
            </foreach>
            </script>
            """)
    int deleteToolCallsByRunIds(@Param("runIds") List<String> runIds);

    @Delete("""
            <script>
            DELETE FROM chat_run_attempt
            WHERE run_id IN
            <foreach collection="runIds" item="id" open="(" separator="," close=")">
                #{id}
            </foreach>
            </script>
            """)
    int deleteAttemptsByRunIds(@Param("runIds") List<String> runIds);

    @Delete("""
            <script>
            DELETE FROM chat_run_event
            WHERE run_id IN
            <foreach collection="runIds" item="id" open="(" separator="," close=")">
                #{id}
            </foreach>
            </script>
            """)
    int deleteEventsByRunIds(@Param("runIds") List<String> runIds);

    @Delete("""
            <script>
            DELETE FROM chat_run
            WHERE run_id IN
            <foreach collection="runIds" item="id" open="(" separator="," close=")">
                #{id}
            </foreach>
              AND gc_after IS NOT NULL
              AND gc_after &lt;= #{now}
            </script>
            """)
    int deleteExpiredRunsByIds(@Param("runIds") List<String> runIds, @Param("now") LocalDateTime now);
}
