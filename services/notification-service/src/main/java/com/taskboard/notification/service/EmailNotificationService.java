package com.taskboard.notification.service;

import com.taskboard.shared.event.TaskEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailNotificationService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String from;

    public void sendTaskAssignedEmail(TaskEvent event) {
        if (event.getAssigneeEmail() == null || event.getAssigneeEmail().isBlank()) {
            log.info("Skip email TASK_ASSIGNED because assigneeEmail is empty. taskId={}", event.getTaskId());
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from == null || from.isBlank() ? "noreply@taskboard.local" : from);
        message.setTo(event.getAssigneeEmail());
        message.setSubject("Task assigned: " + event.getTitle());
        message.setText("You were assigned a task. Task ID: " + event.getTaskId() + ", title: " + event.getTitle());
        mailSender.send(message);
    }

    public void sendDeadlineWarningEmail(TaskEvent event) {
        if (event.getAssigneeEmail() == null || event.getAssigneeEmail().isBlank()) {
            log.info("Skip email DEADLINE_WARNING because assigneeEmail is empty. taskId={}", event.getTaskId());
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from == null || from.isBlank() ? "noreply@taskboard.local" : from);
        message.setTo(event.getAssigneeEmail());
        message.setSubject("Deadline warning: " + event.getTitle());
        message.setText("Task deadline warning. Task ID: " + event.getTaskId() + ", hoursRemaining: " + event.getHoursRemaining());
        mailSender.send(message);
    }
}
