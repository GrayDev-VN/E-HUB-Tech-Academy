package com.ehub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateTopicRequest(

        @NotBlank(message = "Tên chuyên mục không được để trống")
        @Size(max = 255, message = "Tên chuyên mục tối đa 255 ký tự")
        String name,

        @NotBlank(message = "Slug chuyên mục không được để trống")
        @Size(max = 255, message = "Slug chuyên mục tối đa 255 ký tự")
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