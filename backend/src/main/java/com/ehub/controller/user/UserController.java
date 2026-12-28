package com.ehub.controller.user;

import com.ehub.common.ApiResponse;
import com.ehub.dto.user.LoginRequest;
import com.ehub.dto.user.LoginResponse;
import com.ehub.dto.user.ChangePasswordRequest;
import com.ehub.dto.user.UserRequest;
import com.ehub.dto.user.UserResponse;
import com.ehub.security.jwt.JwtService;
import com.ehub.service.user.RefreshTokenService;
import com.ehub.service.user.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class UserController {
    private final UserService users;
    private final RefreshTokenService refreshTokens;

    @Value("${app.auth.cookie-secure:false}")
    private boolean secureRefreshCookie;

    @Value("${app.auth.refresh-token-days:30}")
    private long refreshTokenDays;

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<UserResponse> register(@Valid @RequestBody UserRequest request) {
        return ApiResponse.success(users.register(request));
    }

    public record VerifyEmailRequest(
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Pattern(regexp = "[A-Za-z0-9_-]{43}") String token) {}

    @PostMapping("/auth/verify-email")
    public ApiResponse<Map<String, Boolean>> verifyEmail(@Valid @RequestBody VerifyEmailRequest request) {
        users.verifyEmail(request.token());
        return ApiResponse.success(Map.of("verified", true));
    }

    @PostMapping("/auth/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(@Valid @RequestBody LoginRequest request) {
        UserService.AuthenticatedLogin login = users.login(request);
        LoginResponse response = login.response();
        String refreshToken = refreshTokens.issueFor(response.user().id(), login.tokenVersion());
        return ResponseEntity.ok()
                .header(org.springframework.http.HttpHeaders.SET_COOKIE, refreshCookie(refreshToken).toString())
                .body(ApiResponse.success(response));
    }

    @PostMapping("/auth/refresh")
    public ResponseEntity<ApiResponse<LoginResponse>> refresh(
            @CookieValue(name = "ehub_refresh", required = false) String refreshToken) {
        RefreshTokenService.RotatedSession session = refreshTokens.rotate(refreshToken);
        return ResponseEntity.ok()
                .header(org.springframework.http.HttpHeaders.SET_COOKIE, refreshCookie(session.refreshToken()).toString())
                .body(ApiResponse.success(session.response()));
    }

    @PostMapping("/auth/logout")
    public ResponseEntity<ApiResponse<Map<String, Boolean>>> logout(JwtAuthenticationToken authentication) {
        Number version = authentication.getToken().getClaim(JwtService.VERSION_CLAIM);
        users.logout(UUID.fromString(authentication.getName()), version.intValue());
        return ResponseEntity.ok()
                .header(org.springframework.http.HttpHeaders.SET_COOKIE, clearRefreshCookie().toString())
                .body(ApiResponse.success(Map.of("loggedOut", true)));
    }

    public record ProfileUpdate(@jakarta.validation.constraints.NotBlank
                                @jakarta.validation.constraints.Size(max = 255) String displayName,
                                @jakarta.validation.constraints.Size(max = 255) String fullName,
                                @jakarta.validation.constraints.Email @jakarta.validation.constraints.Size(max = 320) String email,
                                @jakarta.validation.constraints.Size(max = 72) String currentPassword,
                                @jakarta.validation.constraints.Size(min = 8, max = 72) String newPassword) {}

    @PatchMapping("/me")
    public ApiResponse<UserResponse> updateProfile(JwtAuthenticationToken authentication,
                                                    @Valid @RequestBody ProfileUpdate request) {
        return ApiResponse.success(users.rename(UUID.fromString(authentication.getName()), request.displayName(), request.fullName(),
                request.email(), request.currentPassword(), request.newPassword()));
    }

    @PostMapping("/auth/change-password")
    public ResponseEntity<ApiResponse<Map<String, Boolean>>> changePassword(
            JwtAuthenticationToken authentication,
            @Valid @RequestBody ChangePasswordRequest request) {
        users.changePassword(UUID.fromString(authentication.getName()),
                request.currentPassword(), request.newPassword());
        return ResponseEntity.ok()
                .header(org.springframework.http.HttpHeaders.SET_COOKIE, clearRefreshCookie().toString())
                .body(ApiResponse.success(Map.of("changed", true)));
    }

    @GetMapping("/me")
    public ApiResponse<UserResponse> me(JwtAuthenticationToken authentication) {
        return ApiResponse.success(users.me(UUID.fromString(authentication.getName())));
    }

    private ResponseCookie refreshCookie(String token) {
        return ResponseCookie.from("ehub_refresh", token)
                .httpOnly(true)
                .secure(secureRefreshCookie)
                .sameSite("Strict")
                .path("/api/v1/auth")
                .maxAge(java.time.Duration.ofDays(refreshTokenDays))
                .build();
    }

    private ResponseCookie clearRefreshCookie() {
        return ResponseCookie.from("ehub_refresh", "")
                .httpOnly(true)
                .secure(secureRefreshCookie)
                .sameSite("Strict")
                .path("/api/v1/auth")
                .maxAge(java.time.Duration.ZERO)
                .build();
    }
}
