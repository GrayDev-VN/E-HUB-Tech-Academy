package com.ehub.service.dashboard;

import com.ehub.dto.dashboard.DashboardResponse;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.repository.dashboard.DashboardRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class DashboardService {
    private static final Duration MAX_PERIOD = Duration.ofDays(366);
    private static final Instant FIRST_SUPPORTED_DATE = Instant.parse("0001-01-01T00:00:00Z");
    private static final Instant END_SUPPORTED_DATE = Instant.parse("+10000-01-01T00:00:00Z");

    private final DashboardRepository dashboard;

    public DashboardResponse get(Instant from, Instant to) {
        Instant end = to;
        Instant start = from;
        if (start == null && end == null) {
            end = Instant.now();
            start = end.minus(30, ChronoUnit.DAYS);
        } else if (start == null || end == null || !start.isBefore(end)
                || start.isBefore(FIRST_SUPPORTED_DATE) || end.isAfter(END_SUPPORTED_DATE)
                || Duration.between(start, end).compareTo(MAX_PERIOD) > 0) {
            throw new BaseException(ErrorCode.DASHBOARD_PERIOD_INVALID);
        }

        BigDecimal gross = dashboard.grossRevenue(start, end);
        BigDecimal refund = dashboard.successfulRefunds(start, end);
        return DashboardResponse.builder()
                .period(DashboardResponse.Period.builder().from(start).to(end).build())
                .counts(DashboardResponse.Counts.builder()
                        .users(dashboard.countUsers(start, end))
                        .courses(dashboard.countCourses(start, end))
                        .enrollments(dashboard.countEnrollments(start, end))
                        .activeEnrollments(dashboard.countActiveEnrollments(start, end))
                        .orders(dashboard.countOrders(start, end))
                        .build())
                .revenue(DashboardResponse.Revenue.builder()
                        .currency("VND").gross(gross).refund(refund).net(gross.subtract(refund)).build())
                .activity(activity(start, end))
                .build();
    }

    private List<DashboardResponse.DailyActivity> activity(Instant from, Instant to) {
        LocalDate firstDay = from.atZone(ZoneOffset.UTC).toLocalDate();
        LocalDate lastDay = to.minusNanos(1).atZone(ZoneOffset.UTC).toLocalDate();
        Map<LocalDate, long[]> counts = new HashMap<>();
        for (LocalDate date = firstDay; !date.isAfter(lastDay); date = date.plusDays(1)) {
            counts.put(date, new long[4]);
        }
        for (var row : dashboard.dailyActivity(from, to)) {
            long[] daily = counts.get(row.date());
            if (daily == null) continue;
            int metricIndex = switch (row.metric()) {
                case "users" -> 0;
                case "courses" -> 1;
                case "enrollments" -> 2;
                case "orders" -> 3;
                default -> -1;
            };
            if (metricIndex >= 0) daily[metricIndex] = row.count();
        }
        List<DashboardResponse.DailyActivity> result = new ArrayList<>(counts.size());
        counts.keySet().stream().sorted().forEach(date -> {
            long[] daily = counts.get(date);
            result.add(new DashboardResponse.DailyActivity(date, daily[0], daily[1], daily[2], daily[3]));
        });
        return result;
    }
}
