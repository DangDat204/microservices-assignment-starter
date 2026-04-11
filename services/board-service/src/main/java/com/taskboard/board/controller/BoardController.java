package com.taskboard.board.controller;

import com.taskboard.board.dto.AddMemberRequest;
import com.taskboard.board.dto.BoardMemberResponse;
import com.taskboard.board.dto.BoardResponse;
import com.taskboard.board.dto.CreateBoardRequest;
import com.taskboard.board.security.SecurityUtils;
import com.taskboard.board.service.BoardService;
import com.taskboard.shared.dto.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/boards")
@RequiredArgsConstructor
public class BoardController {

    private final BoardService boardService;
    private final SecurityUtils securityUtils;

    @PostMapping
    public ResponseEntity<ApiResponse<BoardResponse>> createBoard(@Valid @RequestBody CreateBoardRequest request) {
        Long userId = securityUtils.getCurrentUserId();
        BoardResponse response = boardService.createBoard(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Board created successfully", response));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<BoardResponse>>> getMyBoards() {
        Long userId = securityUtils.getCurrentUserId();
        List<BoardResponse> response = boardService.getMyBoards(userId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/{boardId}")
    public ResponseEntity<ApiResponse<BoardResponse>> getBoard(@PathVariable Long boardId) {
        Long userId = securityUtils.getCurrentUserId();
        BoardResponse response = boardService.getBoardById(userId, boardId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @DeleteMapping("/{boardId}")
    public ResponseEntity<ApiResponse<Void>> deleteBoard(@PathVariable Long boardId) {
        Long userId = securityUtils.getCurrentUserId();
        boardService.deleteBoard(userId, boardId);
        return ResponseEntity.ok(ApiResponse.success("Board deleted successfully", null));
    }

    @PostMapping("/{boardId}/members")
    public ResponseEntity<ApiResponse<BoardMemberResponse>> addMember(
            @PathVariable Long boardId,
            @Valid @RequestBody AddMemberRequest request
    ) {
        Long userId = securityUtils.getCurrentUserId();
        BoardMemberResponse response = boardService.addMember(userId, boardId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Member added successfully", response));
    }

    @DeleteMapping("/{boardId}/members/{memberUserId}")
    public ResponseEntity<ApiResponse<Void>> removeMember(
            @PathVariable Long boardId,
            @PathVariable Long memberUserId
    ) {
        Long userId = securityUtils.getCurrentUserId();
        boardService.removeMember(userId, boardId, memberUserId);
        return ResponseEntity.ok(ApiResponse.success("Member removed successfully", null));
    }
}
