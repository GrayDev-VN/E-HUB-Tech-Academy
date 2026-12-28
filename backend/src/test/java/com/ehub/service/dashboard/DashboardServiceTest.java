package com.ehub.service.dashboard;

import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.repository.dashboard.DashboardRepository;
import com.ehub.repository.dashboard.ActivityCountRow;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {
    @Mock private DashboardRepository repository;
    @InjectMocks private DashboardService service;

    @Test
    void rejectsPeriodWithOnlyOneBoundBeforeQuerying() {
        BaseException error = assertThrows(BaseException.class,
                () -> service.get(Instant.parse("2026-12-01T00:00:00Z"), null));

        assertEquals(ErrorCode.DASHBOARD_PERIOD_INVALID, error.getErrorCode());
        verifyNoInteractions(repository);
    }

    @Test
    void rejectsPeriodLongerThan366DaysBeforeQuerying() {
        var from = Instant.parse("2026-01-01T00:00:00Z");
        var to = Instant.parse("2027-01-03T00:00:00Z");

        BaseException error = assertThrows(BaseException.class, () -> service.get(from, to));

        assertEquals(ErrorCode.DASHBOARD_PERIOD_INVALID, error.getErrorCode());
        verifyNoInteractions(repository);
    }

    @Test
    void buildsNetRevenueFromActualAggregates() {
        Instant from = Instant.parse("2026-12-01T00:00:00Z");
        Instant to = Instant.parse("2026-12-08T00:00:00Z");
        when(repository.grossRevenue(from, to)).thenReturn(new BigDecimal("100000"));
        when(repository.successfulRefunds(from, to)).thenReturn(new BigDecimal("25000"));
        when(repository.countUsers(from, to)).thenReturn(3L);
        when(repository.countCourses(from, to)).thenReturn(2L);
        when(repository.countEnrollments(from, to)).thenReturn(4L);
        when(repository.countActiveEnrollments(from, to)).thenReturn(3L);
        when(repository.countOrders(from, to)).thenReturn(1L);
        when(repository.dailyActivity(from, to)).thenReturn(List.of(
                new ActivityCountRow(LocalDate.parse("2026-12-01"), "users", 2),
                new ActivityCountRow(LocalDate.parse("2026-12-03"), "enrollments", 4)));

        var response = service.get(from, to);

        assertEquals(from, response.period().from());
        assertEquals(to, response.period().to());
        assertEquals(3L, response.counts().users());
        assertEquals(new BigDecimal("75000"), response.revenue().net());
        assertEquals(7, response.activity().size());
        assertEquals(2L, response.activity().get(0).users());
        assertEquals(0L, response.activity().get(1).users());
        assertEquals(4L, response.activity().get(2).enrollments());
    }
}
