package com.ehub.dto.community;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateCommentRequest(

        @NotBlank(message = "Nội dung bình luận không được để trống")
        @Size(max = 2000, message = "Nội dung bình luận tối đa 2000 ký tự")
        String content
) {

    public UpdateCommentRequest {
        if (content != null) {
            content = content.trim();
        }
    }
}