package com.ehub.dto.course;

import java.util.UUID;

public record CourseVideoResponse(
        UUID id,
        String title,
        String originalName,
        String contentType,
        Long sizeBytes
) {
}