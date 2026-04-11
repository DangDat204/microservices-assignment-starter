package com.taskboard.board.repository;

import com.taskboard.board.entity.BoardMember;
import com.taskboard.shared.enums.BoardRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BoardMemberRepository extends JpaRepository<BoardMember, Long> {
    List<BoardMember> findByBoardId(Long boardId);
    List<BoardMember> findByUserId(Long userId);
    Optional<BoardMember> findByBoardIdAndUserId(Long boardId, Long userId);
    boolean existsByBoardIdAndUserIdAndRole(Long boardId, Long userId, BoardRole role);
    void deleteByBoardIdAndUserId(Long boardId, Long userId);
}
