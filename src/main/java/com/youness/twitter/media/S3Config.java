package com.youness.twitter.media;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.BucketAlreadyExistsException;
import software.amazon.awssdk.services.s3.model.BucketAlreadyOwnedByYouException;

import java.net.URI;

@Configuration
public class S3Config {

    @Bean
    S3Client s3Client(@Value("${app.media.endpoint}") String endpoint,
                      @Value("${app.media.access-key}") String accessKey,
                      @Value("${app.media.secret-key}") String secretKey) {
        return S3Client.builder()
                .endpointOverride(URI.create(endpoint))
                .region(Region.US_EAST_1)
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(accessKey, secretKey)))
                .forcePathStyle(true)     // http://host/bucket/key, needed for local servers
                .build();
    }

    @Bean
    ApplicationRunner createMediaBucket(S3Client s3, @Value("${app.media.bucket}") String bucket) {
        return args -> {
            try {
                s3.createBucket(b -> b.bucket(bucket));
            } catch (BucketAlreadyOwnedByYouException | BucketAlreadyExistsException ignored) {
                // already there
            }
        };
    }
}