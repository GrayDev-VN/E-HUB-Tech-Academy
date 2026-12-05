package com.ehub.dto;

import jakarta.validation.constraints.Size;

public record UpdateTagRequest(

        @Size(min = 1, max = 255,
                message = "Tên thẻ phải từ 1 đến 255 ký tự")
        String name,

        @Size(min = 1, max = 255,
                message = "Slug thẻ phải từ 1 đến 255 ký tự")
        String slug
) {

    public UpdateTagRequest {
        if (name != null) {
            name = name.trim();
        }
        if (slug != null) {
            slug = slug.trim();
        }
    }
}