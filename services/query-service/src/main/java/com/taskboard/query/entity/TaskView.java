package com.taskboard.query.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "task_views")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskView {

    @Id
    @Column(name = "task_id")
    private Long taskId;

    @Column(name = "board_id", nullable = false)
    private Long boardId;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(length = 20)
    private String status;

    @Column(length = 20)
    private String priority;

    @Column(name = "assignee_id")
    private Long assigneeId;

    @Column(name = "deadline")
    private LocalDateTime deadline;

    @Column(name = "comment_count", nullable = false)
    private Integer commentCount;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
