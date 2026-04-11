package com.taskboard.task.service;

import com.taskboard.shared.enums.TaskStatus;
import com.taskboard.task.entity.Task;
import com.taskboard.task.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class DeadlineWarningScheduler {

    private final TaskRepository taskRepository;
    private final TaskEventPublisher taskEventPublisher;

    @Value("${task.deadline.warning-window-hours:24}")
    private long warningWindowHours;

    @Value("${task.deadline.warning-min-interval-minutes:360}")
    private long warningMinIntervalMinutes;

    // Runs every 15 minutes by default to detect near-deadline tasks.
    @Scheduled(fixedDelayString = "${task.deadline.warning-check-ms:900000}")
    @Transactional
    public void emitDeadlineWarnings() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime windowEnd = now.plusHours(warningWindowHours);

        List<Task> candidates = taskRepository
                .findByDeadlineBetweenAndAssigneeIdIsNotNullAndStatusNot(now, windowEnd, TaskStatus.DONE);

        int sent = 0;
        for (Task task : candidates) {
            if (task.getDeadline() == null) {
                continue;
            }

            if (task.getLastDeadlineWarningAt() != null &&
                    Duration.between(task.getLastDeadlineWarningAt(), now).toMinutes() < warningMinIntervalMinutes) {
                continue;
            }

            long hoursRemaining = Math.max(0, Duration.between(now, task.getDeadline()).toHours());
            taskEventPublisher.publishDeadlineWarning(task, hoursRemaining);
            task.setLastDeadlineWarningAt(now);
            sent++;
        }

        if (sent > 0) {
            log.info("Published {} DEADLINE_WARNING event(s)", sent);
        }
    }
}