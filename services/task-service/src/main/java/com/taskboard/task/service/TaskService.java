package com.taskboard.task.service;

import com.taskboard.shared.enums.BoardRole;
import com.taskboard.shared.enums.TaskPriority;
import com.taskboard.shared.enums.TaskStatus;
import com.taskboard.task.dto.*;
import com.taskboard.task.entity.Task;
import com.taskboard.task.entity.TaskComment;
import com.taskboard.task.exception.BadRequestException;
import com.taskboard.task.exception.ForbiddenException;
import com.taskboard.task.exception.NotFoundException;
import com.taskboard.task.repository.BoardMemberRepository;
import com.taskboard.task.repository.TaskCommentRepository;
import com.taskboard.task.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class TaskService {

    private final TaskRepository taskRepository;
    private final TaskCommentRepository taskCommentRepository;
    private final BoardMemberRepository boardMemberRepository;
    private final TaskEventPublisher taskEventPublisher;

    @Transactional
    public TaskResponse createTask(Long currentUserId, CreateTaskRequest request) {
        ensureBoardMember(request.getBoardId(), currentUserId);
        validateAssigneeIfPresent(request.getBoardId(), request.getAssigneeId());
        validateDeadlineIfPresent(request.getDeadline());

        Task task = Task.builder()
                .boardId(request.getBoardId())
                .title(request.getTitle().trim())
                .description(request.getDescription())
                .status(request.getStatus() == null ? TaskStatus.TODO : request.getStatus())
                .priority(request.getPriority() == null ? TaskPriority.MEDIUM : request.getPriority())
                .assigneeId(request.getAssigneeId())
                .deadline(request.getDeadline())
                .createdBy(currentUserId)
                .build();
        Task saved = taskRepository.save(task);

        taskEventPublisher.publishTaskCreated(saved);
        if (saved.getAssigneeId() != null) {
            taskEventPublisher.publishTaskAssigned(saved);
        }

        return toTaskResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> getTasksByBoard(Long currentUserId, Long boardId) {
        ensureBoardMember(boardId, currentUserId);
        return taskRepository.findByBoardId(boardId).stream()
                .sorted(Comparator.comparing(Task::getCreatedAt))
                .map(this::toTaskResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public TaskResponse getTaskById(Long currentUserId, Long taskId) {
        Task task = getExistingTask(taskId);
        ensureBoardMember(task.getBoardId(), currentUserId);
        return toTaskResponse(task);
    }

    @Transactional
    public TaskResponse updateTask(Long currentUserId, Long taskId, UpdateTaskRequest request) {
        Task task = getExistingTask(taskId);
        ensureBoardMember(task.getBoardId(), currentUserId);
        validateAssigneeIfPresent(task.getBoardId(), request.getAssigneeId());
        validateDeadlineIfPresent(request.getDeadline());

        Long previousAssigneeId = task.getAssigneeId();
        task.setTitle(request.getTitle().trim());
        task.setDescription(request.getDescription());
        task.setStatus(request.getStatus() == null ? task.getStatus() : request.getStatus());
        task.setPriority(request.getPriority() == null ? task.getPriority() : request.getPriority());
        task.setAssigneeId(request.getAssigneeId());
        task.setDeadline(request.getDeadline());

        Task saved = taskRepository.save(task);
        taskEventPublisher.publishTaskUpdated(saved);
        if (assigneeChanged(previousAssigneeId, saved.getAssigneeId()) && saved.getAssigneeId() != null) {
            taskEventPublisher.publishTaskAssigned(saved);
        }

        return toTaskResponse(saved);
    }

    @Transactional
    public TaskResponse updateTaskStatus(Long currentUserId, Long taskId, UpdateTaskStatusRequest request) {
        Task task = getExistingTask(taskId);
        ensureBoardMember(task.getBoardId(), currentUserId);

        task.setStatus(request.getStatus());
        Task saved = taskRepository.save(task);
        taskEventPublisher.publishTaskUpdated(saved);
        return toTaskResponse(saved);
    }

    @Transactional
    public List<TaskResponse> assignTasks(Long currentUserId, AssignTasksRequest request) {
        ensureBoardOwner(request.getBoardId(), currentUserId);
        validateAssigneeIfPresent(request.getBoardId(), request.getAssigneeId());

        Set<Long> uniqueTaskIds = new HashSet<>(request.getTaskIds());
        if (uniqueTaskIds.contains(null)) {
            throw new BadRequestException("taskIds must not contain null");
        }

        List<Task> tasks = taskRepository.findAllById(uniqueTaskIds);
        if (tasks.size() != uniqueTaskIds.size()) {
            throw new NotFoundException("One or more tasks were not found");
        }

        for (Task task : tasks) {
            if (!task.getBoardId().equals(request.getBoardId())) {
                throw new BadRequestException("All taskIds must belong to the same board");
            }
        }

        List<Task> savedTasks = new java.util.ArrayList<>();
        for (Task task : tasks) {
            Long previousAssigneeId = task.getAssigneeId();
            task.setAssigneeId(request.getAssigneeId());
            Task saved = taskRepository.save(task);
            savedTasks.add(saved);
            taskEventPublisher.publishTaskUpdated(saved);
            if (assigneeChanged(previousAssigneeId, saved.getAssigneeId()) && saved.getAssigneeId() != null) {
                taskEventPublisher.publishTaskAssigned(saved);
            }
        }

        return savedTasks.stream().map(this::toTaskResponse).toList();
    }

    @Transactional
    public void deleteTask(Long currentUserId, Long taskId) {
        Task task = getExistingTask(taskId);
        ensureBoardOwner(task.getBoardId(), currentUserId);

        taskRepository.delete(task);
        taskEventPublisher.publishTaskDeleted(task);
    }

    @Transactional
    public TaskCommentResponse addComment(Long currentUserId, Long taskId, AddCommentRequest request) {
        Task task = getExistingTask(taskId);
        ensureBoardMember(task.getBoardId(), currentUserId);

        TaskComment comment = TaskComment.builder()
                .taskId(taskId)
                .userId(currentUserId)
                .content(request.getContent().trim())
                .build();
        TaskComment saved = taskCommentRepository.save(comment);
        taskEventPublisher.publishCommentAdded(task, saved);

        return toCommentResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<TaskCommentResponse> getComments(Long currentUserId, Long taskId) {
        Task task = getExistingTask(taskId);
        ensureBoardMember(task.getBoardId(), currentUserId);
        return taskCommentRepository.findByTaskIdOrderByCreatedAtAsc(taskId).stream()
                .map(this::toCommentResponse)
                .toList();
    }

    private Task getExistingTask(Long taskId) {
        return taskRepository.findById(taskId)
                .orElseThrow(() -> new NotFoundException("Task not found: " + taskId));
    }

    private void ensureBoardMember(Long boardId, Long userId) {
        boolean isMember = boardMemberRepository.findByBoardIdAndUserId(boardId, userId).isPresent();
        if (!isMember) {
            throw new ForbiddenException("Only board members can perform this action");
        }
    }

    private void ensureBoardOwner(Long boardId, Long userId) {
        boolean isOwner = boardMemberRepository.existsByBoardIdAndUserIdAndRole(boardId, userId, BoardRole.OWNER);
        if (!isOwner) {
            throw new ForbiddenException("Only OWNER can delete task");
        }
    }

    private void validateAssigneeIfPresent(Long boardId, Long assigneeId) {
        if (assigneeId == null) {
            return;
        }
        boolean isMember = boardMemberRepository.findByBoardIdAndUserId(boardId, assigneeId).isPresent();
        if (!isMember) {
            throw new BadRequestException("Assignee must be a member of the board");
        }
    }

    private void validateDeadlineIfPresent(LocalDateTime deadline) {
        if (deadline != null && deadline.isBefore(LocalDateTime.now())) {
            throw new BadRequestException("Deadline must be in the present or future");
        }
    }

    private boolean assigneeChanged(Long previousAssigneeId, Long currentAssigneeId) {
        if (previousAssigneeId == null) {
            return currentAssigneeId != null;
        }
        return !previousAssigneeId.equals(currentAssigneeId);
    }

    private TaskResponse toTaskResponse(Task task) {
        List<TaskCommentResponse> comments = taskCommentRepository.findByTaskIdOrderByCreatedAtAsc(task.getId()).stream()
                .map(this::toCommentResponse)
                .toList();

        return TaskResponse.builder()
                .id(task.getId())
                .boardId(task.getBoardId())
                .title(task.getTitle())
                .description(task.getDescription())
                .status(task.getStatus())
                .priority(task.getPriority())
                .assigneeId(task.getAssigneeId())
                .deadline(task.getDeadline())
                .createdBy(task.getCreatedBy())
                .createdAt(task.getCreatedAt())
                .updatedAt(task.getUpdatedAt())
                .comments(comments)
                .build();
    }

    private TaskCommentResponse toCommentResponse(TaskComment comment) {
        return TaskCommentResponse.builder()
                .id(comment.getId())
                .taskId(comment.getTaskId())
                .userId(comment.getUserId())
                .content(comment.getContent())
                .createdAt(comment.getCreatedAt())
                .build();
    }
}
