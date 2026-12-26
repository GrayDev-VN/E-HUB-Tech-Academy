package com.ehub.dto.community;

import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;

public record UpdateTagRequest(

        @Size(min = 1, max = 255,
                message = "Tên thẻ phải từ 1 đến 255 ký tự")
        String name,

        @Size(min = 1, max = 255,
                message = "Slug thẻ phải từ 1 đến 255 ký tự")
        @Pattern(regexp = "^[a-z0-9]+(-[a-z0-9]+)*$", message = "Slug chỉ gồm chữ thường, số và dấu gạch ngang")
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
