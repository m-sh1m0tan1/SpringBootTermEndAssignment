package com.example.springboottermendassignment.repository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.util.UUID;

@Repository
public class FileStorageRepository {
    private final S3Client s3Client;
    private final String bucketName;

    public FileStorageRepository(S3Client s3Client, @Value("${b2.bucket}") String bucketName) {
        this.s3Client = s3Client;
        this.bucketName = bucketName;
    }


    public String save(byte[] data) {
        String uuidKey = UUID.randomUUID().toString();
        PutObjectRequest request = PutObjectRequest.builder()
            .bucket(bucketName).key(uuidKey).build();
        s3Client.putObject(request, RequestBody.fromBytes(data));
        return uuidKey;
    }

    public byte[] load(String key) {
        GetObjectRequest request = GetObjectRequest.builder()
            .bucket(bucketName).key(key).build();
        return s3Client.getObjectAsBytes(request).asByteArray();
    }

    public void delete(String key) {
        DeleteObjectRequest request = DeleteObjectRequest.builder()
            .bucket(bucketName).key(key).build();
        s3Client.deleteObject(request);
    }

}
