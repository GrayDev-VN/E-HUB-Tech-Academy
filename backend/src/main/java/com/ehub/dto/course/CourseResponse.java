package com.ehub.dto.course;

import com.ehub.entity.course.CourseType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;


public record CourseResponse(
        UUID id,
        UUID categoryId,
        String categoryName,
        String title,
        String slug,
        String description,
        String syllabusText,
        CourseType type,
        BigDecimal price,
        String currency,
        String coverUrl,
        CourseVideoResponse video,                     // Thông tin video chính, không có key
        Instant createdAt
) {
}
