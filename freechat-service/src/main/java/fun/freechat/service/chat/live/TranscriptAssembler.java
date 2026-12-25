package fun.freechat.service.chat.live;

import fun.freechat.mapper.ChatLiveCoordinationMapper;
import fun.freechat.model.ChatLiveSegment;
import fun.freechat.service.chat.harness.RunArtifactStore;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * In-memory transcript draft assembler with batched persistence to {@code chat_live_segment} (§13 / L03 / L09).
 *
 * <p>NEVER writes MySQL on individual 100–300ms transcript deltas. Buffers deltas in memory per
 * {@code (liveId, direction)}, preserves {@code [startMs, endMs)} intervals and {@code eventId} transport
 * deduplication without inventing turn-end boundaries, and batch-UPSERTs ONLY on the 5 defined boundaries:
 * <ol>
 *   <li>Segment seal (silence gap or speaker switch)</li>
 *   <li>Explicit user confirmation or transcript correction</li>
 *   <li>{@code session.delegation.created}</li>
 *   <li>Periodic checkpoint ({@code >= transcriptFlushInterval} with dirty drafts)</li>
 *   <li>Session close / disconnect</li>
 * </ol>
 */
@Service
public class TranscriptAssembler {
    public static final long DEFAULT_SEAL_GAP_MS = 1_500L;
    private static final int MAX_INLINE_TEXT_CHARS = 180;
    private static final int MAX_SEEN_EVENTS_PER_SESSION = 4096;

    public enum FlushReason {
        SEGMENT_SEAL,
        CONFIRMATION_OR_CORRECTION,
        DELEGATION,
        PERIODIC_CHECKPOINT,
        SESSION_CLOSE
    }

    public record SegmentView(
            String liveId,
            long segmentSeq,
            String direction,
            long startMs,
            long endMs,
            String text,
            String segmentState,
            String confirmationKind,
            long transcriptRevision,
            Long confirmedMessageId,
            String playbackState) {}

    private static final class MutableSegment {
        final long segmentSeq;
        final String direction;
        long startMs;
        long endMs;
        final StringBuilder text = new StringBuilder();
        String segmentState = "DRAFT";
        String confirmationKind;
        long transcriptRevision = 1L;
        Long confirmedMessageId;
        String playbackState = "unknown";
        String playbackEvidence;
        boolean dirty = true;

        MutableSegment(long segmentSeq, String direction, long startMs, long endMs) {
            this.segmentSeq = segmentSeq;
            this.direction = direction;
            this.startMs = startMs;
            this.endMs = endMs;
        }

        SegmentView toView(String liveId) {
            return new SegmentView(
                    liveId,
                    segmentSeq,
                    direction,
                    startMs,
                    endMs,
                    text.toString(),
                    segmentState,
                    confirmationKind,
                    transcriptRevision,
                    confirmedMessageId,
                    playbackState);
        }
    }

    private static final class SessionBuffer {
        final String chatId;
        final String runId;
        final AtomicLong seqGen = new AtomicLong(0);
        final Map<Long, MutableSegment> segments = new LinkedHashMap<>();
        final Map<String, MutableSegment> openByDirection = new LinkedHashMap<>();
        final Set<String> seenEventIds = new LinkedHashSet<>();
        Instant lastFlushAt;

        SessionBuffer(String chatId, String runId, Instant createdAt) {
            this.chatId = chatId;
            this.runId = runId;
            this.lastFlushAt = createdAt;
        }
    }

    private final ChatLiveCoordinationMapper mapper;
    private final RunArtifactStore artifactStore;
    private final LiveProperties properties;
    private final Clock clock;
    private final ConcurrentHashMap<String, SessionBuffer> buffers = new ConcurrentHashMap<>();

    @Autowired
    public TranscriptAssembler(
            ChatLiveCoordinationMapper mapper, RunArtifactStore artifactStore, LiveProperties properties) {
        this(mapper, artifactStore, properties, Clock.systemUTC());
    }

    public TranscriptAssembler(
            ChatLiveCoordinationMapper mapper, RunArtifactStore artifactStore, LiveProperties properties, Clock clock) {
        this.mapper = Objects.requireNonNull(mapper, "mapper is required");
        this.artifactStore = artifactStore;
        this.properties = Objects.requireNonNull(properties, "properties is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    public void registerSession(String liveId, String chatId, String runId) {
        buffers.computeIfAbsent(liveId, id -> new SessionBuffer(chatId, runId, clock.instant()));
    }

    /**
     * Appends a transcript delta to the in-memory session buffer. Never writes SQL unless a silence gap seals
     * the previous segment or the periodic checkpoint interval has elapsed.
     */
    public SegmentView appendDelta(
            String liveId, String eventId, String direction, long startMs, long endMs, String deltaText) {
        Objects.requireNonNull(liveId, "liveId is required");
        String normDir = normalizeDirection(direction);
        String chunk = deltaText == null ? "" : deltaText;
        SessionBuffer buffer = buffers.computeIfAbsent(liveId, id -> new SessionBuffer(id, id, clock.instant()));

        List<ChatLiveSegment> toFlush = null;
        SegmentView result;
        synchronized (buffer) {
            if (StringUtils.isNotBlank(eventId)) {
                if (buffer.seenEventIds.contains(eventId)) {
                    MutableSegment existing = buffer.openByDirection.get(normDir);
                    return existing == null ? null : existing.toView(liveId);
                }
                if (buffer.seenEventIds.size() >= MAX_SEEN_EVENTS_PER_SESSION) {
                    var it = buffer.seenEventIds.iterator();
                    if (it.hasNext()) {
                        it.next();
                        it.remove();
                    }
                }
                buffer.seenEventIds.add(eventId);
            }

            boolean sealedPrevious = false;
            MutableSegment current = buffer.openByDirection.get(normDir);
            if (current != null && startMs >= current.endMs + DEFAULT_SEAL_GAP_MS) {
                current.segmentState = "SEALED";
                current.dirty = true;
                buffer.openByDirection.remove(normDir);
                current = null;
                sealedPrevious = true;
            }

            if (current == null) {
                long seq = buffer.seqGen.incrementAndGet();
                current = new MutableSegment(seq, normDir, Math.max(0L, startMs), Math.max(startMs, endMs));
                buffer.segments.put(seq, current);
                buffer.openByDirection.put(normDir, current);
            } else {
                // Preserve full interval [min(startMs), max(endMs)) even with overlapping/out-of-order fragments (L03)
                current.startMs = Math.min(current.startMs, Math.max(0L, startMs));
                current.endMs = Math.max(current.endMs, Math.max(startMs, endMs));
            }
            current.text.append(chunk);
            current.dirty = true;
            result = current.toView(liveId);

            Instant now = clock.instant();
            Duration flushInterval = properties.getTranscriptFlushInterval() == null
                    ? Duration.ofSeconds(5)
                    : properties.getTranscriptFlushInterval();
            if (sealedPrevious
                    || !Duration.between(buffer.lastFlushAt, now)
                            .minus(flushInterval)
                            .isNegative()) {
                toFlush = collectDirtyLocked(liveId, buffer);
                buffer.lastFlushAt = now;
            }
        }

        persistBatch(toFlush);
        return result;
    }

    /** Seals open draft segments for a direction (or all directions if {@code direction == null}) and flushes. */
    public int sealAndFlush(String liveId, String direction, FlushReason reason) {
        SessionBuffer buffer = buffers.get(liveId);
        if (buffer == null) {
            return 0;
        }
        List<ChatLiveSegment> toFlush;
        synchronized (buffer) {
            if (direction == null) {
                for (MutableSegment open : buffer.openByDirection.values()) {
                    if ("DRAFT".equals(open.segmentState)) {
                        open.segmentState = "SEALED";
                        open.dirty = true;
                    }
                }
                buffer.openByDirection.clear();
            } else {
                String normDir = normalizeDirection(direction);
                MutableSegment open = buffer.openByDirection.remove(normDir);
                if (open != null && "DRAFT".equals(open.segmentState)) {
                    open.segmentState = "SEALED";
                    open.dirty = true;
                }
            }
            toFlush = collectDirtyLocked(liveId, buffer);
            buffer.lastFlushAt = clock.instant();
        }
        return persistBatch(toFlush);
    }

    /**
     * Explicitly confirms or corrects a segment, incrementing {@code transcript_revision} and flushing immediately
     * (L03). Unconfirmed drafts are NEVER promoted automatically by VAD.
     */
    public SegmentView confirmOrCorrect(
            String liveId,
            long segmentSeq,
            String correctedTextOrNull,
            String confirmationKind,
            Long confirmedMessageId) {
        SessionBuffer buffer = buffers.get(liveId);
        if (buffer == null) {
            return null;
        }
        List<ChatLiveSegment> toFlush;
        SegmentView view;
        synchronized (buffer) {
            MutableSegment seg = buffer.segments.get(segmentSeq);
            if (seg == null) {
                return null;
            }
            if (correctedTextOrNull != null) {
                seg.text.setLength(0);
                seg.text.append(correctedTextOrNull);
                seg.segmentState = "CORRECTED";
                seg.transcriptRevision++;
            } else {
                seg.segmentState = "CONFIRMED";
                seg.transcriptRevision++;
            }
            seg.confirmationKind = StringUtils.defaultIfBlank(confirmationKind, "EXPLICIT");
            if (confirmedMessageId != null) {
                seg.confirmedMessageId = confirmedMessageId;
            }
            seg.dirty = true;
            buffer.openByDirection.values().removeIf(open -> open.segmentSeq == segmentSeq);
            view = seg.toView(liveId);
            toFlush = collectDirtyLocked(liveId, buffer);
            buffer.lastFlushAt = clock.instant();
        }
        persistBatch(toFlush);
        return view;
    }

    public void updatePlaybackState(String liveId, long segmentSeq, String playbackState, String evidenceJson) {
        SessionBuffer buffer = buffers.get(liveId);
        if (buffer == null) {
            return;
        }
        synchronized (buffer) {
            MutableSegment seg = buffer.segments.get(segmentSeq);
            if (seg != null) {
                seg.playbackState = StringUtils.defaultIfBlank(playbackState, "unknown");
                seg.playbackEvidence = evidenceJson;
                seg.dirty = true;
            }
        }
    }

    /** Flushes all dirty segments at a delegation boundary and returns nearby timeline context. */
    public List<SegmentView> flushForDelegation(String liveId, Long aroundStartMs, Long aroundEndMs) {
        SessionBuffer buffer = buffers.get(liveId);
        if (buffer == null) {
            return List.of();
        }
        List<ChatLiveSegment> toFlush;
        List<SegmentView> timeline = new ArrayList<>();
        synchronized (buffer) {
            toFlush = collectDirtyLocked(liveId, buffer);
            buffer.lastFlushAt = clock.instant();
            for (MutableSegment seg : buffer.segments.values()) {
                if (aroundStartMs == null
                        || aroundEndMs == null
                        || (seg.endMs >= Math.max(0L, aroundStartMs - 15_000L)
                                && seg.startMs <= aroundEndMs + 15_000L)) {
                    timeline.add(seg.toView(liveId));
                }
            }
        }
        persistBatch(toFlush);
        return timeline;
    }

    /** Returns only explicitly confirmed/corrected segments suitable as reconnect seed (L08). */
    public List<SegmentView> confirmedSegments(String liveId) {
        SessionBuffer buffer = buffers.get(liveId);
        if (buffer == null) {
            return List.of();
        }
        synchronized (buffer) {
            List<SegmentView> out = new ArrayList<>();
            for (MutableSegment seg : buffer.segments.values()) {
                if ("CONFIRMED".equals(seg.segmentState) || "CORRECTED".equals(seg.segmentState)) {
                    out.add(seg.toView(liveId));
                }
            }
            return out;
        }
    }

    public List<SegmentView> allSegments(String liveId) {
        SessionBuffer buffer = buffers.get(liveId);
        if (buffer == null) {
            return List.of();
        }
        synchronized (buffer) {
            return buffer.segments.values().stream().map(s -> s.toView(liveId)).toList();
        }
    }

    /** Final flush and buffer eviction on session close. */
    public int closeAndFlush(String liveId) {
        SessionBuffer buffer = buffers.remove(liveId);
        if (buffer == null) {
            return 0;
        }
        List<ChatLiveSegment> toFlush;
        synchronized (buffer) {
            for (MutableSegment open : buffer.openByDirection.values()) {
                if ("DRAFT".equals(open.segmentState)) {
                    open.segmentState = "SEALED";
                    open.dirty = true;
                }
            }
            buffer.openByDirection.clear();
            toFlush = collectDirtyLocked(liveId, buffer);
        }
        return persistBatch(toFlush);
    }

    private List<ChatLiveSegment> collectDirtyLocked(String liveId, SessionBuffer buffer) {
        List<ChatLiveSegment> rows = new ArrayList<>();
        for (MutableSegment seg : buffer.segments.values()) {
            if (!seg.dirty) {
                continue;
            }
            String body = seg.text.toString();
            String textHash = sha256Hex(body);
            String textRef = storeTextRef(buffer.chatId, buffer.runId, body);
            rows.add(new ChatLiveSegment()
                    .withLiveId(liveId)
                    .withSegmentSeq(seg.segmentSeq)
                    .withDirection(seg.direction)
                    .withStartMs(seg.startMs)
                    .withEndMs(seg.endMs)
                    .withTextRef(textRef)
                    .withTextHash(textHash)
                    .withSegmentState(seg.segmentState)
                    .withConfirmationKind(seg.confirmationKind)
                    .withTranscriptRevision(seg.transcriptRevision)
                    .withConfirmedMessageId(seg.confirmedMessageId)
                    .withPlaybackState(seg.playbackState)
                    .withPlaybackEvidence(seg.playbackEvidence));
            seg.dirty = false;
        }
        return rows;
    }

    private int persistBatch(List<ChatLiveSegment> rows) {
        if (rows == null || rows.isEmpty()) {
            return 0;
        }
        mapper.batchUpsertSegments(rows);
        return rows.size();
    }

    private String storeTextRef(String chatId, String runId, String body) {
        if (body.length() <= MAX_INLINE_TEXT_CHARS) {
            return body;
        }
        if (artifactStore != null) {
            try {
                return artifactStore.writeUtf8(chatId, runId, body);
            } catch (RuntimeException ignored) {
                // Fall back to bounded inline truncation if FileStore is unavailable in unit tests.
            }
        }
        return body.substring(0, MAX_INLINE_TEXT_CHARS);
    }

    private static String normalizeDirection(String direction) {
        if ("out".equalsIgnoreCase(direction)
                || "output".equalsIgnoreCase(direction)
                || "assistant".equalsIgnoreCase(direction)
                || "model".equalsIgnoreCase(direction)) {
            return "out";
        }
        return "in";
    }

    private static String sha256Hex(String value) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
