package com.ehub.controller.support;

import com.ehub.common.ApiResponse;
import com.ehub.common.PageData;
import com.ehub.dto.support.SupportRequestInput;
import com.ehub.dto.support.SupportRequestResponse;
import com.ehub.service.support.SupportRequestService;
import com.ehub.service.support.SupportEmailService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class SupportRequestController {
    private final SupportRequestService requests;
    private final SupportEmailService emails;

    @PostMapping("/api/v1/support-requests")
    public ResponseEntity<ApiResponse<SupportRequestResponse>> submit(
            @Valid @RequestBody SupportRequestInput input) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(requests.submit(input)));
    }

    @GetMapping("/api/v1/admin/support-requests")
    public ApiResponse<PageData<SupportRequestResponse>> list(
            @RequestParam(defaultValue = "false") boolean unreadOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(requests.list(unreadOnly, page, size));
    }

    @PatchMapping("/api/v1/admin/support-requests/{id}/read")
    public ApiResponse<SupportRequestResponse> markRead(@PathVariable UUID id) {
        return ApiResponse.success(requests.markRead(id));
    }

    @PostMapping("/api/v1/admin/support-requests/{id}/resend")
    public ApiResponse<SupportRequestResponse> resend(@PathVariable UUID id, @RequestParam int expectedAttempts) {
        return ApiResponse.success(emails.resend(id, expectedAttempts));
    }
}
