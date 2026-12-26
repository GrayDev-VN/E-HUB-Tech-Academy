package com.ehub.mapper.enrollment;

import com.ehub.dto.course.CourseSummary;
import com.ehub.dto.enrollment.EnrollmentResponse;
import com.ehub.dto.enrollment.MyCourseResponse;
import com.ehub.entity.enrollment.Enrollment;
import org.springframework.stereotype.Component;

@lombok.RequiredArgsConstructor
@Component
public class EnrollmentMapper {
    private final com.ehub.service.media.MinioMediaStorageService media;

    public EnrollmentResponse toResponse(Enrollment enrollment) {
        return EnrollmentResponse.builder()
                .id(enrollment.getId())
                .courseId(enrollment.getCourseId())
                .source(enrollment.getSource())
                .status(enrollment.getStatus())
                .enrolledAt(enrollment.getEnrolledAt())
                .build();
    }

    public MyCourseResponse toMyCourseResponse(
            Enrollment enrollment,
            CourseSummary course
    ) {
        return MyCourseResponse.builder()
                .enrollmentId(enrollment.getId())
                .courseId(course.getId())
                .courseTitle(course.getTitle())
                .thumbnailUrl(media.thumbnailUrl(course.getThumbnailObjectKey()))
                .courseType(course.getType())
                .coursePrice(course.getPrice())
                .enrolledAt(enrollment.getEnrolledAt())
                .build();
    }
}
