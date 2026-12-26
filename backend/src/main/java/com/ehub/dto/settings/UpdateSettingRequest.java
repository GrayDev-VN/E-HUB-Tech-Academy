package com.ehub.dto.settings;

import jakarta.validation.constraints.NotBlank;

public record UpdateSettingRequest(@NotBlank String value) {
    public UpdateSettingRequest {
        value = value == null ? null : value.strip();
    }
}
