package com.ehub.dto.course;

import java.util.UUID;

/** Dữ liệu video nội bộ do Catalog cung cấp. */
public record CourseVideoInfo(
        UUID id,
        UUID courseId,
        String title,
        Integer position,
        String objectKey
) {
}
