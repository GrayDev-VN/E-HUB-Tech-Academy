package com.ehub.dto.settings;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateAppSettingsRequest(
        @NotNull Boolean welcomeEmail,
        @NotNull @Min(15) @Max(60) Integer passwordResetMinutes) {

    @JsonAnySetter
    public void rejectUnknownSetting(String key, Object value) {
        throw new IllegalArgumentException("Unknown application setting");
    }
}
