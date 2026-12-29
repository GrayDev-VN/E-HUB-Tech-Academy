package com.ehub.service.media;

import com.ehub.config.MinioProperties;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.config.PlaybackClient;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class MinioMediaStorageService implements MediaStorageService {

    private final MinioClient minioClient;
    private final PlaybackClient playback;
    private final MinioProperties minioProperties;

    @Override
    public String thumbnailUrl(String key) {
        if (key == null || key.isBlank()) return null;
        try {
            return playback.client().getPresignedObjectUrl(io.minio.GetPresignedObjectUrlArgs.builder()
                    .method(io.minio.http.Method.GET).bucket(minioProperties.bucket())
                    .object(key).expiry(3600).build());
        } catch (Exception exception) {
            log.warn("Could not sign course thumbnail ({})", exception.getClass().getSimpleName());
            return null;
        }
    }

    @Override
    public String presignedGetUrl(String objectKey, int expirySeconds) {
        if (objectKey == null || objectKey.isBlank() || expirySeconds < 1 || expirySeconds > 604800) {
            throw new BaseException(ErrorCode.MEDIA_PLAYBACK_UNAVAILABLE);
        }
        try {
            return playback.client().getPresignedObjectUrl(io.minio.GetPresignedObjectUrlArgs.builder()
                    .method(io.minio.http.Method.GET)
                    .bucket(minioProperties.bucket())
                    .object(objectKey)
                    .expiry(expirySeconds, TimeUnit.SECONDS)
                    .build());
        } catch (Exception exception) {
            log.warn("Không tạo được URL tải media ({})", exception.getClass().getSimpleName());
            throw new BaseException(ErrorCode.MEDIA_PLAYBACK_UNAVAILABLE);
        }
    }

    @Override
    public void upload(String objectKey, MultipartFile file) {
        try (InputStream inputStream = file.getInputStream()) {
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(minioProperties.bucket())
                    .object(objectKey)
                    .stream(inputStream, file.getSize(), -1)
                    .contentType(file.getContentType())
                    .build());
        } catch (Exception e) {
            log.error("Upload MinIO thất bại, objectKey={}", objectKey, e);
            throw new BaseException(ErrorCode.MEDIA_UPLOAD_FAILED);
        }
    }

    @Override                                                                    // Ghi đè hàm của interface
    public void deleteQuietly(String objectKey) {
        try {
            minioClient.removeObject(RemoveObjectArgs.builder()
                    .bucket(minioProperties.bucket())
                    .object(objectKey)
                    .build());
        } catch (Exception e) {
            log.warn("Xóa file MinIO thất bại, cần dọn tay, objectKey={}", objectKey, e); // Ghi lại để dọn sau (WBS: "xóa bù/ghi cleanup")
        }
    }
}
