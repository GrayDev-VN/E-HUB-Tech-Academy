package com.ehub.dto;

import com.ehub.entity.CourseType;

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
        CourseVideoResponse video,                     // Thông tin video chính, không có key
        Instant createdAt
) {
}