package com.ehub.dto.support;

import com.ehub.entity.support.SupportTopic;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SupportRequestInput(
        @NotBlank @Size(max = 255) String name,
        @NotBlank @Email @Size(max = 320) String email,
        @NotNull SupportTopic topic,
        @NotBlank @Size(max = 4000) String message
) {
    public SupportRequestInput {
        if (name != null) name = name.strip();
        if (email != null) email = email.strip().toLowerCase(java.util.Locale.ROOT);
        if (message != null) message = message.strip();
    }
}
