package com.ehub.controller;

import com.ehub.common.*;
import com.ehub.dto.*;
import com.ehub.service.ForumService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/v1/forum")
@RequiredArgsConstructor
public class ForumController {
    private final ForumService service;

    @GetMapping("/topics")
    public ApiResponse<PageData<TopicResponse>> topics(@RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="20") int size) {
        return ApiResponse.success(service.topics(page,size));
    }
    @GetMapping("/tags")
    public ApiResponse<PageData<TagResponse>> tags(@RequestParam(required=false) String q,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size) {
        return ApiResponse.success(service.tags(q,page,size));
    }
    @GetMapping("/posts")
    public ApiResponse<PageData<PostResponse>> posts(@RequestParam(required=false) String q,
            @RequestParam(required=false) UUID topicId, @RequestParam(required=false) UUID tagId,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size,
            @RequestParam(defaultValue="createdAt,desc") String sort) {
        return ApiResponse.success(service.posts(q,topicId,tagId,page,size,sort));
    }
    @GetMapping("/posts/{id}")
    public ApiResponse<PostDetailResponse> detail(@PathVariable UUID id) {
        return ApiResponse.success(service.detail(id));
    }
    @PostMapping("/posts")
    public ResponseEntity<ApiResponse<PostResponse>> create(@Valid @RequestBody CreatePostRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(service.create(request)));
    }
    @PatchMapping("/posts/{id}")
    public ApiResponse<PostResponse> update(@PathVariable UUID id, @Valid @RequestBody UpdatePostRequest request) {
        return ApiResponse.success(service.update(id,request));
    }
    @DeleteMapping("/posts/{id}")
    public ApiResponse<Map<String,Boolean>> delete(@PathVariable UUID id) {
        service.delete(id);
        return ApiResponse.success(Map.of("deleted",true));
    }
    @GetMapping("/posts/{id}/replies")
    public ApiResponse<PageData<ReplyResponse>> replies(@PathVariable UUID id,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size) {
        return ApiResponse.success(service.replies(id,page,size));
    }
    @PostMapping("/posts/{id}/replies")
    public ResponseEntity<ApiResponse<ReplyResponse>> createReply(@PathVariable UUID id,
            @Valid @RequestBody CreateReplyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(service.createReply(id,request)));
    }
    @PatchMapping("/posts/{id}/replies/{replyId}")
    public ApiResponse<ReplyResponse> updateReply(@PathVariable UUID id, @PathVariable UUID replyId,
            @Valid @RequestBody UpdateReplyRequest request) {
        return ApiResponse.success(service.updateReply(id,replyId,request));
    }
    @DeleteMapping("/posts/{id}/replies/{replyId}")
    public ApiResponse<Map<String,Boolean>> deleteReply(@PathVariable UUID id, @PathVariable UUID replyId) {
        service.deleteReply(id,replyId);
        return ApiResponse.success(Map.of("deleted",true));
    }
}
