package com.ehub.dto.learning;

import com.ehub.dto.course.AttachmentResponse;

import java.util.List;
import java.util.UUID;

public record CourseLearningResponse(
        UUID courseId,
        List<LearningVideoResponse> videos,
        List<AttachmentResponse> attachments
) {
}
