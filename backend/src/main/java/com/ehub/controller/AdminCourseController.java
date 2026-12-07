package com.ehub.controller;

import com.ehub.common.ApiResponse;
import com.ehub.common.PageData;
import com.ehub.dto.AdminCourseResponse;
import com.ehub.dto.CreateCourseRequest;
import com.ehub.dto.UpdateCourseRequest;
import com.ehub.service.CourseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;                                      // Body {"deleted": true}
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/courses")
@RequiredArgsConstructor
public class AdminCourseController {

    private final CourseService courseService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<AdminCourseResponse>> create(
            @Valid @RequestPart("metadata") CreateCourseRequest metadata, // Phần "metadata": JSON → record, rồi @Valid kiểm tra
            @RequestPart("video") MultipartFile video) {                 // Phần "video": file bắt buộc (thiếu → MissingServletRequestPartException)
        AdminCourseResponse response = courseService.create(metadata, video);
        return ResponseEntity.status(HttpStatus.CREATED)                  // 201
                .body(ApiResponse.success(response));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageData<AdminCourseResponse>>> getPage(
            @RequestParam(name = "q", required = false) String keyword,  // Từ khóa tìm theo tiêu đề, không bắt buộc
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(courseService.getPage(keyword, pageable)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<AdminCourseResponse>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(courseService.getById(id)));
    }

    @PatchMapping("/{id}")                                 // Body JSON thường (không multipart)
    public ResponseEntity<ApiResponse<AdminCourseResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCourseRequest request) {
        return ResponseEntity.ok(ApiResponse.success(courseService.update(id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Map<String, Boolean>>> delete(@PathVariable UUID id) {
        courseService.delete(id);                          // Lỗi 404/409 ném từ Service
        return ResponseEntity.ok(ApiResponse.success(Map.of("deleted", true))); // 200 {"deleted": true}
    }
}