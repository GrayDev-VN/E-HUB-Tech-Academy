package com.ehub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record CreatePostRequest(

        @NotBlank(message = "Tiêu đề không được để trống")
        @Size(min = 10, max = 180, message = "Tiêu đề từ 10 đến 180 ký tự")
        String title,

        @NotBlank(message = "Nội dung không được để trống")
        @Size(min = 30, max = 20000, message = "Nội dung từ 30 đến 20000 ký tự")
        String content,

        @NotNull(message = "Vui lòng chọn chuyên mục")
        UUID topicId,

        @Size(max = 5, message = "Mỗi bài viết tối đa 5 thẻ")
        List<@NotNull(message = "ID thẻ không được null") UUID> tagIds
) {

    public CreatePostRequest {
        if (content != null) content = content.trim();
        if (title != null) {
            title = title.trim();
        }
        if (tagIds == null) {
            tagIds = List.of();
        }
    }
}
