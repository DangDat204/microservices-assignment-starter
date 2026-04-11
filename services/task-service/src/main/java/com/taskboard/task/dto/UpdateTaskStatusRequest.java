package com.taskboard.task.dto;

import com.taskboard.shared.enums.TaskStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateTaskStatusRequest {
    @NotNull(message = "status is required")
    private TaskStatus status;
}
