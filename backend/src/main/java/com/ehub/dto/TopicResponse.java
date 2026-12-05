package com.ehub.dto;

import java.util.UUID;

public record TopicResponse(
        UUID id,
        String name,
        String slug
) {
}