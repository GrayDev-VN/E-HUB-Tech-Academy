package com.ehub.controller.community;

import com.ehub.common.ApiResponse;
import com.ehub.common.PageData;
import com.ehub.dto.community.CreatePostRequest;
import com.ehub.dto.community.CreateReplyRequest;
import com.ehub.dto.community.PostDetailResponse;
import com.ehub.dto.community.PostResponse;
import com.ehub.dto.community.ReplyResponse;
import com.ehub.dto.community.TagResponse;
import com.ehub.dto.community.TopicResponse;
import com.ehub.dto.community.UpdatePostRequest;
import com.ehub.dto.community.UpdateReplyRequest;
import com.ehub.service.community.ForumService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/forum")
@RequiredArgsConstructor
public class ForumController {
    private final ForumService forum;

    @GetMapping("/topics")
    public ApiResponse<PageData<TopicResponse>> topics(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(forum.topics(page, size));
    }

    @GetMapping("/tags")
    public ApiResponse<PageData<TagResponse>> tags(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(forum.tags(q, page, size));
    }

    @GetMapping("/posts")
    public ApiResponse<PageData<PostResponse>> posts(
            @RequestParam(required = false) UUID topicId,
            @RequestParam(required = false) UUID tagId,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "newest") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(forum.listPosts(topicId, tagId, q, sort, page, size));
    }

    @GetMapping("/posts/{postId}")
    public ApiResponse<PostDetailResponse> post(@PathVariable UUID postId) {
        return ApiResponse.success(forum.getPost(postId));
    }

    @PostMapping("/posts")
    public ResponseEntity<ApiResponse<PostDetailResponse>> createPost(
            JwtAuthenticationToken auth, @Valid @RequestBody CreatePostRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(forum.createPost(userId(auth), request)));
    }

    @PatchMapping("/posts/{postId}")
    public ApiResponse<PostDetailResponse> updatePost(
            JwtAuthenticationToken auth, @PathVariable UUID postId,
            @Valid @RequestBody UpdatePostRequest request) {
        return ApiResponse.success(forum.updatePost(userId(auth), postId, request));
    }

    @DeleteMapping("/posts/{postId}")
    public ApiResponse<Map<String, Boolean>> deletePost(
            JwtAuthenticationToken auth, @PathVariable UUID postId) {
        forum.deletePost(userId(auth), postId);
        return ApiResponse.success(Map.of("deleted", true));
    }

    @GetMapping("/posts/{postId}/replies")
    public ApiResponse<PageData<ReplyResponse>> replies(
            @PathVariable UUID postId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(forum.listReplies(postId, page, size));
    }

    @GetMapping("/posts/{postId}/replies/{parentId}/children")
    public ApiResponse<PageData<ReplyResponse>> childReplies(
            @PathVariable UUID postId, @PathVariable UUID parentId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(forum.listChildReplies(postId, parentId, page, size));
    }

    @PostMapping("/posts/{postId}/replies")
    public ResponseEntity<ApiResponse<ReplyResponse>> createReply(
            JwtAuthenticationToken auth, @PathVariable UUID postId,
            @Valid @RequestBody CreateReplyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(forum.createReply(userId(auth), postId, request)));
    }

    @PatchMapping("/posts/{postId}/replies/{replyId}")
    public ApiResponse<ReplyResponse> updateReply(
            JwtAuthenticationToken auth, @PathVariable UUID postId, @PathVariable UUID replyId,
            @Valid @RequestBody UpdateReplyRequest request) {
        return ApiResponse.success(forum.updateReply(userId(auth), postId, replyId, request));
    }

    @DeleteMapping("/posts/{postId}/replies/{replyId}")
    public ApiResponse<Map<String, Boolean>> deleteReply(
            JwtAuthenticationToken auth, @PathVariable UUID postId, @PathVariable UUID replyId) {
        forum.deleteReply(userId(auth), postId, replyId);
        return ApiResponse.success(Map.of("deleted", true));
    }

    private UUID userId(JwtAuthenticationToken auth) {
        return UUID.fromString(auth.getName());
    }
}
