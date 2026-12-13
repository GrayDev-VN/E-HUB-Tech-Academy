package com.ehub.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateVideoCompletionRequest(
        @NotNull(message = "Trạng thái hoàn thành không được để trống")
        Boolean completed
) {
}
