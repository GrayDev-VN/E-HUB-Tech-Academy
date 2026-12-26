package com.ehub.dto.payment;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
public record CartItemResponse(UUID id, UUID courseId, String title, String coverUrl, String type, BigDecimal price, Instant addedAt) {}
