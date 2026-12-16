package com.ehub.dto;

import com.ehub.entity.CourseType;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.util.UUID;

public record CourseSearchRequest( // Gom các query param của GET /api/v1/courses. Tham số nào không gửi thì là null (không lọc).
        String q,
        UUID categoryId,
        CourseType priceType,
        @PositiveOrZero(message = "minPrice must be >= 0")
        BigDecimal minPrice,
        @PositiveOrZero(message = "maxPrice must be >= 0")
        BigDecimal maxPrice
) {
    public CourseSearchRequest {
        q = (q == null || q.isBlank()) ? null : q.trim();
    }
}