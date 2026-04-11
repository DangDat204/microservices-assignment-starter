package com.taskboard.query.repository;

import com.taskboard.query.entity.TaskView;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface TaskViewRepository extends JpaRepository<TaskView, Long>, JpaSpecificationExecutor<TaskView> {
}
