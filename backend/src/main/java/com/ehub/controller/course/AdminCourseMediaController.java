package com.ehub.controller.course;

import com.ehub.common.ApiResponse;
import com.ehub.dto.course.AttachmentResponse;
import com.ehub.dto.course.CourseVideoResponse;
import com.ehub.dto.course.MediaUploadResponse;
import com.ehub.service.course.CourseMediaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.UUID;

// Quản lý media của course (ADMIN). Cùng tiền tố với AdminCourseController nhưng tách lớp
// để không đổi constructor của AdminCourseController (test của Leader đang khởi tạo lớp đó trực tiếp).
@RestController
@RequestMapping("/api/v1/admin/courses/{id}")
@RequiredArgsConstructor
public class AdminCourseMediaController {

    private final CourseMediaService courseMediaService;

    @GetMapping("/videos")
    public ApiResponse<List<CourseVideoResponse>> listVideos(@PathVariable UUID id) {
        return ApiResponse.success(courseMediaService.listVideos(id));
    }

    @PostMapping(value = "/videos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<CourseVideoResponse>> appendVideo(
            @PathVariable UUID id, @RequestPart("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(courseMediaService.appendVideo(id, file)));
    }

    @PostMapping(value = "/video", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<MediaUploadResponse>> replaceVideo(
            @PathVariable UUID id,
            @RequestPart("file") MultipartFile file) {                   // Tên part là "file" (khác "video" lúc tạo course)
        return ResponseEntity.ok(ApiResponse.success(courseMediaService.replaceVideo(id, file)));
    }

    @PostMapping(value = "/thumbnail", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<MediaUploadResponse>> replaceThumbnail(
            @PathVariable UUID id,
            @RequestPart("file") MultipartFile file) {
        return ResponseEntity.ok(ApiResponse.success(courseMediaService.replaceThumbnail(id, file)));
    }

    @GetMapping("/attachments")
    public ApiResponse<List<AttachmentResponse>> listAttachments(@PathVariable UUID id) {
        return ApiResponse.success(courseMediaService.listAttachments(id));
    }

    @PostMapping(value = "/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<AttachmentResponse>> addAttachment(
            @PathVariable UUID id,
            @RequestPart("file") MultipartFile file) {
        return ResponseEntity.ok(ApiResponse.success(courseMediaService.addAttachment(id, file))); // Contract ghi 200
    }

    @DeleteMapping("/attachments/{attachmentId}")
    public ResponseEntity<ApiResponse<Map<String, Boolean>>> deleteAttachment(
            @PathVariable UUID id,
            @PathVariable UUID attachmentId) {
        courseMediaService.deleteAttachment(id, attachmentId);
        return ResponseEntity.ok(ApiResponse.success(Map.of("deleted", true)));
    }
}
