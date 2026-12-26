package com.ehub.dto.learning;

import java.util.UUID;

public record LearningVideoResponse(
        UUID id,
        String title,
        Integer position,
        String playbackUrl
) {
}
