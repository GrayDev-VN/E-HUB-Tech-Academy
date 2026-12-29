package com.ehub.service.learning;

import com.ehub.config.MinioProperties;
import com.ehub.dto.course.CourseVideoInfo;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import io.minio.GetPresignedObjectUrlArgs;
import com.ehub.config.PlaybackClient;
import io.minio.http.Method;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class MinioVideoPlaybackUrlProvider implements VideoPlaybackUrlProvider {
    private final PlaybackClient playback;
    private final MinioProperties properties;

    @Override
    public Optional<String> getPlaybackUrl(CourseVideoInfo video) {
        try {
            return Optional.of(playback.client().getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                    .method(Method.GET)
                    .bucket(properties.bucket())
                    .object(video.objectKey())
                    .expiry(5, TimeUnit.MINUTES)
                    .build()));
        } catch (Exception exception) {
            log.warn("Không tạo được URL phát cho videoId={} ({})",
                    video.id(), exception.getClass().getSimpleName());
            throw new BaseException(ErrorCode.MEDIA_PLAYBACK_UNAVAILABLE);
        }
    }
}
