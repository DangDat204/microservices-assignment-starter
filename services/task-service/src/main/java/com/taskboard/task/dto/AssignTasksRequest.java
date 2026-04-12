package com.taskboard.task.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class AssignTasksRequest {
    @NotNull(message = "boardId is required")
    private Long boardId;

    @NotNull(message = "assigneeId is required")
    private Long assigneeId;

    @NotEmpty(message = "taskIds is required")
    private List<Long> taskIds;
}
