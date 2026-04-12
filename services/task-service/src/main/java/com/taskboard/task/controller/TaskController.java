package com.taskboard.task.controller;

import com.taskboard.shared.dto.ApiResponse;
import com.taskboard.task.dto.*;
import com.taskboard.task.security.SecurityUtils;
import com.taskboard.task.service.TaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;
    private final SecurityUtils securityUtils;

    @PostMapping
    public ResponseEntity<ApiResponse<TaskResponse>> createTask(@Valid @RequestBody CreateTaskRequest request) {
        Long userId = securityUtils.getCurrentUserId();
        TaskResponse response = taskService.createTask(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Task created successfully", response));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<TaskResponse>>> getTasksByBoard(@RequestParam Long boardId) {
        Long userId = securityUtils.getCurrentUserId();
        List<TaskResponse> response = taskService.getTasksByBoard(userId, boardId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/{taskId}")
    public ResponseEntity<ApiResponse<TaskResponse>> getTask(@PathVariable Long taskId) {
        Long userId = securityUtils.getCurrentUserId();
        TaskResponse response = taskService.getTaskById(userId, taskId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PutMapping("/{taskId}")
    public ResponseEntity<ApiResponse<TaskResponse>> updateTask(
            @PathVariable Long taskId,
            @Valid @RequestBody UpdateTaskRequest request
    ) {
        Long userId = securityUtils.getCurrentUserId();
        TaskResponse response = taskService.updateTask(userId, taskId, request);
        return ResponseEntity.ok(ApiResponse.success("Task updated successfully", response));
    }

    @PatchMapping("/{taskId}/status")
    public ResponseEntity<ApiResponse<TaskResponse>> updateTaskStatus(
            @PathVariable Long taskId,
            @Valid @RequestBody UpdateTaskStatusRequest request
    ) {
        Long userId = securityUtils.getCurrentUserId();
        TaskResponse response = taskService.updateTaskStatus(userId, taskId, request);
        return ResponseEntity.ok(ApiResponse.success("Task status updated successfully", response));
    }

    @PatchMapping("/assignments")
    public ResponseEntity<ApiResponse<List<TaskResponse>>> assignTasks(
            @Valid @RequestBody AssignTasksRequest request
    ) {
        Long userId = securityUtils.getCurrentUserId();
        List<TaskResponse> response = taskService.assignTasks(userId, request);
        return ResponseEntity.ok(ApiResponse.success("Tasks assigned successfully", response));
    }

    @DeleteMapping("/{taskId}")
    public ResponseEntity<ApiResponse<Void>> deleteTask(@PathVariable Long taskId) {
        Long userId = securityUtils.getCurrentUserId();
        taskService.deleteTask(userId, taskId);
        return ResponseEntity.ok(ApiResponse.success("Task deleted successfully", null));
    }

    @PostMapping("/{taskId}/comments")
    public ResponseEntity<ApiResponse<TaskCommentResponse>> addComment(
            @PathVariable Long taskId,
            @Valid @RequestBody AddCommentRequest request
    ) {
        Long userId = securityUtils.getCurrentUserId();
        TaskCommentResponse response = taskService.addComment(userId, taskId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Comment added successfully", response));
    }

    @GetMapping("/{taskId}/comments")
    public ResponseEntity<ApiResponse<List<TaskCommentResponse>>> getComments(@PathVariable Long taskId) {
        Long userId = securityUtils.getCurrentUserId();
        List<TaskCommentResponse> response = taskService.getComments(userId, taskId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
