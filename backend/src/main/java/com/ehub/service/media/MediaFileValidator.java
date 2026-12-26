package com.ehub.service.media;

import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

// Kiểm tra file upload theo loại (video / ảnh / PDF). Dùng chung cho tạo course (EH-005) và EH-018.
// Trả về đuôi file chuẩn (".mp4", ".png", ".pdf"...) để ghép vào object key.
@Component
public class MediaFileValidator {
    private static final long MAX_COVER_BYTES = 7L * 1024 * 1024;
    private static final Map<String, Set<String>> VIDEO_TYPES = Map.of(        // content-type → các đuôi hợp lệ
            "video/mp4", Set.of(".mp4"),
            "video/webm", Set.of(".webm"));
    private static final Map<String, Set<String>> IMAGE_TYPES = Map.of(
            "image/jpeg", Set.of(".jpg", ".jpeg"),
            "image/png", Set.of(".png"),
            "image/webp", Set.of(".webp"));
    private static final Map<String, Set<String>> AVATAR_IMAGE_TYPES = Map.of(
            "image/jpeg", Set.of(".jpg", ".jpeg"),
            "image/png", Set.of(".png"));
    private static final Map<String, Set<String>> PDF_TYPES = Map.of(
            "application/pdf", Set.of(".pdf"));

    public String validateVideo(MultipartFile file) {
        return validate(file, VIDEO_TYPES, ErrorCode.INVALID_VIDEO_FILE);
    }

    public String validateImage(MultipartFile file) {
        String extension = validate(file, IMAGE_TYPES, ErrorCode.INVALID_IMAGE_FILE);
        if (file.getSize() > MAX_COVER_BYTES) throw new BaseException(ErrorCode.COURSE_COVER_TOO_LARGE);
        return extension;
    }

    public String validateAvatarImage(MultipartFile file) {
        return validate(file, AVATAR_IMAGE_TYPES, ErrorCode.INVALID_AVATAR_FILE);
    }

    public String validatePdf(MultipartFile file) {
        return validate(file, PDF_TYPES, ErrorCode.INVALID_ATTACHMENT_FILE);
    }

    private String validate(MultipartFile file, Map<String, Set<String>> allowed, ErrorCode error) {
        if (file == null || file.isEmpty()) {                                    // Không gửi hoặc 0 byte
            throw new BaseException(error);
        }
        Set<String> extensions = file.getContentType() == null
                ? null : allowed.get(file.getContentType().toLowerCase(Locale.ROOT));
        String fileName = file.getOriginalFilename() == null
                ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (extensions == null) {                                                // Loại file không cho phép
            throw new BaseException(error);
        }
        return extensions.stream()
                .filter(fileName::endsWith)                                      // Đuôi file phải khớp loại file
                .findFirst()
                .orElseThrow(() -> new BaseException(error));
    }
}
