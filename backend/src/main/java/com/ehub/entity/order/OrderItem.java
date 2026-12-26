package com.ehub.entity.order;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "order_items")
@Getter
@NoArgsConstructor
public class OrderItem {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "order_id", nullable = false) private UUID orderId;
    @Column(name = "course_id", nullable = false) private UUID courseId;
    @Column(name = "course_title_snapshot", nullable = false) private String courseTitleSnapshot;
    @Column(name = "unit_price_snapshot", nullable = false, precision = 19, scale = 2) private BigDecimal unitPriceSnapshot;
}
