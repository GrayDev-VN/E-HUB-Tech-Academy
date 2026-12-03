package com.ehub.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
@AllArgsConstructor
public enum ErrorCode {
    CATEGORY_NOT_FOUND(
            9999,
            "Danh mục không tồn tại",
            HttpStatus.NOT_FOUND
    ),
    COURSE_NOT_FOUND(
            404,
            "Không tìm thấy khóa học",
            HttpStatus.NOT_FOUND
    ),
    LEARNER_ACCESS_DENIED(
            403,
            "Tài khoản không có quyền ghi danh",
            HttpStatus.FORBIDDEN
    ),
    FREE_ENROLLMENT_NOT_ALLOWED(
            409,
            "Không thể ghi danh miễn phí khóa học này",
            HttpStatus.CONFLICT
    );
    private final int code;
    private final String message;
    private final HttpStatus httpStatus;

}
