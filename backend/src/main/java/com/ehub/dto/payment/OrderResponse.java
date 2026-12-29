package com.ehub.dto.payment;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
public record OrderResponse(UUID id, String status, BigDecimal total, String currency, Instant createdAt, Instant paidAt, List<OrderItemResponse> items, String paymentStatus) {}
