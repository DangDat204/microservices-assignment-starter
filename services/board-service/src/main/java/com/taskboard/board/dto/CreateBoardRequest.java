package com.taskboard.board.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateBoardRequest {
    @NotBlank(message = "Board name is required")
    @Size(max = 255, message = "Board name must be less than 255 characters")
    private String name;
}
