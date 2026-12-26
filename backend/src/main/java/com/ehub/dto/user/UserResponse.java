package com.ehub.dto.user;

import com.ehub.entity.user.UserRole;
import com.ehub.entity.user.UserStatus;

import java.util.UUID;

public record UserResponse(UUID id, String email, String displayName, UserRole role, UserStatus status, String fullName, String avatarUrl) {}
