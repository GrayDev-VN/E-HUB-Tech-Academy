package com.ehub.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record UpdatePlaybackProgressRequest(
        @NotNull(message = "Vị trí xem không được để trống")
        @PositiveOrZero(message = "Vị trí xem không được là số âm")
        Integer lastPositionSeconds
) {
}
