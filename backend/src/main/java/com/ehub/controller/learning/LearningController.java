package com.ehub.controller.learning;

import com.ehub.common.ApiResponse;
import com.ehub.common.PageData;
import com.ehub.dto.learning.CourseLearningResponse;
import com.ehub.dto.learning.CourseReviewRequest;
import com.ehub.dto.learning.CourseReviewResponse;
import com.ehub.dto.learning.NoteRequest;
import com.ehub.dto.learning.NoteResponse;
import com.ehub.dto.learning.MediaAccessResponse;
import com.ehub.dto.learning.UpdateNoteRequest;
import com.ehub.service.learning.CourseReviewQueryService;
import com.ehub.service.learning.LearningService;
import com.ehub.service.learning.PrivateLearningDataService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class LearningController {

    private final LearningService learningService;
    private final PrivateLearningDataService privateLearningData;
    private final CourseReviewQueryService courseReviewQueryService;

    @GetMapping("/courses/{courseId}/learning")
    public ResponseEntity<ApiResponse<CourseLearningResponse>> getCourseLearning(
            @PathVariable UUID courseId,
            @RequestParam(defaultValue = "true") boolean includePlaybackUrls
    ) {
        return ResponseEntity.ok(
                ApiResponse.success(learningService.getCourseLearning(courseId, includePlaybackUrls))
        );
    }

    @GetMapping("/me/courses/{courseId}")
    public ApiResponse<CourseLearningResponse> getMyCourse(@PathVariable UUID courseId) {
        return ApiResponse.success(learningService.getCourseLearning(courseId, true));
    }

    @GetMapping("/courses/{courseId}/video-access")
    public ApiResponse<MediaAccessResponse> getVideoAccess(
            @PathVariable UUID courseId, @RequestParam(required = false) UUID courseVideoId) {
        return ApiResponse.success(learningService.getVideoAccess(courseId, courseVideoId));
    }

    @GetMapping("/courses/{courseId}/attachments/{attachmentId}/access")
    public ApiResponse<MediaAccessResponse> getAttachmentAccess(
            @PathVariable UUID courseId, @PathVariable UUID attachmentId) {
        return ApiResponse.success(privateLearningData.getAttachmentAccess(courseId, attachmentId));
    }

    @GetMapping("/courses/{courseId}/reviews")
    public ApiResponse<PageData<CourseReviewResponse>> listCourseReviews(
            @PathVariable UUID courseId,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ApiResponse.success(courseReviewQueryService.getCourseReviews(courseId, pageable));
    }

    @GetMapping("/courses/{courseId}/notes")
    public ApiResponse<PageData<NoteResponse>> listCourseNotes(
            @PathVariable UUID courseId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) UUID courseVideoId) {
        return ApiResponse.success(privateLearningData.listCourseNotes(courseId, courseVideoId, page, size));
    }

    @PostMapping("/courses/{courseId}/notes")
    public ApiResponse<NoteResponse> createCourseNote(
            @PathVariable UUID courseId,
            @RequestParam(required = false) UUID courseVideoId,
            @Valid @RequestBody NoteRequest request) {
        return ApiResponse.success(privateLearningData.createCourseNote(courseId, courseVideoId, request));
    }

    @PatchMapping("/courses/{courseId}/notes/{noteId}")
    public ApiResponse<NoteResponse> updateCourseNote(
            @PathVariable UUID courseId, @PathVariable UUID noteId,
            @Valid @RequestBody UpdateNoteRequest request) {
        return ApiResponse.success(privateLearningData.updateCourseNote(courseId, noteId, request));
    }

    @DeleteMapping("/courses/{courseId}/notes/{noteId}")
    public ApiResponse<java.util.Map<String, Boolean>> deleteCourseNote(
            @PathVariable UUID courseId, @PathVariable UUID noteId) {
        privateLearningData.deleteCourseNote(courseId, noteId);
        return ApiResponse.success(java.util.Map.of("deleted", true));
    }

    @GetMapping("/me/course-videos/{courseVideoId}/notes")
    public ResponseEntity<ApiResponse<java.util.List<NoteResponse>>> listNotes(
            @PathVariable UUID courseVideoId) {
        return ResponseEntity.ok(ApiResponse.success(privateLearningData.listNotes(courseVideoId)));
    }

    @PostMapping("/me/course-videos/{courseVideoId}/notes")
    public ResponseEntity<ApiResponse<NoteResponse>> createNote(
            @PathVariable UUID courseVideoId, @Valid @RequestBody NoteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(privateLearningData.createNote(courseVideoId, request)));
    }

    @PatchMapping("/me/course-videos/{courseVideoId}/notes/{noteId}")
    public ResponseEntity<ApiResponse<NoteResponse>> updateNote(
            @PathVariable UUID courseVideoId, @PathVariable UUID noteId,
            @Valid @RequestBody NoteRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                privateLearningData.updateNote(courseVideoId, noteId, request)));
    }

    @DeleteMapping("/me/course-videos/{courseVideoId}/notes/{noteId}")
    public ResponseEntity<ApiResponse<java.util.Map<String, Boolean>>> deleteNote(
            @PathVariable UUID courseVideoId, @PathVariable UUID noteId) {
        privateLearningData.deleteNote(courseVideoId, noteId);
        return ResponseEntity.ok(ApiResponse.success(java.util.Map.of("deleted", true)));
    }

    @GetMapping("/me/courses/{courseId}/review")
    public ResponseEntity<ApiResponse<CourseReviewResponse>> getReview(@PathVariable UUID courseId) {
        return ResponseEntity.ok(ApiResponse.success(privateLearningData.getReview(courseId)));
    }

    @PutMapping("/me/courses/{courseId}/review")
    public ResponseEntity<ApiResponse<CourseReviewResponse>> saveReview(
            @PathVariable UUID courseId, @Valid @RequestBody CourseReviewRequest request) {
        return ResponseEntity.ok(ApiResponse.success(privateLearningData.saveReview(courseId, request)));
    }

    @DeleteMapping("/me/courses/{courseId}/review")
    public ResponseEntity<ApiResponse<java.util.Map<String, Boolean>>> deleteReview(
            @PathVariable UUID courseId) {
        privateLearningData.deleteReview(courseId);
        return ResponseEntity.ok(ApiResponse.success(java.util.Map.of("deleted", true)));
    }

    @PutMapping("/courses/{courseId}/reviews/me")
    public ApiResponse<CourseReviewResponse> saveMyCourseReview(
            @PathVariable UUID courseId, @Valid @RequestBody CourseReviewRequest request) {
        return ApiResponse.success(privateLearningData.saveReview(courseId, request));
    }

    @DeleteMapping("/courses/{courseId}/reviews/me")
    public ApiResponse<java.util.Map<String, Boolean>> deleteMyCourseReview(@PathVariable UUID courseId) {
        privateLearningData.deleteReview(courseId);
        return ApiResponse.success(java.util.Map.of("deleted", true));
    }
}
