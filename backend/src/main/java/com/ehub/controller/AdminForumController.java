package com.ehub.controller;
import com.ehub.common.ApiResponse;
import com.ehub.dto.*;
import com.ehub.service.ForumService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/v1/admin/forum")
@RequiredArgsConstructor
public class AdminForumController {
    private final ForumService service;
    @PostMapping("/topics")
    public ApiResponse<TopicResponse> createTopic(@Valid @RequestBody CreateTopicRequest request) {
        return ApiResponse.success(service.createTopic(request));
    }
    @PatchMapping("/topics/{id}")
    public ApiResponse<TopicResponse> updateTopic(@PathVariable UUID id, @Valid @RequestBody UpdateTopicRequest request) {
        return ApiResponse.success(service.updateTopic(id,request));
    }
    @DeleteMapping("/topics/{id}")
    public ApiResponse<Map<String,Boolean>> deleteTopic(@PathVariable UUID id) {
        service.deleteTopic(id); return ApiResponse.success(Map.of("deleted",true));
    }
    @PostMapping("/tags")
    public ApiResponse<TagResponse> createTag(@Valid @RequestBody CreateTagRequest request) {
        return ApiResponse.success(service.createTag(request));
    }
    @PatchMapping("/tags/{id}")
    public ApiResponse<TagResponse> updateTag(@PathVariable UUID id, @Valid @RequestBody UpdateTagRequest request) {
        return ApiResponse.success(service.updateTag(id,request));
    }
    @DeleteMapping("/tags/{id}")
    public ApiResponse<Map<String,Boolean>> deleteTag(@PathVariable UUID id) {
        service.deleteTag(id); return ApiResponse.success(Map.of("deleted",true));
    }
}
