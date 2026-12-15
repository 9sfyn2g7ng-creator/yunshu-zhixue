package com.yunshu.zhixue.config;

import io.minio.MinioClient;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class MinioConfig {

    private final AppProperties properties;

    @Bean
    public MinioClient minioClient() {
        AppProperties.Storage storage = properties.getStorage();
        return MinioClient.builder()
                .endpoint(storage.getEndpoint())
                .credentials(storage.getAccessKey(), storage.getSecretKey())
                .region(storage.getRegion())
                .build();
    }
}