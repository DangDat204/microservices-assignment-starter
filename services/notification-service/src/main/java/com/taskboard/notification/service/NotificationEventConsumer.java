package com.taskboard.notification.service;

import com.taskboard.shared.enums.EventType;
import com.taskboard.shared.event.TaskEvent;
import com.taskboard.shared.util.RabbitMQConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationEventConsumer {

    private final EmailNotificationService emailNotificationService;

    @RabbitListener(queues = RabbitMQConstants.NOTIFICATION_QUEUE)
    public void consume(TaskEvent event) {
        if (event == null || event.getEventType() == null) {
            return;
        }

        EventType type = event.getEventType();
        log.info("Notification event received: {} taskId={} assigneeId={} assigneeEmail={} ownerEmail={}",
            type, event.getTaskId(), event.getAssigneeId(), event.getAssigneeEmail(), event.getOwnerEmail());

        try {
            if (type == EventType.TASK_ASSIGNED) {
                emailNotificationService.sendTaskAssignedEmail(event);
            } else if (type == EventType.DEADLINE_WARNING) {
                emailNotificationService.sendDeadlineWarningEmail(event);
            }
        } catch (Exception ex) {
            log.error("Failed to send email for event {} taskId={}: {}", type, event.getTaskId(), ex.getMessage());
        }
    }
}
