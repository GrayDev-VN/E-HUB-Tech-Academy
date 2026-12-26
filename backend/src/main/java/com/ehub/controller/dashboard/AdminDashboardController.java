package com.ehub.controller.dashboard;

import com.ehub.common.ApiResponse;
import com.ehub.dto.dashboard.DashboardResponse;
import com.ehub.service.dashboard.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api/v1/admin/dashboard")
@RequiredArgsConstructor
public class AdminDashboardController {
    private final DashboardService dashboard;

    @GetMapping
    public ApiResponse<DashboardResponse> get(
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to) {
        return ApiResponse.success(dashboard.get(from, to));
    }
}
