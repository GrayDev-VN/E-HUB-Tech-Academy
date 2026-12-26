package com.ehub.dto.enrollment;

import com.ehub.entity.enrollment.EnrollmentSource;
import com.ehub.entity.enrollment.EnrollmentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EnrollmentResponse {
    private UUID id;
    private UUID courseId;
    private EnrollmentSource source;
    private EnrollmentStatus status;
    private Instant enrolledAt;
}
