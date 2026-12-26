package com.ehub.controller.notification;

import com.ehub.common.ApiResponse;
import com.ehub.common.PageData;
import com.ehub.dto.notification.NotificationResponse;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.service.notification.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/me/notifications")
@RequiredArgsConstructor
public class NotificationController {
    private static final int MAX_PAGE_SIZE = 100;

    private final NotificationService notifications;

    @GetMapping
    public ResponseEntity<ApiResponse<PageData<NotificationResponse>>> list(
            JwtAuthenticationToken authentication,
            @RequestParam(defaultValue = "false") boolean unreadOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        if (page < 0 || size < 1) {
            throw new BaseException(ErrorCode.INVALID_PAGINATION);
        }
        var pageable = PageRequest.of(page, Math.min(size, MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        var result = notifications.getMyNotifications(userId(authentication), unreadOnly, pageable);
        return ResponseEntity.ok(ApiResponse.success(PageData.from(result)));
    }

    @PatchMapping("/{notificationId}/read")
    public ResponseEntity<ApiResponse<NotificationResponse>> markAsRead(
            JwtAuthenticationToken authentication,
            @PathVariable UUID notificationId) {
        return ResponseEntity.ok(ApiResponse.success(
                notifications.markAsRead(userId(authentication), notificationId)));
    }

    private UUID userId(JwtAuthenticationToken authentication) {
        return UUID.fromString(authentication.getName());
    }
}
