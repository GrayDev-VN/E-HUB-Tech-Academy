package com.ehub.service.user;

import java.util.UUID;

public record UserRegistered(UUID userId, String email, String displayName) {}
