package com.ehub.service.course;

import com.ehub.dto.course.AttachmentResponse;
import com.ehub.dto.course.CourseVideoResponse;
import com.ehub.dto.course.MediaUploadResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

public interface CourseMediaService {   // Thay video chính, đặt ảnh bìa, thêm/xóa PDF đính kèm cho course đã tồn tại.

    MediaUploadResponse replaceVideo(UUID courseId, MultipartFile file);

    List<CourseVideoResponse> listVideos(UUID courseId);

    CourseVideoResponse appendVideo(UUID courseId, MultipartFile file);

    MediaUploadResponse replaceThumbnail(UUID courseId, MultipartFile file);

    List<AttachmentResponse> listAttachments(UUID courseId);

    AttachmentResponse addAttachment(UUID courseId, MultipartFile file);

    void deleteAttachment(UUID courseId, UUID attachmentId);
}
