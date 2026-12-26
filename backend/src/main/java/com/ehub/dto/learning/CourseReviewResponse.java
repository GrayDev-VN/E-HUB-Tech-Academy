package com.ehub.dto.learning;

import java.time.Instant;
import java.util.UUID;

public record CourseReviewResponse(UUID id, UUID courseId, Integer rating, String content,
                                   Instant createdAt, Instant updatedAt) {}
