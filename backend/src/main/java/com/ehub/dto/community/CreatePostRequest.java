package com.ehub.dto.community;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record CreatePostRequest(

        @NotBlank(message = "Tiêu đề không được để trống")
        @Size(max = 180, message = "Tiêu đề tối đa 180 ký tự")
        String title,

        @NotBlank(message = "Nội dung không được để trống")
        String content,

        @NotNull(message = "Vui lòng chọn chuyên mục")
        UUID topicId,

        @Size(max = 5, message = "Mỗi bài viết tối đa 5 thẻ")
        List<@NotNull(message = "ID thẻ không được null") UUID> tagIds
) {

    public CreatePostRequest {
        if (title != null) {
            title = title.trim();
        }
        if (tagIds == null) {
            tagIds = List.of();
        }
    }
}