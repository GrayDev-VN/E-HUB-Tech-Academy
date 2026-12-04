package com.ehub.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
@AllArgsConstructor
public enum ErrorCode {
    CATEGORY_NOT_FOUND(
            9999,
            "Slug not found",
            HttpStatus.NOT_FOUND
    ),
    CATEGORY_SLUG_ALREADY_EXISTS(
            2001,
            "Slug already exists",
            HttpStatus.CONFLICT
    ),
    CATEGORY_HAS_COURSE(
            2002,
            "Category has course, not delete",
            HttpStatus.CONFLICT
    ),
    VALIDATION_FAILED(
            1001,
            "Data not conbined",
            HttpStatus.BAD_REQUEST
    ),
    COURSE_NOT_FOUND(
            2101,
            "Course does not exist",
            HttpStatus.NOT_FOUND
    ),
    COURSE_SLUG_EXISTS(
            2102,
            "Course slug already exists",
            HttpStatus.CONFLICT
    ),
    COURSE_IN_USE(
            2103,
            "Course already has students or orders and cannot be deleted.",
            HttpStatus.CONFLICT
    ),
    INVALID_VIDEO_FILE(
            2201,
            "Invalid video; only .mp4 or .webm files are accepted.",
            HttpStatus.BAD_REQUEST
    ),
    MEDIA_UPLOAD_FAILED(
            2202,
            "Unable to save file; please try again.",
            HttpStatus.BAD_GATEWAY      // 502: lỗi từ dịch vụ phía sau (MinIO)
    );


    private final int code;
    private final String message;
    private final HttpStatus httpStatus;

}
