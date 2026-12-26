package com.ehub.controller.user;

import com.ehub.common.ApiResponse;
import com.ehub.common.PageData;
import com.ehub.dto.user.UserResponse;
import com.ehub.entity.user.UserRole;
import com.ehub.entity.user.UserStatus;
import com.ehub.service.user.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/users")
@RequiredArgsConstructor
public class AdminUserController {
    private final UserService users;

    public record StatusUpdate(@NotNull UserStatus status) {}

    @GetMapping
    public ApiResponse<PageData<UserResponse>> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) UserRole role,
            @RequestParam(required = false) UserStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ApiResponse.success(users.searchAdminUsers(q, role, status, pageable));
    }

    @PatchMapping("/{userId}/status")
    public ApiResponse<UserResponse> updateStatus(
            @PathVariable UUID userId, @Valid @RequestBody StatusUpdate request) {
        return ApiResponse.success(users.updateAdminUserStatus(userId, request.status()));
    }
}
