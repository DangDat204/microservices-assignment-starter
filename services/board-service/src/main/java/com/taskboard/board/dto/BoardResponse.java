package com.taskboard.board.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class BoardResponse {
    private Long id;
    private String name;
    private Long ownerId;
    private LocalDateTime createdAt;
    private List<BoardMemberResponse> members;
}
