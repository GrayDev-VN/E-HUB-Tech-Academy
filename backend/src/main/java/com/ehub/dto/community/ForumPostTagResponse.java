package com.ehub.dto.community;

import java.util.UUID;

public record ForumPostTagResponse(
        UUID postId,
        UUID tagId
) {
}