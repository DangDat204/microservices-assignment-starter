package com.taskboard.task.dto;

import com.taskboard.shared.enums.TaskPriority;
import com.taskboard.shared.enums.TaskStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UpdateTaskRequest {
    @NotBlank(message = "title is required")
    @Size(max = 255, message = "title must be less than 255 characters")
    private String title;

    private String description;
    private TaskStatus status;
    private TaskPriority priority;
    private Long assigneeId;
    private LocalDateTime deadline;
}
