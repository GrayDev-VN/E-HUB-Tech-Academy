package com.ehub.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record VideoProgressResponse(
        UUID courseId,
        UUID courseVideoId,
        Integer lastPositionSeconds,
        boolean completed,
        Instant updatedAt,
        long completedVideoCount,
        long totalVideoCount,
        BigDecimal progressPercent
) {
}
