package com.ehub.service.course;

import com.ehub.dto.course.AttachmentResponse;
import com.ehub.dto.course.CourseVideoResponse;
import com.ehub.dto.course.MediaUploadResponse;
import com.ehub.entity.course.Course;
import com.ehub.entity.course.CourseAttachment;
import com.ehub.entity.course.CourseVideo;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.mapper.course.CourseMapper;
import com.ehub.repository.course.CourseAttachmentRepository;
import com.ehub.repository.course.CourseRepository;
import com.ehub.repository.course.CourseVideoRepository;
import com.ehub.service.course.CourseMediaService;
import com.ehub.service.media.MediaFileValidator;
import com.ehub.service.media.MediaStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

@Service
@RequiredArgsConstructor
public class CourseMediaServiceImpl implements CourseMediaService {

    private static final int MAIN_VIDEO_POSITION = 0;
    private static final String MEDIA_VIDEO = "VIDEO";
    private static final String MEDIA_THUMBNAIL = "THUMBNAIL";

    private final CourseRepository courseRepository;
    private final CourseVideoRepository courseVideoRepository;
    private final CourseAttachmentRepository courseAttachmentRepository;
    private final MediaFileValidator mediaFileValidator;
    private final MediaStorageService mediaStorageService;
    private final CourseMapper courseMapper;
    private final TransactionTemplate transactionTemplate;

    @Override
    @Transactional(readOnly = true)
    public List<CourseVideoResponse> listVideos(UUID courseId) {
        ensureCourseExists(courseId);
        return courseVideoRepository.findByCourseIdOrderByPositionAsc(courseId).stream()
                .map(courseMapper::toVideoResponse)
                .toList();
    }

    @Override
    public CourseVideoResponse appendVideo(UUID courseId, MultipartFile file) {
        String extension = mediaFileValidator.validateVideo(file);
        String objectKey = CourseMediaKeys.newKey(findCourse(courseId), "video", extension);
        String name = originalName(file, "video" + extension);
        String title = name.substring(0, name.length() - extension.length()).strip();
        if (title.isBlank()) title = "Video";
        String videoTitle = title.codePoints().limit(255)
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString();
        return uploadAndSave(objectKey, file, () -> {
            Course course = lockCourse(courseId);
            int position = courseVideoRepository.findTopByCourseIdOrderByPositionDesc(courseId)
                    .map(video -> video.getPosition() + 1)
                    .orElse(MAIN_VIDEO_POSITION);
            CourseVideo video = CourseVideo.builder()
                    .course(course)
                    .title(videoTitle)
                    .objectKey(objectKey)
                    .originalName(name)
                    .contentType(file.getContentType())
                    .sizeBytes(file.getSize())
                    .position(position)
                    .build();
            return courseMapper.toVideoResponse(courseVideoRepository.saveAndFlush(video));
        });
    }

    // ===================== THAY VIDEO CHÍNH =====================
    @Override
    public MediaUploadResponse replaceVideo(UUID courseId, MultipartFile file) {
        String extension = mediaFileValidator.validateVideo(file);              // 400 INVALID_VIDEO_FILE
        String newKey = CourseMediaKeys.newKey(findCourse(courseId), "video", extension);
        String oldKey = uploadAndSave(newKey, file, () -> {
            lockCourse(courseId);
            CourseVideo video = courseVideoRepository
                    .findByCourseIdAndPosition(courseId, MAIN_VIDEO_POSITION)
                    .orElseThrow(() -> new BaseException(ErrorCode.COURSE_VIDEO_NOT_FOUND));
            String previousKey = video.getObjectKey();
            // Cập nhật CÙNG row (giữ nguyên id) để Note của learner trỏ vào video không bị mồ côi
            video.setObjectKey(newKey);
            video.setOriginalName(originalName(file, "video"));
            video.setContentType(file.getContentType());
            video.setSizeBytes(file.getSize());
            courseVideoRepository.flush();
            return previousKey;
        });

        mediaStorageService.deleteQuietly(oldKey);                               // DB đã commit → xóa file cũ
        return new MediaUploadResponse(courseId, MEDIA_VIDEO,
                originalName(file, "video"), file.getContentType(), file.getSize());
    }

    // ===================== ẢNH BÌA =====================
    @Override
    public MediaUploadResponse replaceThumbnail(UUID courseId, MultipartFile file) {
        String extension = mediaFileValidator.validateImage(file);              // 400 INVALID_IMAGE_FILE
        String newKey = CourseMediaKeys.newKey(findCourse(courseId), "thumbnail", extension);
        String oldKey = uploadAndSave(newKey, file, () -> {
            Course course = lockCourse(courseId);
            String previousKey = course.getThumbnailObjectKey();                 // Có thể null (chưa có ảnh)
            course.setThumbnailObjectKey(newKey);
            courseRepository.flush();
            return previousKey;
        });

        if (oldKey != null) {
            mediaStorageService.deleteQuietly(oldKey);
        }
        return new MediaUploadResponse(courseId, MEDIA_THUMBNAIL,
                originalName(file, "thumbnail"), file.getContentType(), file.getSize());
    }

    // ===================== THÊM PDF =====================
    @Override
    @Transactional(readOnly = true)
    public List<AttachmentResponse> listAttachments(UUID courseId) {
        ensureCourseExists(courseId);
        return courseAttachmentRepository.findByCourseIdOrderByCreatedAtAscIdAsc(courseId).stream()
                .map(courseMapper::toAttachmentResponse)
                .toList();
    }

    @Override
    public AttachmentResponse addAttachment(UUID courseId, MultipartFile file) {
        String extension = mediaFileValidator.validatePdf(file);                // 400 INVALID_ATTACHMENT_FILE
        String newKey = CourseMediaKeys.newKey(findCourse(courseId), "attachments", extension);
        return uploadAndSave(newKey, file, () -> {
            CourseAttachment attachment = CourseAttachment.builder()
                    .course(lockCourse(courseId))
                    .objectKey(newKey)
                    .originalName(originalName(file, "attachment.pdf"))
                    .contentType(file.getContentType())
                    .sizeBytes(file.getSize())
                    .build();
            return courseMapper.toAttachmentResponse(courseAttachmentRepository.saveAndFlush(attachment));
        });
    }

    // ===================== XÓA PDF =====================
    @Transactional
    @Override
    public void deleteAttachment(UUID courseId, UUID attachmentId) {
        courseRepository.lockById(courseId)
                .orElseThrow(() -> new BaseException(ErrorCode.ATTACHMENT_NOT_FOUND));
        CourseAttachment attachment = courseAttachmentRepository
                .findByIdAndCourseId(attachmentId, courseId)                     // Sai course cũng coi là không có
                .orElseThrow(() -> new BaseException(ErrorCode.ATTACHMENT_NOT_FOUND)); // 404
        String objectKey = attachment.getObjectKey();
        courseAttachmentRepository.delete(attachment);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {                                          // Chỉ xóa file khi DB đã xóa row
                mediaStorageService.deleteQuietly(objectKey);
            }
        });
    }

    // ===================== HÀM PHỤ =====================
    // Upload bên ngoài transaction để không giữ khóa khi truyền file.
    private <T> T uploadAndSave(String newKey, MultipartFile file, Supplier<T> dbWork) {
        try {
            mediaStorageService.upload(newKey, file);
            return transactionTemplate.execute(status -> dbWork.get());
        } catch (RuntimeException e) {
            mediaStorageService.deleteQuietly(newKey);
            throw e;
        }
    }

    private void ensureCourseExists(UUID courseId) {
        if (!courseRepository.existsById(courseId)) {
            throw new BaseException(ErrorCode.COURSE_NOT_FOUND);
        }
    }

    private Course findCourse(UUID courseId) {
        return courseRepository.findById(courseId)
                .orElseThrow(() -> new BaseException(ErrorCode.COURSE_NOT_FOUND));
    }

    private Course lockCourse(UUID courseId) {
        return courseRepository.lockById(courseId)
                .orElseThrow(() -> new BaseException(ErrorCode.COURSE_NOT_FOUND));
    }

    private String originalName(MultipartFile file, String fallback) {
        return file.getOriginalFilename() != null && !file.getOriginalFilename().isBlank()
                ? file.getOriginalFilename() : fallback;
    }
}
