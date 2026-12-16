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
            "Dữ liệu yêu cầu không hợp lệ.",
            HttpStatus.BAD_REQUEST
    ),
    INTERNAL_ERROR(
            1002,
            "Có lỗi hệ thống, vui lòng thử lại sau.",
            HttpStatus.INTERNAL_SERVER_ERROR
    ),
    MEDIA_UPLOAD_TOO_LARGE(
            2203,
            "Tệp hoặc tổng dung lượng yêu cầu vượt giới hạn upload cho phép.",
            HttpStatus.PAYLOAD_TOO_LARGE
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
    INVALID_IMAGE_FILE(
            2204,
            "Ảnh bìa không hợp lệ; chỉ nhận .jpg, .jpeg, .png, .webp.",
            HttpStatus.BAD_REQUEST
    ),
    INVALID_ATTACHMENT_FILE(
            2205,
            "Tệp đính kèm không hợp lệ; chỉ nhận .pdf.",
            HttpStatus.BAD_REQUEST
    ),
    ATTACHMENT_NOT_FOUND(
            2206,
            "Không tìm thấy tệp đính kèm của khóa học.",
            HttpStatus.NOT_FOUND
    ),
    MEDIA_UPLOAD_FAILED(
            2202,
            "Unable to save file; please try again.",
            HttpStatus.BAD_GATEWAY      // 502: lỗi từ dịch vụ phía sau (MinIO)
    ),
    NOTIFICATION_NOT_FOUND(
            1101,
            "Thông báo không tồn tại",
            HttpStatus.NOT_FOUND
    ),
    NOTIFICATION_ACCESS_DENIED(
            1102,
            "Bạn không có quyền thao tác thông báo này",
            HttpStatus.FORBIDDEN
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
    ),
    LEARNING_ACCESS_DENIED(
            2301,
            "Bạn cần có ghi danh đang hoạt động để truy cập nội dung khóa học.",
            HttpStatus.FORBIDDEN
    ),
    COURSE_VIDEO_NOT_FOUND(
            2302,
            "Không tìm thấy video khóa học.",
            HttpStatus.NOT_FOUND
        ),
    FORUM_AUTH_REQUIRED(4501,"Vui lòng đăng nhập",HttpStatus.UNAUTHORIZED),
    FORUM_ACCESS_DENIED(4502,"Bạn không có quyền thực hiện thao tác diễn đàn này",HttpStatus.FORBIDDEN),
    FORUM_POST_NOT_FOUND(4503,"Không tìm thấy bài viết",HttpStatus.NOT_FOUND),
    FORUM_REPLY_NOT_FOUND(4504,"Không tìm thấy phản hồi",HttpStatus.NOT_FOUND),
    FORUM_TOPIC_NOT_FOUND(4505,"Không tìm thấy chuyên mục",HttpStatus.NOT_FOUND),
    FORUM_TAG_NOT_FOUND(4506,"Không tìm thấy thẻ",HttpStatus.NOT_FOUND),
    FORUM_INVALID_PARENT(4507,"Phản hồi cha phải là gốc chưa xóa trong cùng bài viết",HttpStatus.BAD_REQUEST),
    FORUM_INVALID_PAGINATION(4508,"Tham số phân trang hoặc sắp xếp không hợp lệ",HttpStatus.BAD_REQUEST),
    FORUM_TAXONOMY_CONFLICT(4509,"Slug đã tồn tại",HttpStatus.CONFLICT),
    FORUM_TAXONOMY_IN_USE(4510,"Chuyên mục hoặc thẻ đang được tham chiếu",HttpStatus.CONFLICT),
    FORUM_AUTHOR_MISSING(4511,"Không tìm thấy tác giả",HttpStatus.INTERNAL_SERVER_ERROR),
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
