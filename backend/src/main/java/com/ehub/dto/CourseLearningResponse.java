package com.ehub.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record CourseLearningResponse(
        UUID courseId,
        List<LearningVideoResponse> videos,
        UUID resumeVideoId,
        Integer resumePositionSeconds,
        long completedVideoCount,
        long totalVideoCount,
        BigDecimal progressPercent
) {
}
