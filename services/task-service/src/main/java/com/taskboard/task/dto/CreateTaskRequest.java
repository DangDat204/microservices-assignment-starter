package com.taskboard.task.dto;

import com.taskboard.shared.enums.TaskPriority;
import com.taskboard.shared.enums.TaskStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CreateTaskRequest {
    @NotNull(message = "boardId is required")
    private Long boardId;

    @NotBlank(message = "title is required")
    @Size(max = 255, message = "title must be less than 255 characters")
    private String title;

    private String description;
    private TaskStatus status = TaskStatus.TODO;
    private TaskPriority priority = TaskPriority.MEDIUM;
    private Long assigneeId;
    private LocalDateTime deadline;
}
