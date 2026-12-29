package com.ehub.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
@AllArgsConstructor
public enum ErrorCode {
    COURSE_COVER_TOO_LARGE(2210, "Ảnh bìa tối đa 7 MB.", HttpStatus.PAYLOAD_TOO_LARGE),
    COURSE_COVER_UNAVAILABLE(2211, "Chưa tải được ảnh bìa.", HttpStatus.BAD_GATEWAY),
    INVALID_PASSWORD_RESET(1295, "Liên kết đặt lại mật khẩu không hợp lệ hoặc đã hết hạn.", HttpStatus.BAD_REQUEST),
    PASSWORD_RESET_BUSY(1296, "Hệ thống đang bận, vui lòng thử lại sau.", HttpStatus.SERVICE_UNAVAILABLE),
    EMAIL_VERIFICATION_REQUIRED(1291, "Hãy xác thực email trước khi đăng nhập.", HttpStatus.FORBIDDEN),
    INVALID_EMAIL_VERIFICATION(1292, "Liên kết xác thực không hợp lệ hoặc đã hết hạn.", HttpStatus.BAD_REQUEST),
    EMAIL_SERVICE_UNAVAILABLE(1293, "Chưa gửi được email. Vui lòng thử lại sau.", HttpStatus.SERVICE_UNAVAILABLE),
    EMAIL_VERIFICATION_RECENTLY_SENT(1294, "Email xác thực vừa được gửi. Hãy kiểm tra hộp thư hoặc thử lại sau một phút.", HttpStatus.TOO_MANY_REQUESTS),
    MEDIA_PLAYBACK_UNAVAILABLE(2303, "Chưa lấy được URL phát video.", HttpStatus.BAD_GATEWAY),
    AUTH_REQUIRED(1201, "Phiên đăng nhập không hợp lệ hoặc đã hết hạn.", HttpStatus.UNAUTHORIZED),
    AUTH_FORBIDDEN(1202, "Bạn không có quyền thực hiện thao tác này.", HttpStatus.FORBIDDEN),
    CURRENT_PASSWORD_INCORRECT(1290, "Mật khẩu hiện tại chưa đúng.", HttpStatus.BAD_REQUEST),
    INVALID_CREDENTIALS(1203, "Email hoặc mật khẩu không hợp lệ.", HttpStatus.UNAUTHORIZED),
    EMAIL_ALREADY_EXISTS(1204, "Email đã được đăng ký.", HttpStatus.CONFLICT),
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
    INVALID_AVATAR_FILE(
            2207,
            "Ảnh đại diện không hợp lệ; chỉ nhận .jpg, .jpeg, .png.",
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
    COMMENT_NOT_FOUND(4401, "Không tìm thấy bình luận", HttpStatus.NOT_FOUND),
    INVALID_COMMENT_PARENT(4402, "Bình luận cha phải là gốc chưa xóa trong cùng khóa học", HttpStatus.BAD_REQUEST),
    INVALID_PAGINATION(4403, "page phải >= 0; size phải từ 1 đến 100", HttpStatus.BAD_REQUEST),
    COMMENT_AUTH_REQUIRED(4404, "Vui lòng đăng nhập", HttpStatus.UNAUTHORIZED),
    COMMENT_ACCESS_DENIED(4405, "Bạn không có quyền thực hiện thao tác bình luận này", HttpStatus.FORBIDDEN),
    COMMENT_CONTENT_INVALID(4406, "Nội dung bình luận phải từ 1 đến 2000 ký tự sau trim", HttpStatus.BAD_REQUEST),
    COMMENT_AUTHOR_MISSING(4407, "Không thể đọc thông tin tác giả bình luận", HttpStatus.INTERNAL_SERVER_ERROR),
    FORUM_POST_NOT_FOUND(4501, "Không tìm thấy bài viết", HttpStatus.NOT_FOUND),
    FORUM_REPLY_NOT_FOUND(4502, "Không tìm thấy câu trả lời", HttpStatus.NOT_FOUND),
    FORUM_TOPIC_NOT_FOUND(4503, "Không tìm thấy chuyên mục", HttpStatus.NOT_FOUND),
    FORUM_ACCESS_DENIED(4504, "Bạn không có quyền thực hiện thao tác này", HttpStatus.FORBIDDEN),
    FORUM_CONTENT_INVALID(4505, "Nội dung diễn đàn không hợp lệ", HttpStatus.BAD_REQUEST),
    FORUM_TAG_NOT_FOUND(4506, "Không tìm thấy thẻ", HttpStatus.NOT_FOUND),
    FORUM_SLUG_EXISTS(4507, "Slug diễn đàn đã tồn tại", HttpStatus.CONFLICT),
    FORUM_TOPIC_IN_USE(4508, "Chuyên mục đang được bài viết sử dụng", HttpStatus.CONFLICT),
    FORUM_TAG_IN_USE(4509, "Thẻ đang được bài viết sử dụng", HttpStatus.CONFLICT),
    FORUM_SORT_INVALID(4510, "sort phải là newest hoặc oldest", HttpStatus.BAD_REQUEST),
    DASHBOARD_PERIOD_INVALID(4601, "Khoảng thời gian thống kê không hợp lệ", HttpStatus.BAD_REQUEST),
    USER_NOT_FOUND(1301, "Không tìm thấy tài khoản", HttpStatus.NOT_FOUND),
    LAST_ACTIVE_ADMIN(1302, "Không thể khóa quản trị viên đang hoạt động cuối cùng", HttpStatus.CONFLICT),
    SUPPORT_REQUEST_NOT_FOUND(1401, "Không tìm thấy yêu cầu hỗ trợ", HttpStatus.NOT_FOUND),
    APP_SETTING_INVALID(1402, "Khóa hoặc giá trị cấu hình không hợp lệ", HttpStatus.BAD_REQUEST),
    SUPPORT_EMAIL_CONFLICT(1403, "Trạng thái email đã thay đổi. Vui lòng tải lại yêu cầu.", HttpStatus.CONFLICT),
    NOTE_NOT_FOUND(4701, "Không tìm thấy ghi chú", HttpStatus.NOT_FOUND),
    REVIEW_NOT_FOUND(4702, "Chưa có đánh giá của học viên", HttpStatus.NOT_FOUND),
    PENDING_COURSE_ORDER(4811, "Khóa học đã có trong đơn chờ thanh toán. Hãy mở lại đơn trong lịch sử.", HttpStatus.CONFLICT),
    PAYMENT_CHECK_REQUIRED(4812, "Chưa xác nhận được giao dịch. Hãy kiểm tra lại trạng thái trước khi thử tiếp.", HttpStatus.CONFLICT),
    ORDER_NOT_FOUND(4801, "Không tìm thấy đơn hàng", HttpStatus.NOT_FOUND),
    ORDER_ACCESS_DENIED(4802, "Bạn không có quyền xem đơn hàng này", HttpStatus.FORBIDDEN),
    ORDER_STATE_INVALID(4803, "Trạng thái đơn hàng không cho phép thao tác này", HttpStatus.CONFLICT),
    PAYMENT_CONFIGURATION_INVALID(4804, "PayOS chưa được cấu hình", HttpStatus.SERVICE_UNAVAILABLE),
    PAYMENT_CALLBACK_INVALID(4805, "Webhook thanh toán không hợp lệ", HttpStatus.BAD_REQUEST),
    REFUND_NOT_FOUND(4806, "Không tìm thấy yêu cầu hoàn tiền", HttpStatus.NOT_FOUND),
    REFUND_NOT_ALLOWED(4807, "Không thể tạo yêu cầu hoàn tiền cho khóa học này", HttpStatus.CONFLICT),
    COURSE_ALREADY_OWNED(4808, "Bạn đã có quyền truy cập khóa học này", HttpStatus.CONFLICT),
    PAID_COURSE_PRICE_INVALID(4809, "Khóa học trả phí cần có giá lớn hơn 0", HttpStatus.BAD_REQUEST),
    CART_COURSE_NOT_PURCHASABLE(4810, "Chỉ khóa học trả phí có thể thêm vào giỏ hàng", HttpStatus.BAD_REQUEST);
    private final int code;
    private final String message;
    private final HttpStatus httpStatus;

}
