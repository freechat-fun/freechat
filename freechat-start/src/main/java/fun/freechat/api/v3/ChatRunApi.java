package fun.freechat.api.v3;

import fun.freechat.api.dto.RunAdmissionDTO;
import fun.freechat.api.dto.RunCancelDTO;
import fun.freechat.api.dto.RunCreateDTO;
import fun.freechat.api.dto.RunSnapshotDTO;
import fun.freechat.api.util.AccountUtils;
import fun.freechat.model.ChatContext;
import fun.freechat.model.User;
import fun.freechat.service.character.CharacterService;
import fun.freechat.service.chat.ChatContextService;
import fun.freechat.service.chat.harness.ConversationCoordinator;
import fun.freechat.service.chat.harness.QuotaExhaustedException;
import fun.freechat.service.chat.harness.RunConflictException;
import fun.freechat.service.chat.harness.RunEventEnvelope;
import fun.freechat.service.chat.harness.RunForbiddenException;
import fun.freechat.service.chat.harness.RunGoneException;
import fun.freechat.service.chat.harness.RunNotFoundException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Clean v3 durable chat run API (§12): admission, snapshot, zero-DB-polling cross-node SSE replay/tail,
 * and cooperative cancellation. No v1/v2 compatibility baggage.
 */
@RestController("chatRunApiV3")
@Tag(name = "Chat Runs")
@RequestMapping("/api/v3/chat/runs")
@Validated
@Slf4j
@SuppressWarnings("unused")
public class ChatRunApi {
    private static final long SSE_TIMEOUT = 600 * 1000L;

    @Autowired
    private ConversationCoordinator coordinator;

    @Autowired
    private ChatContextService chatContextService;

    @Autowired
    private CharacterService characterService;

    @Operation(
            operationId = "admitChatRun",
            summary = "Admit durable foreground chat run",
            description =
                    "Idempotently creates or returns a foreground chat run scoped by (chatId, generation, clientRequestId).")
    @PostMapping("/{chatId}")
    @PreAuthorize("hasPermission(#p0, 'chatDefaultOp')")
    public ResponseEntity<RunAdmissionDTO> admitRun(
            @Parameter(description = "Chat session identifier") @PathVariable("chatId") @NotBlank String chatId,
            @Valid @RequestBody RunCreateDTO request) {
        User currentUser = AccountUtils.currentUser();
        ChatContext context = chatContextService.get(chatId);
        if (context == null || !currentUser.getUserId().equals(context.getUserId())) {
            throw new RunForbiddenException("RUN_ACCESS_DENIED", "Chat session access denied");
        }
        String backendId = context.getBackendId();
        String characterUid =
                StringUtils.isBlank(backendId) ? null : characterService.getBackendCharacterUid(backendId);
        if (StringUtils.isBlank(backendId) || StringUtils.isBlank(characterUid)) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Chat backend unavailable");
        }

        var scope =
                new ConversationCoordinator.TrustedChatScope(chatId, currentUser.getUserId(), characterUid, backendId);
        var admitted = coordinator.admitForeground(
                scope,
                request.getClientRequestId().trim(),
                request.getMessage().toChatMessage(),
                request.getMessage().getContext());
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(RunAdmissionDTO.from(admitted.run(), admitted.created()));
    }

    @Operation(
            operationId = "getChatRunSnapshot",
            summary = "Get durable chat run snapshot",
            description = "Returns the current durable state, sequence cursor, and result pointer of a chat run.")
    @GetMapping("/{chatId}/{runId}")
    @PreAuthorize("hasPermission(#p0, 'chatDefaultOp')")
    public RunSnapshotDTO getSnapshot(
            @Parameter(description = "Chat session identifier") @PathVariable("chatId") @NotBlank String chatId,
            @Parameter(description = "Run identifier") @PathVariable("runId") @NotBlank String runId) {
        User currentUser = AccountUtils.currentUser();
        return RunSnapshotDTO.from(coordinator.getSnapshot(chatId, currentUser.getUserId(), runId));
    }

    @Operation(
            operationId = "streamChatRunEvents",
            summary = "Subscribe to durable chat run v2 SSE stream",
            description =
                    "Replays durable checkpoints after afterSeq/Last-Event-ID and tails live deltas via Redis with zero MySQL polling.")
    @GetMapping(value = "/{chatId}/{runId}/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @PreAuthorize("hasPermission(#p0, 'chatDefaultOp')")
    public SseEmitter streamEvents(
            @Parameter(description = "Chat session identifier") @PathVariable("chatId") @NotBlank String chatId,
            @Parameter(description = "Run identifier") @PathVariable("runId") @NotBlank String runId,
            @RequestParam(value = "afterSeq", required = false) String afterSeqParam,
            @RequestHeader(value = "Last-Event-ID", required = false) String lastEventId,
            HttpServletResponse response) {
        User currentUser = AccountUtils.currentUser();
        long afterSeq = parseAfterSeq(afterSeqParam, lastEventId, runId);

        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-cache");
        response.setHeader("X-Accel-Buffering", "no");

        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT);
        AtomicBoolean completed = new AtomicBoolean(false);
        AtomicReference<AutoCloseable> subscriptionRef = new AtomicReference<>();

        Runnable cleanup = () -> {
            AutoCloseable sub = subscriptionRef.getAndSet(null);
            if (sub != null) {
                try {
                    sub.close();
                } catch (Exception ignored) {
                    // Best-effort unsubscribe.
                }
            }
        };

        Runnable finishEmitter = () -> {
            cleanup.run();
            if (completed.compareAndSet(false, true)) {
                try {
                    emitter.complete();
                } catch (RuntimeException ignored) {
                    // Already completed.
                }
            }
        };

        // Disconnecting SSE closes ONLY this subscription and NEVER cancels the run (E03).
        emitter.onCompletion(cleanup);
        emitter.onTimeout(finishEmitter);
        emitter.onError(ex -> cleanup.run());

        AutoCloseable sub = coordinator.replayAndTail(
                chatId,
                currentUser.getUserId(),
                runId,
                afterSeq,
                envelope -> sendEnvelope(emitter, envelope, finishEmitter),
                finishEmitter);
        subscriptionRef.set(sub);
        if (completed.get()) {
            cleanup.run();
        }
        return emitter;
    }

    @Operation(
            operationId = "cancelChatRun",
            summary = "Cooperatively cancel a durable chat run",
            description = "Requests idempotent cancellation fenced by expectedTargetVersion.")
    @PostMapping("/{chatId}/{runId}/cancel")
    @PreAuthorize("hasPermission(#p0, 'chatDefaultOp')")
    public ResponseEntity<RunSnapshotDTO> cancelRun(
            @Parameter(description = "Chat session identifier") @PathVariable("chatId") @NotBlank String chatId,
            @Parameter(description = "Run identifier") @PathVariable("runId") @NotBlank String runId,
            @Valid @RequestBody(required = false) RunCancelDTO request) {
        User currentUser = AccountUtils.currentUser();
        long expectedTargetVersion = (request == null || request.getExpectedTargetVersion() == null)
                ? 1L
                : request.getExpectedTargetVersion();
        var snapshot = coordinator.cancelRun(chatId, currentUser.getUserId(), runId, expectedTargetVersion);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(RunSnapshotDTO.from(snapshot));
    }

    private void sendEnvelope(SseEmitter emitter, RunEventEnvelope envelope, Runnable onFailure) {
        try {
            emitter.send(SseEmitter.event()
                    .id(envelope.sseId())
                    .name(envelope.event())
                    .data(envelope.toJson(), MediaType.APPLICATION_JSON));
        } catch (IOException | IllegalStateException ex) {
            onFailure.run();
            throw new IllegalStateException("SSE subscriber disconnected", ex);
        }
    }

    static long parseAfterSeq(String afterSeqParam, String lastEventId, String runId) {
        String raw = StringUtils.isNotBlank(afterSeqParam) ? afterSeqParam.trim() : null;
        if (raw == null && StringUtils.isNotBlank(lastEventId)) {
            String trimmed = lastEventId.trim();
            String prefix = runId + ":";
            if (trimmed.startsWith(prefix)) {
                String suffix = trimmed.substring(prefix.length());
                // Ephemeral delta IDs ("d:<n>") do not advance durable sequence cursor.
                if (!suffix.startsWith("d:")) {
                    raw = suffix;
                }
            } else if (!trimmed.startsWith("d:")) {
                raw = trimmed;
            }
        }
        if (raw == null || raw.isBlank()) {
            return 0L;
        }
        try {
            long parsed = Long.parseLong(raw);
            if (parsed < 0L) {
                throw new IllegalArgumentException("afterSeq must be non-negative");
            }
            return parsed;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid afterSeq cursor");
        }
    }

    @ExceptionHandler(RunConflictException.class)
    public ResponseEntity<Map<String, String>> handleConflict(RunConflictException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("code", ex.errorCode(), "message", ex.getMessage()));
    }

    @ExceptionHandler(QuotaExhaustedException.class)
    public ResponseEntity<Map<String, String>> handleQuota(QuotaExhaustedException ex) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .body(Map.of("code", ex.errorCode(), "message", ex.getMessage()));
    }

    @ExceptionHandler(RunForbiddenException.class)
    public ResponseEntity<Map<String, String>> handleForbidden(RunForbiddenException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("code", ex.errorCode(), "message", ex.getMessage()));
    }

    @ExceptionHandler(RunNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleNotFound(RunNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("code", ex.errorCode(), "message", ex.getMessage()));
    }

    @ExceptionHandler(RunGoneException.class)
    public ResponseEntity<Map<String, String>> handleGone(RunGoneException ex) {
        return ResponseEntity.status(HttpStatus.GONE).body(Map.of("code", ex.errorCode(), "message", ex.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleBadRequest(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("code", "INVALID_REQUEST", "message", ex.getMessage()));
    }
}
