package com.ehub.dto.community;

import java.time.Instant;
import java.util.UUID;

public record ReplyResponse(
        UUID id,
        UUID postId,
        AuthorSummaryResponse author,
        UUID parentId,
        String content,
        Instant createdAt,
        Instant updatedAt
) {
}