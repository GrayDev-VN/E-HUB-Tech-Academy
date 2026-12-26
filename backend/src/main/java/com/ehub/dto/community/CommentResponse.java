package com.ehub.dto.community;

import java.time.Instant;
import java.util.UUID;

public record CommentResponse(
        UUID id,
        UUID courseId,
        AuthorSummaryResponse author,
        UUID parentId,
        String content,
        Instant createdAt,
        Instant updatedAt
) {
}