package fun.freechat.api.v3;

import fun.freechat.api.dto.TaskCreateDTO;
import fun.freechat.api.dto.TaskDTO;
import fun.freechat.api.dto.TaskRetargetDTO;
import fun.freechat.api.dto.ToolApprovalDTO;
import fun.freechat.api.dto.ToolApprovalDecisionDTO;
import fun.freechat.api.util.AccountUtils;
import fun.freechat.model.ChatContext;
import fun.freechat.model.User;
import fun.freechat.service.character.CharacterService;
import fun.freechat.service.chat.ChatContextService;
import fun.freechat.service.chat.harness.ConversationCoordinator;
import fun.freechat.service.chat.harness.QuotaExhaustedException;
import fun.freechat.service.chat.harness.RunConflictException;
import fun.freechat.service.chat.harness.RunForbiddenException;
import fun.freechat.service.chat.harness.RunGoneException;
import fun.freechat.service.chat.harness.RunNotFoundException;
import fun.freechat.service.chat.harness.TaskCoordinator;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Clean v3 detached background task API (§9 / §12): create, retarget, and explicit tool approvals.
 */
@RestController("chatTaskApiV3")
@Tag(name = "Chat Tasks")
@RequestMapping("/api/v3/chat/tasks")
@Validated
@Slf4j
@SuppressWarnings("unused")
public class ChatTaskApi {

    @Autowired
    private TaskCoordinator coordinator;

    @Autowired
    private ChatContextService chatContextService;

    @Autowired
    private CharacterService characterService;

    @Operation(
            operationId = "createChatTask",
            summary = "Create detached background task",
            description = "Idempotently admits a detached TASK run and signals workers immediately via TaskWakeupBus.")
    @PostMapping("/{chatId}")
    @PreAuthorize("hasPermission(#p0, 'chatDefaultOp')")
    public ResponseEntity<TaskDTO> createTask(
            @Parameter(description = "Chat session identifier") @PathVariable("chatId") @NotBlank String chatId,
            @Valid @RequestBody TaskCreateDTO request) {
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
        var admitted = coordinator.createTask(
                scope,
                request.getClientRequestId().trim(),
                request.getGoal().trim(),
                StringUtils.trimToNull(request.getCausalRunId()));
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(TaskDTO.from(admitted.run(), admitted.created()));
    }

    @Operation(
            operationId = "retargetChatTask",
            summary = "Retarget an active background task",
            description =
                    "Atomically increments targetVersion, supersedes older deliveries/pending calls, and wakes workers.")
    @PutMapping("/{chatId}/{runId}")
    @PreAuthorize("hasPermission(#p0, 'chatDefaultOp')")
    public ResponseEntity<TaskDTO> retargetTask(
            @Parameter(description = "Chat session identifier") @PathVariable("chatId") @NotBlank String chatId,
            @Parameter(description = "Task run identifier") @PathVariable("runId") @NotBlank String runId,
            @Valid @RequestBody TaskRetargetDTO request) {
        User currentUser = AccountUtils.currentUser();
        var updated = coordinator.retargetTask(
                chatId,
                currentUser.getUserId(),
                runId,
                request.getExpectedTargetVersion(),
                request.getGoal().trim());
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(TaskDTO.from(updated, false));
    }

    @Operation(
            operationId = "decideChatTaskToolApproval",
            summary = "Approve or reject a paused task tool call",
            description =
                    "Verifies owner, scope generation, targetVersion, approvalHash, and expiry; resumes task when cleared.")
    @PostMapping("/{chatId}/{runId}/approvals/{toolCallId}")
    @PreAuthorize("hasPermission(#p0, 'chatDefaultOp')")
    public ToolApprovalDTO decideApproval(
            @Parameter(description = "Chat session identifier") @PathVariable("chatId") @NotBlank String chatId,
            @Parameter(description = "Task run identifier") @PathVariable("runId") @NotBlank String runId,
            @Parameter(description = "Tool call identifier") @PathVariable("toolCallId") @NotBlank String toolCallId,
            @Valid @RequestBody ToolApprovalDecisionDTO request) {
        User currentUser = AccountUtils.currentUser();
        var outcome = coordinator.decideApproval(
                chatId,
                currentUser.getUserId(),
                runId,
                toolCallId,
                request.getApprovalHash().trim(),
                Boolean.TRUE.equals(request.getApproved()));
        return ToolApprovalDTO.from(outcome);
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
