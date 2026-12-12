package com.ehub.mapper;

import com.ehub.dto.CourseVideoInfo;
import com.ehub.dto.LearningVideoResponse;
import com.ehub.entity.VideoProgress;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class VideoProgressMapper {

    public LearningVideoResponse toLearningVideoResponse(
            CourseVideoInfo video,
            VideoProgress progress,
            Optional<String> playbackUrl
    ) {
        return new LearningVideoResponse(
                video.id(),
                video.title(),
                video.position(),
                playbackUrl.orElse(null),
                progress == null ? 0 : progress.getLastPositionSeconds(),
                progress != null && progress.getCompletedAt() != null
        );
    }
}
