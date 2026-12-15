package com.yunshu.zhixue.common.storage;

import com.yunshu.zhixue.common.error.BusinessException;
import com.yunshu.zhixue.common.error.ErrorCode;
import com.yunshu.zhixue.config.AppProperties;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.GetObjectResponse;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.http.Method;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.util.concurrent.TimeUnit;

/**
 * S3 兼容对象存储适配层。开发环境指向 SeaweedFS，生产可切换到 MinIO / OSS / COS。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class S3StorageService {

    private final MinioClient minioClient;
    private final AppProperties properties;

    @PostConstruct
    void ensureBucket() {
        String bucket = properties.getStorage().getBucket();
        try {
            boolean exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
            if (!exists) {
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
                log.info("Created storage bucket: {}", bucket);
            }
        } catch (Exception ex) {
            // 存储不可用不阻塞 API 启动；上传时再返回明确错误。
            log.warn("Storage bucket check failed, bucket={}, reason={}", bucket, ex.getMessage());
        }
    }

    public void upload(String objectName, byte[] content, String contentType) {
        String bucket = properties.getStorage().getBucket();
        try (ByteArrayInputStream input = new ByteArrayInputStream(content)) {
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectName)
                    .stream(input, content.length, -1)
                    .contentType(contentType == null ? "application/octet-stream" : contentType)
                    .build());
        } catch (Exception ex) {
            log.error("Failed to upload object: {}", objectName, ex);
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED,
                    org.springframework.http.HttpStatus.BAD_GATEWAY, "文件上传失败，请稍后重试");
        }
    }

    public byte[] download(String objectName) {
        String bucket = properties.getStorage().getBucket();
        try (GetObjectResponse response = minioClient.getObject(GetObjectArgs.builder()
                .bucket(bucket)
                .object(objectName)
                .build())) {
            return response.readAllBytes();
        } catch (Exception ex) {
            log.error("Failed to download object: {}", objectName, ex);
            throw new BusinessException(ErrorCode.FILE_DOWNLOAD_FAILED,
                    org.springframework.http.HttpStatus.BAD_GATEWAY, "文件读取失败，请稍后重试");
        }
    }

    public String presignedGetUrl(String objectName) {
        String bucket = properties.getStorage().getBucket();
        try {
            return minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                    .method(Method.GET)
                    .bucket(bucket)
                    .object(objectName)
                    .expiry((int) properties.getStorage().getPresignTtl().toSeconds(), TimeUnit.SECONDS)
                    .build());
        } catch (Exception ex) {
            log.error("Failed to create presigned URL: {}", objectName, ex);
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED,
                    org.springframework.http.HttpStatus.BAD_GATEWAY, "文件访问地址生成失败");
        }
    }
}