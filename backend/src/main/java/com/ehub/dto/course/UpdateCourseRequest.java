package com.ehub.dto.course;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Locale;
import java.util.UUID;
import java.math.BigDecimal;
import com.ehub.entity.course.CourseType;

public record UpdateCourseRequest (
        UUID categoryId,

        @Size(min = 1, max = 255, message = "Title must 1 -> 255 character")
        String title,

        @Size(min = 1, max = 255, message = "Slug mus 1 -> 255 character")
        @Pattern(regexp = "^[a-z0-9]+(-[a-z0-9]+)*$", message = "Slug about a-z, 0-9,-")
        String slug,

        @Size(min = 1, message = "Description not blank")
        String description,

        @Size(min = 1, message = "Syllabus not blank")
        String syllabusText,
        CourseType type,
        BigDecimal price
){
    public UpdateCourseRequest{
        title = trim(title);
        slug = slug == null ? null :slug.trim().toLowerCase(Locale.ROOT);
        description = trim(description);
        syllabusText = trim(syllabusText);
    }

    private static String trim(String value){
        return value == null ? null : value.trim();
    }
}
