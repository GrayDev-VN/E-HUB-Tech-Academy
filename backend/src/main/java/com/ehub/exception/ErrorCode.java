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
            1001,
            "Slug already exists",
            HttpStatus.CONFLICT
    );

    private final int code;
    private final String message;
    private final HttpStatus httpStatus;

}
