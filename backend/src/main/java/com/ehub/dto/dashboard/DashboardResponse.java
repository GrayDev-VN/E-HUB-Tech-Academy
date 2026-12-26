package com.ehub.dto.dashboard;

import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

// Response cho GET /api/v1/admin/dashboard; dữ liệu được tổng hợp từ PostgreSQL qua DashboardRepository.
@Builder
public record DashboardResponse(
        Period period,
        Counts counts,
        Revenue revenue,
        List<DailyActivity> activity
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

    @Builder
    public record DailyActivity(LocalDate date, long users, long courses, long enrollments, long orders) {}
}
