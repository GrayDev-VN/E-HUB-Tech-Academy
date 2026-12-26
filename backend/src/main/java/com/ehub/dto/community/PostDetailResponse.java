package com.ehub.dto.community;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PostDetailResponse(
        UUID id,
        TopicResponse topic,
        AuthorSummaryResponse author,
        String title,
        String content,
        List<TagResponse> tags,
        Instant createdAt,
        Instant updatedAt
) {
}