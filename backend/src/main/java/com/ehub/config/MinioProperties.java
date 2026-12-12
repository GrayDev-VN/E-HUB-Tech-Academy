package com.ehub.config;

import org.springframework.boot.context.properties.ConfigurationProperties;  // Doc nhom cau hinh tu application.yml vao mot object
import org.springframework.context.annotation.Configuration;

@ConfigurationProperties(prefix = "app.minio")
public record MinioProperties(
        String endpoint,
        String accessKey,
        String secretKey,
        String bucket
){
}
