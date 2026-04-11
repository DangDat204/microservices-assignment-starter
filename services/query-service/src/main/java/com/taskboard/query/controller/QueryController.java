package com.taskboard.query.controller;

import com.taskboard.query.entity.TaskView;
import com.taskboard.query.security.SecurityUtils;
import com.taskboard.query.service.TaskQueryService;
import com.taskboard.shared.dto.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/query/tasks")
@RequiredArgsConstructor
public class QueryController {

    private final TaskQueryService taskQueryService;
    private final SecurityUtils securityUtils;

    @GetMapping
    public ResponseEntity<ApiResponse<List<TaskView>>> searchTasks(
            @RequestParam(required = false) Long boardId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) Long assigneeId,
            @RequestParam(required = false) String keyword
    ) {
        securityUtils.getCurrentUserId();
        List<TaskView> result = taskQueryService.searchTasks(boardId, status, priority, assigneeId, keyword);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/{taskId}")
    public ResponseEntity<ApiResponse<TaskView>> getTaskById(@PathVariable Long taskId) {
        securityUtils.getCurrentUserId();
        TaskView result = taskQueryService.getTaskById(taskId);
        return ResponseEntity.ok(ApiResponse.success(result));
    }
}
