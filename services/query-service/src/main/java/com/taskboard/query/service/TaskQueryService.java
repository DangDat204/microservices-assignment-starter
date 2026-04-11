package com.taskboard.query.service;

import com.taskboard.query.entity.TaskView;
import com.taskboard.query.exception.NotFoundException;
import com.taskboard.query.repository.TaskViewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TaskQueryService {

    private final TaskViewRepository taskViewRepository;

    @Transactional(readOnly = true)
    public List<TaskView> searchTasks(Long boardId, String status, String priority, Long assigneeId, String keyword) {
        Specification<TaskView> spec = Specification.where(null);

        if (boardId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("boardId"), boardId));
        }
        if (status != null && !status.isBlank()) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        if (priority != null && !priority.isBlank()) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("priority"), priority));
        }
        if (assigneeId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("assigneeId"), assigneeId));
        }
        if (keyword != null && !keyword.isBlank()) {
            String pattern = "%" + keyword.toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("title")), pattern),
                    cb.like(cb.lower(root.get("description")), pattern)
            ));
        }

        return taskViewRepository.findAll(spec);
    }

    @Transactional(readOnly = true)
    public TaskView getTaskById(Long taskId) {
        return taskViewRepository.findById(taskId)
                .orElseThrow(() -> new NotFoundException("Task not found in read model: " + taskId));
    }
}
