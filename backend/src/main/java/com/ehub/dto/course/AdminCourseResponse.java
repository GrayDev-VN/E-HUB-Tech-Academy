package com.ehub.dto.course;

import com.ehub.entity.course.CourseType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record AdminCourseResponse(
    UUID id,
    UUID categoryId,
    String categoryName,
    String title,
    String slug,
    String description,
    String syllabusText,
    CourseType type,                                   // Luôn "FREE" hiện tại
    BigDecimal price,
    String currency,
        String coverUrl,
    CourseVideoResponse video,                         // Video chính, không có key
    Instant createdAt,
    Instant updatedAt
) {
}
