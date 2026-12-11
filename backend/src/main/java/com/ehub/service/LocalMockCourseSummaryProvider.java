package com.ehub.service;

import com.ehub.dto.CourseSummary;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

@Component
@Profile("local")
@Primary
public class LocalMockCourseSummaryProvider implements CourseSummaryProvider {
    public static final UUID LOCAL_FREE_COURSE_ID =
            UUID.fromString("00000000-0000-4000-8000-000000000002");

    @Override
    public Optional<CourseSummary> findById(UUID courseId) {
        if (!LOCAL_FREE_COURSE_ID.equals(courseId)) {
            return Optional.empty();
        }

        return Optional.of(CourseSummary.builder()
                .id(LOCAL_FREE_COURSE_ID)
                .title("Local mock free course")
                .type("FREE")
                .price(BigDecimal.ZERO)
                .build());
    }
}
