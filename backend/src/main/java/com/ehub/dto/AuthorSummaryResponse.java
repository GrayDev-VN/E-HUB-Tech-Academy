package com.ehub.dto;

import java.util.UUID;

public record AuthorSummaryResponse(
        UUID id,
        String displayName,
        String avatarUrl
) {
}