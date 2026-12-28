package com.ehub.dto.community;

import java.time.Instant;
import java.util.UUID;

public record CommentResponse(
        UUID id,
        UUID courseId,
        Author author,
        UUID parentId,
        String content,
        Instant createdAt,
        Instant updatedAt,
        boolean editedByAdmin
) {
    public record Author(UUID id, String displayName, String avatarUrl, String role) {}
}
