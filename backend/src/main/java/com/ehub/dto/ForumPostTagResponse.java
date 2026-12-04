package com.ehub.dto;

import java.util.UUID;

public record ForumPostTagResponse(
        UUID postId,
        UUID tagId
) {
}