package com.ehub.dto.payment;

import java.time.Instant;
import java.util.UUID;

public record PaymentExceptionResponse(UUID id, long orderCode, String reference, long amount,
                                       String currency, String reason, Instant receivedAt) {}
