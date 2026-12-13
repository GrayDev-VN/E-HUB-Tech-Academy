package com.ehub.dto;

import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;

// Contract cho GET /api/v1/admin/dashboard (EH-012). Chỉ là DTO, chưa có query thật (EH-024).
@Builder
public record DashboardResponse(
        Period period,
        Counts counts,
        Revenue revenue
) {
    // Khoảng thời gian là [from, to) (nửa mở), UTC. Lý do: tránh đếm trùng ở ranh giới hai kỳ liền nhau.
    @Builder
    public record Period(
            Instant from,
            Instant to
    ) {
    }

    // Đếm theo createdAt của từng bảng trong khoảng [from, to).
    // activeEnrollments = enrollment đang ACTIVE hiện tại, nhưng chỉ tính trên các enrollment được tạo trong khoảng.
    // orders = mọi đơn tạo trong khoảng, mọi trạng thái (giả định, cần team xác nhận).
    @Builder
    public record Counts(
            long users,
            long courses,
            long enrollments,
            long activeEnrollments,
            long orders
    ) {
    }

    // Tiền luôn đơn vị VND. gross = SUM(payments.amount) status SUCCESS theo paid_at;
    // refund = SUM(refunds.amount) status SUCCESS theo thời điểm hoàn tất; net = gross - refund.
    @Builder
    public record Revenue(
            String currency,
            BigDecimal gross,
            BigDecimal refund,
            BigDecimal net
    ) {
    }
}
