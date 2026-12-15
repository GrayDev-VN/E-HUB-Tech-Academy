package com.ehub.service;

import com.ehub.dto.AttachmentResponse;
import com.ehub.dto.MediaUploadResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

public interface CourseMediaService {   // Thay video chính, đặt ảnh bìa, thêm/xóa PDF đính kèm cho course đã tồn tại.

    MediaUploadResponse replaceVideo(UUID courseId, MultipartFile file);

    MediaUploadResponse replaceThumbnail(UUID courseId, MultipartFile file);

    AttachmentResponse addAttachment(UUID courseId, MultipartFile file);

    void deleteAttachment(UUID courseId, UUID attachmentId);
}