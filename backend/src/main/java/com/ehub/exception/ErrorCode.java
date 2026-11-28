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
    );
    private final int code;
    private final String message;
    private final HttpStatus httpStatus;

}
