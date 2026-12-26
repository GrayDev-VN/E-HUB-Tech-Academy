package com.ehub.dto.enrollment;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MyCourseResponse {
    private UUID enrollmentId;
    private UUID courseId;
    private String courseTitle;
    private String thumbnailUrl;
    private String courseType;
    private BigDecimal coursePrice;
    private Instant enrolledAt;
}
