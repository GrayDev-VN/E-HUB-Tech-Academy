package com.ehub.dto.learning;

import java.util.List;
import java.util.UUID;

public record CourseLearningResponse(
        UUID courseId,
        List<LearningVideoResponse> videos
) {
}
