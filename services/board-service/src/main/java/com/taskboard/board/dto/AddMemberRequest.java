package com.taskboard.board.dto;

import com.taskboard.shared.enums.BoardRole;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AddMemberRequest {
    @NotNull(message = "userId is required")
    private Long userId;

    private BoardRole role = BoardRole.MEMBER;
}
