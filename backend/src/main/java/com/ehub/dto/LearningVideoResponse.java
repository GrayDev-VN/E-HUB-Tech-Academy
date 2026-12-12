package com.ehub.dto;

import java.util.UUID;

public record LearningVideoResponse(
        UUID id,
        String title,
        Integer position,
        String playbackUrl,
        Integer lastPositionSeconds,
        boolean completed
) {
}
