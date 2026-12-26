package com.ehub.dto.payment;
import java.math.BigDecimal;
import java.util.UUID;
public record OrderItemResponse(UUID id, UUID courseId, String courseTitle, BigDecimal unitPrice) {}
