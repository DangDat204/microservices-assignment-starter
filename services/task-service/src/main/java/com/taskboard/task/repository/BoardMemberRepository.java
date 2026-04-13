package com.taskboard.task.repository;

import com.taskboard.task.entity.BoardMember;
import com.taskboard.shared.enums.BoardRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BoardMemberRepository extends JpaRepository<BoardMember, Long> {
    Optional<BoardMember> findByBoardIdAndUserId(Long boardId, Long userId);
    Optional<BoardMember> findByBoardIdAndRole(Long boardId, BoardRole role);
    boolean existsByBoardIdAndUserIdAndRole(Long boardId, Long userId, BoardRole role);
}
