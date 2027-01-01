package com.finsight.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;

import java.time.Duration;
import java.time.Instant;

@Service
public class S3StorageService {

    private static final Duration UPLOAD_URL_DURATION = Duration.ofMinutes(10);

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;
    private final String bucketName;

    public S3StorageService(
            S3Client s3Client,
            S3Presigner s3Presigner,
            @Value("${finsight.storage.s3.bucket:}") String bucketName
    ) {
        this.s3Client = s3Client;
        this.s3Presigner = s3Presigner;
        this.bucketName = bucketName;
    }

    public PresignedUpload createPutUploadUrl(
            String objectKey,
            String contentType
    ) {
        ensureBucketConfigured();

        PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(objectKey)
                .contentType(contentType)
                .build();

        PutObjectPresignRequest presignRequest =
                PutObjectPresignRequest.builder()
                        .signatureDuration(UPLOAD_URL_DURATION)
                        .putObjectRequest(putObjectRequest)
                        .build();

        var presignedRequest =
                s3Presigner.presignPutObject(presignRequest);

        return new PresignedUpload(
                presignedRequest.url().toString(),
                presignedRequest.expiration()
        );
    }

    public ObjectMetadata getObjectMetadata(String objectKey) {
        ensureBucketConfigured();

        var response = s3Client.headObject(
                HeadObjectRequest.builder()
                        .bucket(bucketName)
                        .key(objectKey)
                        .build()
        );

        return new ObjectMetadata(
                response.contentLength(),
                response.contentType()
        );
    }

    private void ensureBucketConfigured() {
        if (bucketName == null || bucketName.isBlank()) {
            throw new IllegalStateException(
                    "S3 bucket is not configured. Set AWS_S3_BUCKET."
            );
        }
    }

    public record PresignedUpload(String url, Instant expiresAt) {
    }

    public record ObjectMetadata(Long fileSizeBytes, String contentType) {
    }

    public byte[] downloadObject(String objectKey) {
        ensureBucketConfigured();

        return s3Client.getObjectAsBytes(
                GetObjectRequest.builder()
                        .bucket(bucketName)
                        .key(objectKey)
                        .build()
        ).asByteArray();
    }
}