package com.ehub.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateReplyRequest(

        @NotBlank(message = "Nội dung trả lời không được để trống")
        String content
) {
}