package com.ehub.dto.payment;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
public record TransactionResponse(UUID paymentId,UUID orderId,String learnerEmail,BigDecimal amount,String currency,String status,String provider,String providerReference,Instant createdAt,Instant paidAt) {}
