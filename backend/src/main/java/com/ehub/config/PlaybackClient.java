package com.ehub.config;

import io.minio.MinioClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Sign browser URLs with the public host without routing uploads through it. */
@Component
public class PlaybackClient {
    private final MinioClient client;

    public PlaybackClient(MinioClient storage, MinioProperties properties,
                          @Value("${MINIO_PLAYBACK_ENDPOINT:}") String endpoint) {
        this.client = endpoint.isBlank() ? storage : MinioClient.builder()
                .endpoint(endpoint)
                .region("us-east-1")
                .credentials(properties.accessKey(), properties.secretKey())
                .build();
    }

    public MinioClient client() {
        return client;
    }
}
