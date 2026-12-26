package com.ehub.controller.system;

import com.ehub.common.ApiResponse;
import com.ehub.dto.system.HealthResponse;
import com.ehub.service.system.HealthService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/health")
@RequiredArgsConstructor
public class HealthController {
    private final HealthService healthService;

    @GetMapping
    public ApiResponse<HealthResponse> getHealth() {
        return ApiResponse.success(healthService.getHealth());
    }
}
