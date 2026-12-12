package com.ehub.exception;

import com.ehub.common.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@Slf4j
@RestControllerAdvice // Đánh dấu đây là nơi xử lý exception dùng chung cho các Controller. Với cấu hình mặc định này, các phương thức handler trả dữ liệu vào response body.
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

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

    // Spring chuyển lỗi @Valid, JSON/UUID sai, thiếu part và quá dung lượng qua đây.
    // Giữ HTTP status/headers do Spring chọn, chỉ thống nhất body thành ApiResponse.
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception exception,
            Object body,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request
    ) {
        ErrorCode errorCode = status.value() == 413
                ? ErrorCode.MEDIA_UPLOAD_TOO_LARGE
                : status.is5xxServerError() ? ErrorCode.INTERNAL_ERROR : ErrorCode.VALIDATION_FAILED;
        return super.handleExceptionInternal(exception,
                ApiResponse.error(errorCode.getCode(), errorCode.getMessage()),
                headers, status, request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpectedException(Exception exception) {
        log.error("Lỗi ngoài dự kiến khi xử lý request", exception);
        ErrorCode errorCode = ErrorCode.INTERNAL_ERROR;
        return ResponseEntity.status(errorCode.getHttpStatus())
                .body(ApiResponse.error(errorCode.getCode(), errorCode.getMessage()));
    }
}
