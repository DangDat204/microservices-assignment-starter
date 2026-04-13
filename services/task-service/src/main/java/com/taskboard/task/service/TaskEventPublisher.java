package com.taskboard.task.service;

import com.taskboard.shared.enums.EventType;
import com.taskboard.shared.util.RabbitMQConstants;
import com.taskboard.task.repository.BoardMemberRepository;
import com.taskboard.shared.enums.BoardRole;
import com.taskboard.task.entity.Task;
import com.taskboard.task.entity.TaskComment;
import com.taskboard.shared.event.TaskEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class TaskEventPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final AuthUserClient authUserClient;
    private final BoardMemberRepository boardMemberRepository;

    public void publishTaskCreated(Task task) {
        publish(buildTaskEvent(task, EventType.TASK_CREATED), RabbitMQConstants.TASK_CREATED_KEY);
    }

    public void publishTaskUpdated(Task task) {
        publish(buildTaskEvent(task, EventType.TASK_UPDATED), RabbitMQConstants.TASK_UPDATED_KEY);
    }

    public void publishTaskDeleted(Task task) {
        publish(buildTaskEvent(task, EventType.TASK_DELETED), RabbitMQConstants.TASK_DELETED_KEY);
    }

    public void publishTaskAssigned(Task task) {
        publish(buildTaskEvent(task, EventType.TASK_ASSIGNED), RabbitMQConstants.TASK_ASSIGNED_KEY);
    }

    public void publishDeadlineWarning(Task task, Long hoursRemaining) {
        TaskEvent event = buildTaskEvent(task, EventType.DEADLINE_WARNING);
        event.setHoursRemaining(hoursRemaining);
        publish(event, RabbitMQConstants.DEADLINE_WARNING_KEY);
    }

    public void publishCommentAdded(Task task, TaskComment comment) {
        TaskEvent event = buildTaskEvent(task, EventType.COMMENT_ADDED);
        event.setCommentId(comment.getId());
        event.setCommentContent(comment.getContent());
        event.setCommentUserId(comment.getUserId());
        publish(event, RabbitMQConstants.COMMENT_ADDED_KEY);
    }

    private TaskEvent buildTaskEvent(Task task, EventType eventType) {
        TaskEvent.TaskEventBuilder builder = TaskEvent.builder()
                .eventType(eventType)
                .taskId(task.getId())
                .boardId(task.getBoardId())
                .title(task.getTitle())
                .description(task.getDescription())
                .status(task.getStatus().name())
                .priority(task.getPriority().name())
                .assigneeId(task.getAssigneeId())
                .deadline(task.getDeadline())
                .timestamp(LocalDateTime.now());

        if (task.getAssigneeId() != null) {
            authUserClient.getUserById(task.getAssigneeId()).ifPresent(user -> {
                builder.assigneeName(user.getFullName());
                builder.assigneeEmail(user.getEmail());
            });
        }

        boardMemberRepository.findByBoardIdAndRole(task.getBoardId(), BoardRole.OWNER)
                .ifPresent(ownerMember -> {
                    builder.ownerId(ownerMember.getUserId());
                    authUserClient.getUserById(ownerMember.getUserId()).ifPresent(owner -> {
                        builder.ownerName(owner.getFullName());
                        builder.ownerEmail(owner.getEmail());
                    });
                });

        return builder.build();
    }

    private void publish(TaskEvent event, String routingKey) {
        rabbitTemplate.convertAndSend(RabbitMQConstants.TASK_EXCHANGE, routingKey, event);
    }
}
