package com.ehub.dto.learning;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.UUID;

public record LearningVideoResponse(
        UUID id,
        String title,
        Integer position,
        @JsonInclude(JsonInclude.Include.NON_NULL) String playbackUrl
) {
}
