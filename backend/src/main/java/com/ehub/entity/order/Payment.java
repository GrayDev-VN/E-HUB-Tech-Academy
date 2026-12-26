package com.ehub.entity.order;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity @Table(name = "payments") @Getter @NoArgsConstructor
public class Payment {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "order_id", nullable = false) private UUID orderId;
    @Column(nullable = false, length = 64) private String provider;
    @Column(name = "provider_transaction_id") private String providerTransactionId;
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal amount;
    @Column(nullable = false, length = 3) private String currency;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 16) private PaymentStatus status;
    @Column(name = "raw_reference", columnDefinition = "TEXT") private String rawReference;
    @Column(name = "payment_link_id", length = 100) private String paymentLinkId;
    @Column(name = "checkout_url", columnDefinition = "TEXT") private String checkoutUrl;
    @Column(name = "qr_code", columnDefinition = "TEXT") private String qrCode;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "paid_at") private Instant paidAt;
    @Column(name = "expires_at") private Instant expiresAt;
}
