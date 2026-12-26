package com.ehub.dto.learning;

import java.time.Instant;

public record MediaAccessResponse(String url, Instant expiresAt) {}
