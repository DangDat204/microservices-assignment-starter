package com.taskboard.board.dto;

import com.taskboard.shared.enums.BoardRole;
import jakarta.validation.constraints.AssertTrue;
import lombok.Data;

@Data
public class AddMemberRequest {
    private Long userId;

    private String username;

    private BoardRole role = BoardRole.MEMBER;

    @AssertTrue(message = "Either userId or username is required")
    public boolean isInviteTargetProvided() {
        return userId != null || (username != null && !username.trim().isEmpty());
    }
}
