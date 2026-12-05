package com.ehub.dto;

import java.util.UUID;

public record TagResponse(
        UUID id,
        String name,
        String slug
) {
}