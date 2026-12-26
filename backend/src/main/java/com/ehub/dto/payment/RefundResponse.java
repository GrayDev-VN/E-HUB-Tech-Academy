package com.ehub.dto.payment;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
public record RefundResponse(UUID id, UUID orderItemId, BigDecimal amount, String status, String reason, Instant completedAt) {}
