package com.example.springboottermendassignment.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

import java.net.URI;

@Configuration
public class B2Config {

    @Bean
    public S3Client buildS3Client(
        @Value("${b2.endpoint}") String endpoint,
        @Value("${b2.region}") String region,
        @Value("${b2.key-id}") String keyId,
        @Value("${b2.application-key}") String applicationKey
        ) {
        return S3Client.builder()
            .endpointOverride(URI.create(endpoint))
            .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(keyId, applicationKey)))
            .region(Region.of(region))
            .build();
    }
}
