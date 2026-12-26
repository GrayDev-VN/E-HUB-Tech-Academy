package com.ehub.dto.community;

import java.util.UUID;

public record TagResponse(
        UUID id,
        String name,
        String slug
) {
}