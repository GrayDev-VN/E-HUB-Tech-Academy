package com.ehub.controller;

import com.ehub.common.ApiResponse;
import com.ehub.common.PageData;
import com.ehub.dto.CommentResponse;
import com.ehub.dto.CreateCommentRequest;
import com.ehub.dto.UpdateCommentRequest;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.service.CourseCommentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/courses/{courseId}/comments")
@RequiredArgsConstructor
public class CourseCommentController {

    private final CourseCommentService service;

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
            Principal principal,
            @Valid @RequestBody CreateCommentRequest request) {
        CommentResponse result = service.create(courseId, actorId(principal), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(result));
    }

    @PatchMapping("/{commentId}")
    public ResponseEntity<ApiResponse<CommentResponse>> update(
            @PathVariable UUID courseId,
            @PathVariable UUID commentId,
            Principal principal,
            @Valid @RequestBody UpdateCommentRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                service.update(courseId, commentId, actorId(principal), request)));
    }

    @DeleteMapping("/{commentId}")
    public ResponseEntity<ApiResponse<Map<String, Boolean>>> delete(
            @PathVariable UUID courseId,
            @PathVariable UUID commentId,
            Principal principal) {
        service.delete(courseId, commentId, actorId(principal));
        return ResponseEntity.ok(ApiResponse.success(Map.of("deleted", true)));
    }

    // The shared JWT layer must supply a verified principal whose name is sub=userId.
    // No identity is read from a client-supplied userId/authorId/header.
    private UUID actorId(Principal principal) {
        if (principal == null || principal.getName() == null) {
            throw new BaseException(ErrorCode.COMMENT_AUTH_REQUIRED);
        }
        try {
            return UUID.fromString(principal.getName());
        } catch (IllegalArgumentException exception) {
            throw new BaseException(ErrorCode.COMMENT_AUTH_REQUIRED);
        }
    }
}
