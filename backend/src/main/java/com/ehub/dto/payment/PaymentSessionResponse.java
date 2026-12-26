package com.ehub.dto.payment;
import java.time.Instant;
import java.util.UUID;
public record PaymentSessionResponse(UUID paymentId, String provider, String checkoutUrl, String qrCode, Instant expiresAt) {}
