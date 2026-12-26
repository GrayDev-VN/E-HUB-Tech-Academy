package com.ehub.dto.course;

import java.util.UUID;

// Kết quả thay video chính / ảnh bìa. Không có objectKey.
public record MediaUploadResponse(
        UUID courseId,
        String mediaType,          // "VIDEO" hoặc "THUMBNAIL"
        String originalName,
        String contentType,
        Long sizeBytes
) {
}