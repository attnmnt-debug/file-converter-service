package com.example.fileconverterservice.service;


import io.minio.*;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

@Service
@RequiredArgsConstructor
@Slf4j
public class MinioStorageService {

    private final MinioClient minioClient;

    @Getter
    @Value("${minio.output-bucket}")
    private String outputBucket;

    @PostConstruct
    public void ensureOutputBucketExists() {
        try {
            boolean exists = minioClient.bucketExists(
                    BucketExistsArgs.builder().bucket(outputBucket).build()
            );
            if (!exists) {
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(outputBucket).build());
                log.info("Создан бакет в MinIO: {}", outputBucket);
            }
        } catch (Exception e) {
            throw new IllegalStateException("Ошибка проверки/создания бакета в MinIO: " + outputBucket, e);
        }
    }

    public byte[] downloadFile(String bucket, String objectKey) {
        try (InputStream stream = minioClient.getObject(
                GetObjectArgs.builder()
                        .bucket(bucket)
                        .object(objectKey)
                        .build()
        )) {
            return stream.readAllBytes();
        } catch (Exception e) {
            throw new RuntimeException("Не удалось скачать файл из MinIO: " + bucket + "/" + objectKey, e);
        }
    }

    public void uploadPfd(String objectKey, byte[] pdfBytes) {
        try (ByteArrayInputStream stream = new ByteArrayInputStream(pdfBytes)) {
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(outputBucket)
                            .object(objectKey)
                            .stream(stream, pdfBytes.length, -1)
                            .contentType("application/pdf")
                            .build()
            );
            log.info("PDF успешно загружен в MinIO: {}/{}", outputBucket, objectKey);
        } catch (Exception e) {
            throw new RuntimeException("Не удалось загрузить PFD в MinIO" + outputBucket + "/" + objectKey, e);
        }
    }

}
