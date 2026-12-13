package com.ehub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateReplyRequest(

        @NotBlank(message = "Nội dung trả lời không được để trống")
        @Size(max = 5000, message = "Phản hồi tối đa 5000 ký tự")
        String content,

        UUID parentId
) {
    public CreateReplyRequest { if (content != null) content = content.trim(); }
}
