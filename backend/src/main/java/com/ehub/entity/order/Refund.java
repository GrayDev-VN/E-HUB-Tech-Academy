package com.ehub.entity.order;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity @Table(name = "refunds") @Getter @NoArgsConstructor
public class Refund {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "order_item_id", nullable = false) private UUID orderItemId;
    @Column(name = "requested_by", nullable = false) private UUID requestedBy;
    @Column(name = "reviewed_by") private UUID reviewedBy;
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal amount;
    @Column(nullable = false, length = 16) private String status;
    @Column(nullable = false, columnDefinition = "TEXT") private String reason;
    @Column(name = "provider_completed_at") private Instant providerCompletedAt;
    @Column(name = "payout_reference_id", length = 100) private String payoutReferenceId;
    @Column(name = "payout_id", length = 100) private String payoutId;
    @Column(name = "bank_bin", length = 16) private String bankBin;
    @Column(name = "bank_account_number", length = 64) private String bankAccountNumber;
    @Column(name = "bank_account_name", length = 255) private String bankAccountName;
}
