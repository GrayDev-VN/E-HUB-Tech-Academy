package com.ehub.dto;

import java.util.UUID;

/** Dữ liệu video nội bộ do Catalog cung cấp. */
public record CourseVideoInfo(
        UUID id,
        UUID courseId,
        String title,
        Integer position
) {
}
