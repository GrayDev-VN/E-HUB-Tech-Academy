package com.ehub.dto.learning;

import java.time.Instant;
import java.util.UUID;

public record NoteResponse(UUID id, UUID courseVideoId, Integer timestampSeconds,
                           String content, Instant createdAt, Instant updatedAt) {}
