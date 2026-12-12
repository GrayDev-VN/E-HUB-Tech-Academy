package com.ehub.service.impl;

import com.ehub.config.MinioProperties;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.service.MediaStorageService;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

@Slf4j
@Service
@RequiredArgsConstructor
public class MinioMediaStorageService implements MediaStorageService {

    private final MinioClient minioClient;
    private final MinioProperties minioProperties;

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