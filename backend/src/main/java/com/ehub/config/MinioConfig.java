package com.ehub.config;

import io.minio.MinioClient;        // Client goi Api MinIO
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(MinioProperties.class)   // Bat MinioProperties de Spring bat va inject duoc

public class MinioConfig {

    @Bean
    public MinioClient minioClient(MinioProperties properties){
            return MinioClient.builder()
                    .endpoint(properties.endpoint())
                    .credentials(properties.accessKey(),
                            properties.secretKey())
                    .build();
    }
}
