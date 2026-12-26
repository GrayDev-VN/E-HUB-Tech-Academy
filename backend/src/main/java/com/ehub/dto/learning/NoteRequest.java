package com.ehub.dto.learning;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record NoteRequest(
        @NotNull @PositiveOrZero Integer timestampSeconds,
        @NotBlank @Size(max = 2000) String content
) {
    public NoteRequest {
        if (content != null) content = content.strip();
    }
}
