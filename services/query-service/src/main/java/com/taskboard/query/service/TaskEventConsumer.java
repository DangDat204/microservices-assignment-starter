package com.taskboard.query.service;

import com.taskboard.query.entity.TaskView;
import com.taskboard.query.repository.TaskViewRepository;
import com.taskboard.shared.enums.EventType;
import com.taskboard.shared.event.TaskEvent;
import com.taskboard.shared.util.RabbitMQConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class TaskEventConsumer {

    private final TaskViewRepository taskViewRepository;

    @RabbitListener(queues = RabbitMQConstants.QUERY_SYNC_QUEUE)
    @Transactional
    public void handleTaskEvent(TaskEvent event) {
        if (event == null || event.getEventType() == null || event.getTaskId() == null) {
            return;
        }

        EventType eventType = event.getEventType();
        log.info("Received event: {} for taskId={}", eventType, event.getTaskId());

        switch (eventType) {
            case TASK_DELETED -> taskViewRepository.deleteById(event.getTaskId());
            case COMMENT_ADDED -> applyCommentAdded(event);
            case TASK_CREATED, TASK_UPDATED, TASK_ASSIGNED -> upsertFromEvent(event);
            default -> log.info("Skip unsupported event type: {}", eventType);
        }
    }

    private void upsertFromEvent(TaskEvent event) {
        TaskView current = taskViewRepository.findById(event.getTaskId())
                .orElse(TaskView.builder().taskId(event.getTaskId()).commentCount(0).build());

        current.setBoardId(event.getBoardId());
        current.setTitle(event.getTitle());
        current.setDescription(event.getDescription());
        current.setStatus(event.getStatus());
        current.setPriority(event.getPriority());
        current.setAssigneeId(event.getAssigneeId());
        current.setDeadline(event.getDeadline());

        if (current.getCreatedAt() == null) {
            current.setCreatedAt(event.getTimestamp());
        }
        current.setUpdatedAt(event.getTimestamp());

        if (current.getCommentCount() == null) {
            current.setCommentCount(0);
        }

        taskViewRepository.save(current);
    }

    private void applyCommentAdded(TaskEvent event) {
        TaskView current = taskViewRepository.findById(event.getTaskId())
                .orElse(TaskView.builder().taskId(event.getTaskId()).commentCount(0).build());

        if (current.getBoardId() == null) {
            current.setBoardId(event.getBoardId());
        }
        if (current.getTitle() == null) {
            current.setTitle(event.getTitle());
        }
        if (current.getStatus() == null) {
            current.setStatus(event.getStatus());
        }
        if (current.getPriority() == null) {
            current.setPriority(event.getPriority());
        }

        int count = current.getCommentCount() == null ? 0 : current.getCommentCount();
        current.setCommentCount(count + 1);
        current.setUpdatedAt(event.getTimestamp());

        taskViewRepository.save(current);
    }
}
