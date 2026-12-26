package com.ehub.controller.community;

import com.ehub.common.ApiResponse;
import com.ehub.common.PageData;
import com.ehub.dto.community.CommentResponse;
import com.ehub.dto.community.CreateCommentRequest;
import com.ehub.dto.community.UpdateCommentRequest;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.service.community.CourseCommentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.ehub.service.user.CurrentLearnerProvider;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/courses/{courseId}/comments")
@RequiredArgsConstructor
public class CourseCommentController {

    private final CourseCommentService service;
    private final CurrentLearnerProvider currentLearnerProvider;

    @GetMapping
    public ResponseEntity<ApiResponse<PageData<CommentResponse>>> listRoots(
            @PathVariable UUID courseId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(service.listRoots(courseId, page, size)));
    }

    @GetMapping("/{commentId}/replies")
    public ResponseEntity<ApiResponse<PageData<CommentResponse>>> listReplies(
            @PathVariable UUID courseId,
            @PathVariable UUID commentId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                service.listReplies(courseId, commentId, page, size)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CommentResponse>> create(
            @PathVariable UUID courseId,
            @Valid @RequestBody CreateCommentRequest request) {
        CommentResponse result = service.create(courseId, actorId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(result));
    }

    @PatchMapping("/{commentId}")
    public ResponseEntity<ApiResponse<CommentResponse>> update(
            @PathVariable UUID courseId,
            @PathVariable UUID commentId,
            @Valid @RequestBody UpdateCommentRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                service.update(courseId, commentId, actorId(), request)));
    }

    @DeleteMapping("/{commentId}")
    public ResponseEntity<ApiResponse<Map<String, Boolean>>> delete(
            @PathVariable UUID courseId,
            @PathVariable UUID commentId) {
        service.delete(courseId, commentId, actorId());
        return ResponseEntity.ok(ApiResponse.success(Map.of("deleted", true)));
    }

    private UUID actorId() {
        var learner = currentLearnerProvider.getCurrentLearner();
        if (learner == null || learner.getUserId() == null) {
            throw new BaseException(ErrorCode.COMMENT_AUTH_REQUIRED);
        }
        if (!"LEARNER".equals(learner.getRole()) || !"ACTIVE".equals(learner.getStatus())) {
            throw new BaseException(ErrorCode.COMMENT_ACCESS_DENIED);
        }
        return learner.getUserId();
    }
}
