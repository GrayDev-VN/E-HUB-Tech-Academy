package com.ehub.dto.community;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateTopicRequest(

        @NotBlank(message = "Tên chuyên mục không được để trống")
        @Size(max = 255, message = "Tên chuyên mục tối đa 255 ký tự")
        String name,

        @NotBlank(message = "Slug chuyên mục không được để trống")
        @Size(max = 255, message = "Slug chuyên mục tối đa 255 ký tự")
        @Pattern(regexp = "^[a-z0-9]+(-[a-z0-9]+)*$", message = "Slug chỉ gồm chữ thường, số và dấu gạch ngang")
        String slug
) {

    public CreateTopicRequest {
        if (name != null) {
            name = name.trim();
        }
        if (slug != null) {
            slug = slug.trim();
        }
    }
}
