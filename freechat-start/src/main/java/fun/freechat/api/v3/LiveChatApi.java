package fun.freechat.api.v3;

import fun.freechat.api.dto.LiveAdmissionDTO;
import fun.freechat.api.dto.LiveAdmissionRequestDTO;
import fun.freechat.api.dto.LiveControlAckDTO;
import fun.freechat.api.dto.LiveControlRequestDTO;
import fun.freechat.api.util.AccountUtils;
import fun.freechat.model.ChatLiveSession;
import fun.freechat.model.User;
import fun.freechat.service.chat.harness.ConversationCoordinator;
import fun.freechat.service.chat.harness.RunConflictException;
import fun.freechat.service.chat.live.LiveCoordinator;
import fun.freechat.service.chat.live.LiveException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.io.IOException;
import java.util.Locale;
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
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Clean v3 realtime Live session API (§12 / §13 / §14):
 * admission with 4-tier credential & quota resolution, independent control commands, and metadata SSE stream.
 */
@RestController("liveChatApiV3")
@Tag(name = "Live Chat")
@RequestMapping("/api/v3/chat/live")
@Validated
@Slf4j
@SuppressWarnings("unused")
public class LiveChatApi {
    private static final long SSE_TIMEOUT = 600 * 1000L;

    @Autowired
    private LiveCoordinator liveCoordinator;

    @Autowired
    private ConversationCoordinator conversationCoordinator;

    @Operation(
            operationId = "admitLiveSession",
            summary = "Admit realtime Live voice/video session",
            description =
                    "Resolves 4-tier same-provider credentials and creator trial quota, reserves bounded duration slice, "
                            + "and returns short-lived connection material (never long-lived API keys).")
    @PostMapping("/{chatId}")
    @PreAuthorize("hasPermission(#p0, 'chatDefaultOp')")
    public ResponseEntity<LiveAdmissionDTO> admit(
            @Parameter(description = "Chat session identifier") @PathVariable("chatId") @NotBlank String chatId,
            @Valid @RequestBody LiveAdmissionRequestDTO request) {
        User currentUser = AccountUtils.currentUser();
        boolean audioInput = request.getAudioInput() == null || Boolean.TRUE.equals(request.getAudioInput());
        boolean videoInput =
                Boolean.TRUE.equals(request.getVideoInput()) || "video".equalsIgnoreCase(request.getMode());
        boolean screenInput =
                Boolean.TRUE.equals(request.getScreenInput()) || "screen".equalsIgnoreCase(request.getMode());

        LiveCoordinator.LiveAdmissionResult result = liveCoordinator.admit(new LiveCoordinator.AdmitLiveRequest(
                chatId,
                currentUser.getUserId(),
                request.getClientRequestId(),
                request.getConsentVersion(),
                request.getOfferSdp(),
                audioInput,
                videoInput,
                screenInput));
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(LiveAdmissionDTO.from(result));
    }

    @Operation(
            operationId = "controlLiveSession",
            summary = "Control realtime Live session",
            description =
                    "Executes an independent control command: stopPlayback, cancelTask, modifyTask, mute, video, screen, or close.")
    @PostMapping("/{chatId}/{liveId}/control")
    @PreAuthorize("hasPermission(#p0, 'chatDefaultOp')")
    public LiveControlAckDTO control(
            @Parameter(description = "Chat session identifier") @PathVariable("chatId") @NotBlank String chatId,
            @Parameter(description = "Live session identifier") @PathVariable("liveId") @NotBlank String liveId,
            @Valid @RequestBody LiveControlRequestDTO request) {
        User currentUser = AccountUtils.currentUser();
        LiveCoordinator.ControlAction action = parseControlAction(request.getAction());
        LiveCoordinator.BackgroundPolicy backgroundPolicy = StringUtils.isBlank(request.getBackgroundPolicy())
                ? LiveCoordinator.BackgroundPolicy.CONTINUE
                : LiveCoordinator.BackgroundPolicy.valueOf(
                        request.getBackgroundPolicy().trim().toUpperCase(Locale.ROOT));

        LiveCoordinator.ControlResult result = liveCoordinator.control(
                chatId,
                currentUser.getUserId(),
                liveId,
                new LiveCoordinator.ControlCommand(
                        request.getCommandId(),
                        request.getConnectionGeneration(),
                        action,
                        request.getEnabled(),
                        request.getTargetTaskRunId(),
                        request.getExpectedTargetVersion(),
                        request.getNewGoal(),
                        backgroundPolicy));
        return LiveControlAckDTO.from(result);
    }

    @Operation(
            operationId = "streamLiveEvents",
            summary = "Subscribe to Live metadata events",
            description =
                    "Streams Live application metadata events (including live.quota_warning and live.quota_exhausted). "
                            + "Never forwards credentials or raw media.")
    @GetMapping(value = "/{chatId}/{liveId}/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @PreAuthorize("hasPermission(#p0, 'chatDefaultOp')")
    public SseEmitter streamEvents(
            @Parameter(description = "Chat session identifier") @PathVariable("chatId") @NotBlank String chatId,
            @Parameter(description = "Live session identifier") @PathVariable("liveId") @NotBlank String liveId,
            @RequestParam(value = "afterSeq", required = false) String afterSeq,
            @RequestHeader(value = "Last-Event-ID", required = false) String lastEventId,
            HttpServletResponse response) {
        User currentUser = AccountUtils.currentUser();
        ChatLiveSession session = liveCoordinator
                .findSession(liveId)
                .orElseThrow(() -> LiveException.badRequest("LIVE_SESSION_NOT_FOUND", "Live session not found"));
        if (!chatId.equals(session.getChatId())) {
            throw new LiveException(403, "LIVE_FORBIDDEN", "Live session does not belong to chat");
        }
        response.setHeader("X-Accel-Buffering", "no");
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");

        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT);
        AtomicBoolean completed = new AtomicBoolean(false);
        AtomicReference<AutoCloseable> subRef = new AtomicReference<>();

        Runnable cleanup = () -> {
            AutoCloseable sub = subRef.getAndSet(null);
            if (sub != null) {
                try {
                    sub.close();
                } catch (Exception ignored) {
                    // Best-effort unsubscribe
                }
            }
        };
        Runnable finishEmitter = () -> {
            cleanup.run();
            if (completed.compareAndSet(false, true)) {
                try {
                    emitter.complete();
                } catch (RuntimeException ignored) {
                    // Already closed
                }
            }
        };
        emitter.onCompletion(cleanup);
        emitter.onTimeout(finishEmitter);
        emitter.onError(ignored -> cleanup.run());

        long afterSeqLong = parseAfterSeq(afterSeq, lastEventId);
        AutoCloseable sub = conversationCoordinator.replayAndTail(
                chatId,
                currentUser.getUserId(),
                session.getRunId(),
                afterSeqLong,
                envelope -> {
                    if (completed.get()) {
                        return;
                    }
                    try {
                        emitter.send(SseEmitter.event()
                                .id(envelope.sseId())
                                .name(envelope.event())
                                .data(envelope));
                    } catch (IOException | IllegalStateException ex) {
                        finishEmitter.run();
                    }
                },
                finishEmitter);
        subRef.set(sub);
        if (completed.get()) {
            cleanup.run();
        }
        return emitter;
    }

    @ExceptionHandler(LiveException.class)
    public ResponseEntity<Map<String, Object>> handleLiveException(LiveException ex) {
        return ResponseEntity.status(ex.httpStatus())
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "code", ex.httpStatus(),
                        "errorCode", ex.errorCode(),
                        "message", StringUtils.defaultString(ex.getMessage())));
    }

    @ExceptionHandler(RunConflictException.class)
    public ResponseEntity<Map<String, Object>> handleConflict(RunConflictException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "code", 409,
                        "errorCode", ex.errorCode(),
                        "message", StringUtils.defaultString(ex.getMessage())));
    }

    private static LiveCoordinator.ControlAction parseControlAction(String raw) {
        if (StringUtils.isBlank(raw)) {
            throw LiveException.badRequest("LIVE_ACTION_INVALID", "Control action is required");
        }
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "stopplayback", "stop_playback" -> LiveCoordinator.ControlAction.STOP_PLAYBACK;
            case "canceltask", "cancel_task" -> LiveCoordinator.ControlAction.CANCEL_TASK;
            case "modifytask", "modify_task" -> LiveCoordinator.ControlAction.MODIFY_TASK;
            case "mute" -> LiveCoordinator.ControlAction.MUTE;
            case "video" -> LiveCoordinator.ControlAction.VIDEO;
            case "screen" -> LiveCoordinator.ControlAction.SCREEN;
            case "close" -> LiveCoordinator.ControlAction.CLOSE;
            default -> throw LiveException.badRequest("LIVE_ACTION_INVALID", "Unknown control action: " + raw);
        };
    }

    private static long parseAfterSeq(String afterSeq, String lastEventId) {
        String raw = StringUtils.isNotBlank(afterSeq) ? afterSeq.trim() : StringUtils.trimToNull(lastEventId);
        if (raw == null) {
            return 0L;
        }
        int colon = raw.lastIndexOf(':');
        if (colon >= 0) {
            raw = raw.substring(colon + 1);
        }
        if (raw.startsWith("d:")) {
            return 0L;
        }
        try {
            return Math.max(0L, Long.parseLong(raw));
        } catch (NumberFormatException ignored) {
            return 0L;
        }
    }
}
