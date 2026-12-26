package com.ehub.dto.course;

import java.time.Instant;
import java.util.UUID;

// Thông tin 1 file PDF đính kèm. Không có objectKey.
public record AttachmentResponse(
        UUID id,
        UUID courseId,
        String originalName,
        String contentType,
        Long sizeBytes,
        Instant createdAt
) {
}