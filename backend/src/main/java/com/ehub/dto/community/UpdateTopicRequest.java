package com.ehub.dto.community;

import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;

public record UpdateTopicRequest(

        @Size(min = 1, max = 255,
                message = "Tên chuyên mục phải từ 1 đến 255 ký tự")
        String name,

        @Size(min = 1, max = 255,
                message = "Slug chuyên mục phải từ 1 đến 255 ký tự")
        @Pattern(regexp = "^[a-z0-9]+(-[a-z0-9]+)*$", message = "Slug chỉ gồm chữ thường, số và dấu gạch ngang")
        String slug
) {

    public UpdateTopicRequest {
        if (name != null) {
            name = name.trim();
        }
        if (slug != null) {
            slug = slug.trim();
        }
    }
}
