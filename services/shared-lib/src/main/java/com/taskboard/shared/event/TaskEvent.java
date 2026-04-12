package com.taskboard.shared.event;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.taskboard.shared.enums.EventType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskEvent {
    private EventType eventType;
    private Long taskId;
    private Long boardId;
    private String boardName;
    private String title;
    private String description;
    private String status;
    private String priority;
    private Long assigneeId;
    private String assigneeName;
    private String assigneeEmail;
    private Long ownerId;
    private String ownerName;
    private String ownerEmail;
    
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime deadline;
    
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime timestamp;
    
    private Long commentId;
    private String commentContent;
    private Long commentUserId;
    private String commentUserName;
    
    // For deadline warnings
    private Long hoursRemaining;
}
