package com.ehub.exception;

import com.ehub.common.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice // Đánh dấu đây là nơi xử lý exception dùng chung cho các Controller. Với cấu hình mặc định này, các phương thức handler trả dữ liệu vào response body.
public class GlobalExceptionHandler {

    @ExceptionHandler(BaseException.class) // bắt baseException được ném ra trong lúc xử lý request
    public ResponseEntity<ApiResponse<Void>> handleBaseException(
            BaseException exception
    ) {
        ErrorCode errorCode = exception.getErrorCode();

        ApiResponse<Void> response = ApiResponse.error(
                errorCode.getCode(),
                errorCode.getMessage()
        );

        return ResponseEntity
                .status(errorCode.getHttpStatus())
                .body(response);
    }

    
}
