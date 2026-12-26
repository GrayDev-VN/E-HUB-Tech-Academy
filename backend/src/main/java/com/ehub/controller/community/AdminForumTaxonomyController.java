package com.ehub.controller.community;

import com.ehub.common.ApiResponse;
import com.ehub.dto.community.CreateTagRequest;
import com.ehub.dto.community.CreateTopicRequest;
import com.ehub.dto.community.TagResponse;
import com.ehub.dto.community.TopicResponse;
import com.ehub.dto.community.UpdateTagRequest;
import com.ehub.dto.community.UpdateTopicRequest;
import com.ehub.service.community.ForumService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/forum")
@RequiredArgsConstructor
public class AdminForumTaxonomyController {
    private final ForumService forum;

    @PostMapping("/topics")
    public ResponseEntity<ApiResponse<TopicResponse>> createTopic(@Valid @RequestBody CreateTopicRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(forum.createTopic(request)));
    }

    @PatchMapping("/topics/{id}")
    public ApiResponse<TopicResponse> updateTopic(@PathVariable UUID id,
                                                  @Valid @RequestBody UpdateTopicRequest request) {
        return ApiResponse.success(forum.updateTopic(id, request));
    }

    @DeleteMapping("/topics/{id}")
    public ApiResponse<Map<String, Boolean>> deleteTopic(@PathVariable UUID id) {
        forum.deleteTopic(id);
        return ApiResponse.success(Map.of("deleted", true));
    }

    @PostMapping("/tags")
    public ResponseEntity<ApiResponse<TagResponse>> createTag(@Valid @RequestBody CreateTagRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(forum.createTag(request)));
    }

    @PatchMapping("/tags/{id}")
    public ApiResponse<TagResponse> updateTag(@PathVariable UUID id,
                                              @Valid @RequestBody UpdateTagRequest request) {
        return ApiResponse.success(forum.updateTag(id, request));
    }

    @DeleteMapping("/tags/{id}")
    public ApiResponse<Map<String, Boolean>> deleteTag(@PathVariable UUID id) {
        forum.deleteTag(id);
        return ApiResponse.success(Map.of("deleted", true));
    }
}
