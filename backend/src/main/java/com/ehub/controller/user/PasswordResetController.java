package com.ehub.controller.user;

import com.ehub.common.ApiResponse;
import com.ehub.service.user.PasswordResetService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class PasswordResetController {
    private final PasswordResetService passwords;

    public record ForgotRequest(@NotBlank @Email @Size(max = 320) String email) {}
    public record ResetRequest(
            @NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{43}") String token,
            @NotBlank @Size(min = 8, max = 72) String newPassword) {}

    @PostMapping("/forgot-password")
    public ApiResponse<Map<String, Boolean>> forgot(@Valid @RequestBody ForgotRequest request) {
        try {
            passwords.request(request.email());
        } catch (TaskRejectedException exception) {
            throw new com.ehub.exception.BaseException(com.ehub.exception.ErrorCode.PASSWORD_RESET_BUSY);
        }
        return ApiResponse.success(Map.of("accepted", true));
    }

    @PostMapping("/reset-password")
    public ApiResponse<Map<String, Boolean>> reset(@Valid @RequestBody ResetRequest request) {
        passwords.reset(request.token(), request.newPassword());
        return ApiResponse.success(Map.of("reset", true));
    }
}
