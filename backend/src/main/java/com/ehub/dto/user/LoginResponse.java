package com.ehub.dto.user;

public record LoginResponse(String accessToken, String tokenType, long expiresIn, UserResponse user) {}
