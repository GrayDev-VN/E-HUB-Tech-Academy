package com.ehub.dto.course;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.util.Locale;
import java.util.UUID;
import java.math.BigDecimal;
import com.ehub.entity.course.CourseType;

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

    @NotBlank(message = "Vui lòng nhập mô tả khóa học")
    String description,

    @NotBlank(message = "Syllabus not blank")
    String syllabusText,
    @NotBlank(message = "Vui lòng nhập tên video đầu tiên")
    @Size(max = 255, message = "Title video max 255 character")
    String videoTitle,
    CourseType type,
    BigDecimal price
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
