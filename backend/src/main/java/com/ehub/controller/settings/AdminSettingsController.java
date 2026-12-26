package com.ehub.controller.settings;

import com.ehub.common.ApiResponse;
import com.ehub.dto.settings.AppSettingsResponse;
import com.ehub.dto.settings.UpdateAppSettingsRequest;
import com.ehub.dto.settings.SettingResponse;
import com.ehub.dto.settings.UpdateSettingRequest;
import com.ehub.service.settings.AppSettingsService;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/settings")
@RequiredArgsConstructor
public class AdminSettingsController {
    private final AppSettingsService settings;

    @GetMapping
    public ApiResponse<AppSettingsResponse> get() {
        return ApiResponse.success(settings.get());
    }

    @PutMapping
    public ApiResponse<AppSettingsResponse> update(JwtAuthenticationToken principal,
                                                   @Valid @RequestBody UpdateAppSettingsRequest request) {
        return ApiResponse.success(settings.update(UUID.fromString(principal.getName()), request));
    }

    @PutMapping("/{key}")
    public ApiResponse<SettingResponse> updateOne(JwtAuthenticationToken principal,
                                                   @PathVariable String key,
                                                   @Valid @RequestBody UpdateSettingRequest request) {
        return ApiResponse.success(settings.update(UUID.fromString(principal.getName()), key, request.value()));
    }
}
