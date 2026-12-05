package com.ehub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateTagRequest(

        @NotBlank(message = "Tên thẻ không được để trống")
        @Size(max = 255, message = "Tên thẻ tối đa 255 ký tự")
        String name,

        @NotBlank(message = "Slug thẻ không được để trống")
        @Size(max = 255, message = "Slug thẻ tối đa 255 ký tự")
        String slug
) {

    public CreateTagRequest {
        if (name != null) {
            name = name.trim();
        }
        if (slug != null) {
            slug = slug.trim();
        }
    }
}