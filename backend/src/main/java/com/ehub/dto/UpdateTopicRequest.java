package com.ehub.dto;

import jakarta.validation.constraints.Size;

public record UpdateTopicRequest(

        @Size(min = 1, max = 255,
                message = "Tên chuyên mục phải từ 1 đến 255 ký tự")
        String name,

        @Size(min = 1, max = 255,
                message = "Slug chuyên mục phải từ 1 đến 255 ký tự")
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