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
    COURSE_NOT_FOUND(404, "Không tìm thấy khóa học", HttpStatus.NOT_FOUND),
    COMMENT_NOT_FOUND(4401, "Không tìm thấy bình luận", HttpStatus.NOT_FOUND),
    INVALID_COMMENT_PARENT(4402, "Bình luận cha phải là gốc chưa xóa trong cùng khóa học", HttpStatus.BAD_REQUEST),
    INVALID_PAGINATION(4403, "page phải >= 0; size phải từ 1 đến 100", HttpStatus.BAD_REQUEST),
    COMMENT_AUTH_REQUIRED(4404, "Vui lòng đăng nhập", HttpStatus.UNAUTHORIZED),
    COMMENT_ACCESS_DENIED(4405, "Bạn không có quyền thực hiện thao tác bình luận này", HttpStatus.FORBIDDEN),
    COMMENT_CONTENT_INVALID(4406, "Nội dung bình luận phải từ 1 đến 2000 ký tự sau trim", HttpStatus.BAD_REQUEST),
    COMMENT_AUTHOR_MISSING(4407, "Không thể đọc thông tin tác giả bình luận", HttpStatus.INTERNAL_SERVER_ERROR);
    private final int code;
    private final String message;
    private final HttpStatus httpStatus;

}
