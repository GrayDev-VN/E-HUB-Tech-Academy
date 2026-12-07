package com.ehub.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.util.Locale;
import java.util.UUID;

public record CreateCourseRequest (
    @NotNull(message = "Must choice category")
    UUID categoryId,

    @NotBlank(message = "Title not blank")
    @Size(max = 255, message = "Title max 255 character")
    String title,

    @NotBlank(message = "Slug not blank")
    @Size(max = 255, message = "Slug max 255 character")
    @Pattern(regexp = "^[a-z0-9]+(-[a-z0-9]+)*$", message = "Slug about a-z, 0-9, -")
    String slug,

    @NotBlank(message = "Descripe not blank")
    String description,

    @NotBlank(message = "Syllabus not blank")
    String syllabusText,
    @Size(max = 255, message = "Title video max 255 character")
    String videoTitle
    ){
    public CreateCourseRequest {
        title = trim(title);
        slug = slug == null ? null : slug.trim().toLowerCase(Locale.ROOT);
        description = trim(description);
        syllabusText = trim(syllabusText);
        videoTitle = trim(videoTitle);
    }

    private static String trim(String value){
        return value == null ? null : value.trim();
    }
}
