package com.ehub.dto.community;

import jakarta.validation.constraints.NotBlank;

import java.util.UUID;

public record CreateReplyRequest(

        @NotBlank(message = "Nội dung trả lời không được để trống")
        String content,

        UUID parentId
) {
}