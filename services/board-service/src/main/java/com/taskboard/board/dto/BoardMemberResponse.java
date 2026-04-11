package com.taskboard.board.dto;

import com.taskboard.shared.enums.BoardRole;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class BoardMemberResponse {
    private Long userId;
    private BoardRole role;
}
