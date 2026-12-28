package com.ehub.repository.dashboard;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class DashboardRepository {
    private final JdbcTemplate jdbc;

    public long countUsers(Instant from, Instant to) {
        return count("select count(*) from users where created_at >= ? and created_at < ?", from, to);
    }

    public long countCourses(Instant from, Instant to) {
        return count("select count(*) from courses where created_at >= ? and created_at < ?", from, to);
    }

    public long countEnrollments(Instant from, Instant to) {
        return count("select count(*) from enrollments where enrolled_at >= ? and enrolled_at < ?", from, to);
    }

    public long countActiveEnrollments(Instant from, Instant to) {
        return count("select count(*) from enrollments where status = 'ACTIVE' and enrolled_at >= ? and enrolled_at < ?", from, to);
    }

    public long countOrders(Instant from, Instant to) {
        return count("select count(*) from orders where created_at >= ? and created_at < ?", from, to);
    }

    public BigDecimal grossRevenue(Instant from, Instant to) {
        return jdbc.queryForObject("""
                select coalesce(sum(amount), 0) from payments
                where status = 'SUCCESS' and currency = 'VND' and paid_at >= ? and paid_at < ?
                """, BigDecimal.class, Timestamp.from(from), Timestamp.from(to));
    }

    public BigDecimal successfulRefunds(Instant from, Instant to) {
        return jdbc.queryForObject("""
                select coalesce(sum(r.amount), 0)
                from refunds r
                join order_items oi on oi.id = r.order_item_id
                join orders o on o.id = oi.order_id
                where r.status = 'SUCCESS' and o.currency = 'VND'
                  and r.provider_completed_at >= ? and r.provider_completed_at < ?
                """, BigDecimal.class, Timestamp.from(from), Timestamp.from(to));
    }

    public List<ActivityCountRow> dailyActivity(Instant from, Instant to) {
        Timestamp start = Timestamp.from(from);
        Timestamp end = Timestamp.from(to);
        return jdbc.query("""
                select activity_day, metric, sum(total) as total
                from (
                    select (created_at at time zone 'UTC')::date as activity_day, 'users' as metric, count(*) as total
                    from users where created_at >= ? and created_at < ? group by 1
                    union all
                    select (created_at at time zone 'UTC')::date, 'courses', count(*)
                    from courses where created_at >= ? and created_at < ? group by 1
                    union all
                    select (enrolled_at at time zone 'UTC')::date, 'enrollments', count(*)
                    from enrollments where enrolled_at >= ? and enrolled_at < ? group by 1
                    union all
                    select (created_at at time zone 'UTC')::date, 'orders', count(*)
                    from orders where created_at >= ? and created_at < ? group by 1
                ) daily
                group by activity_day, metric
                order by activity_day
                """, (rs, row) -> new ActivityCountRow(
                rs.getObject("activity_day", LocalDate.class), rs.getString("metric"), rs.getLong("total")),
                start, end, start, end, start, end, start, end);
    }

    private long count(String sql, Instant from, Instant to) {
        Long result = jdbc.queryForObject(sql, Long.class, Timestamp.from(from), Timestamp.from(to));
        return result == null ? 0 : result;
    }
}
