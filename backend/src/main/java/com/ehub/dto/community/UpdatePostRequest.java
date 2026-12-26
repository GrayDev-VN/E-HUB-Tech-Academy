package com.ehub.dto.community;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record UpdatePostRequest(

        @Size(min = 1, max = 180,
                message = "Tiêu đề phải từ 1 đến 180 ký tự")
        String title,

        @Pattern(
                regexp = "(?s).*\\S.*",
                message = "Nội dung không được để trống"
        )
        String content,

        UUID topicId,

        @Size(max = 5, message = "Mỗi bài viết tối đa 5 thẻ")
        List<@NotNull(message = "ID thẻ không được null") UUID> tagIds
) {

    public UpdatePostRequest {
        if (title != null) {
            title = title.trim();
        }
    }
}