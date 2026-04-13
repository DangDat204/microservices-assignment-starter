package com.taskboard.board.service;

import com.taskboard.board.dto.AddMemberRequest;
import com.taskboard.board.dto.BoardMemberResponse;
import com.taskboard.board.dto.BoardResponse;
import com.taskboard.board.dto.CreateBoardRequest;
import com.taskboard.board.entity.Board;
import com.taskboard.board.entity.BoardMember;
import com.taskboard.board.exception.BadRequestException;
import com.taskboard.board.exception.ForbiddenException;
import com.taskboard.board.exception.NotFoundException;
import com.taskboard.board.repository.BoardMemberRepository;
import com.taskboard.board.repository.BoardRepository;
import com.taskboard.shared.enums.BoardRole;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BoardService {

    private final BoardRepository boardRepository;
    private final BoardMemberRepository boardMemberRepository;
    private final AuthUserClient authUserClient;

    @Transactional
    public BoardResponse createBoard(Long currentUserId, CreateBoardRequest request) {
        Board board = Board.builder()
                .name(request.getName().trim())
                .ownerId(currentUserId)
                .build();
        board = boardRepository.save(board);

        BoardMember ownerMembership = BoardMember.builder()
                .boardId(board.getId())
                .userId(currentUserId)
                .role(BoardRole.OWNER)
                .build();
        boardMemberRepository.save(ownerMembership);

        return toBoardResponse(board);
    }

    @Transactional(readOnly = true)
    public List<BoardResponse> getMyBoards(Long currentUserId) {
        List<BoardMember> memberships = boardMemberRepository.findByUserId(currentUserId);
        List<BoardResponse> result = new ArrayList<>();
        for (BoardMember membership : memberships) {
            Board board = boardRepository.findById(membership.getBoardId())
                    .orElseThrow(() -> new NotFoundException("Board not found: " + membership.getBoardId()));
            result.add(toBoardResponse(board));
        }
        result.sort(Comparator.comparing(BoardResponse::getCreatedAt));
        return result;
    }

    @Transactional(readOnly = true)
    public BoardResponse getBoardById(Long currentUserId, Long boardId) {
        Board board = getExistingBoard(boardId);
        ensureMember(boardId, currentUserId);
        return toBoardResponse(board);
    }

    @Transactional
    public void deleteBoard(Long currentUserId, Long boardId) {
        Board board = getExistingBoard(boardId);
        ensureOwner(board, currentUserId);
        boardRepository.delete(board);
    }

    @Transactional
    public BoardMemberResponse addMember(Long currentUserId, Long boardId, AddMemberRequest request) {
        Board board = getExistingBoard(boardId);
        ensureOwner(board, currentUserId);

        Long targetUserId = resolveTargetUserId(request);

        if (targetUserId.equals(board.getOwnerId())) {
            throw new BadRequestException("Owner is already a member with OWNER role");
        }

        BoardRole role = request.getRole() == null ? BoardRole.MEMBER : request.getRole();
        if (role == BoardRole.OWNER) {
            throw new BadRequestException("Cannot assign OWNER role via add member endpoint");
        }

        if (boardMemberRepository.findByBoardIdAndUserId(boardId, targetUserId).isPresent()) {
            throw new BadRequestException("User is already a member of this board");
        }

        BoardMember member = BoardMember.builder()
                .boardId(boardId)
            .userId(targetUserId)
                .role(role)
                .build();
        BoardMember saved = boardMemberRepository.save(member);

        return BoardMemberResponse.builder()
                .userId(saved.getUserId())
                .role(saved.getRole())
                .build();
    }

    private Long resolveTargetUserId(AddMemberRequest request) {
        if (request.getUserId() != null) {
            return request.getUserId();
        }

        String username = request.getUsername() == null ? "" : request.getUsername().trim();
        if (username.isEmpty()) {
            throw new BadRequestException("Either userId or username is required");
        }

        return authUserClient.getUserIdByUsername(username)
                .orElseThrow(() -> new NotFoundException("User not found with username: " + username));
    }

    @Transactional
    public void removeMember(Long currentUserId, Long boardId, Long memberUserId) {
        Board board = getExistingBoard(boardId);
        ensureOwner(board, currentUserId);

        if (memberUserId.equals(board.getOwnerId())) {
            throw new BadRequestException("Cannot remove board owner");
        }

        BoardMember member = boardMemberRepository.findByBoardIdAndUserId(boardId, memberUserId)
                .orElseThrow(() -> new NotFoundException("Member not found in this board"));
        boardMemberRepository.delete(member);
    }

    private Board getExistingBoard(Long boardId) {
        return boardRepository.findById(boardId)
                .orElseThrow(() -> new NotFoundException("Board not found: " + boardId));
    }

    private void ensureOwner(Board board, Long currentUserId) {
        if (!board.getOwnerId().equals(currentUserId)) {
            throw new ForbiddenException("Only OWNER can perform this action");
        }
    }

    private void ensureMember(Long boardId, Long currentUserId) {
        boolean isMember = boardMemberRepository.findByBoardIdAndUserId(boardId, currentUserId).isPresent();
        if (!isMember) {
            throw new ForbiddenException("Only board members can access this board");
        }
    }

    private BoardResponse toBoardResponse(Board board) {
        List<BoardMemberResponse> members = boardMemberRepository.findByBoardId(board.getId()).stream()
                .map(member -> BoardMemberResponse.builder()
                        .userId(member.getUserId())
                        .role(member.getRole())
                        .build())
                .toList();

        return BoardResponse.builder()
                .id(board.getId())
                .name(board.getName())
                .ownerId(board.getOwnerId())
                .createdAt(board.getCreatedAt())
                .members(members)
                .build();
    }
}
