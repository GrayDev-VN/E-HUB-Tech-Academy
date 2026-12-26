package com.ehub.dto.community;

import java.util.UUID;

public record TopicResponse(
        UUID id,
        String name,
        String slug
) {
}