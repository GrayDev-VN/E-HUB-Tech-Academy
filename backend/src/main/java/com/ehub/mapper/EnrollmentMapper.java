package com.ehub.mapper;

import com.ehub.dto.CourseSummary;
import com.ehub.dto.EnrollmentResponse;
import com.ehub.dto.MyCourseResponse;
import com.ehub.entity.Enrollment;
import org.springframework.stereotype.Component;

@Component
public class EnrollmentMapper {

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
                .courseType(course.getType())
                .coursePrice(course.getPrice())
                .enrolledAt(enrollment.getEnrolledAt())
                .build();
    }
}
