package com.ehub.dto.learning;

import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record UpdateNoteRequest(
        @PositiveOrZero Integer timestampSeconds,
        @Size(max = 2000) String content
) {
    public UpdateNoteRequest {
        if (content != null) content = content.strip();
    }
}
