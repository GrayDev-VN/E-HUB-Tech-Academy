package com.ehub.dto.community;

import java.util.UUID;

public record AuthorSummaryResponse(
        UUID id,
        String displayName,
        String avatarUrl
) {
}