package com.audionovelashero.api.media.config;

import java.net.URI;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

@Configuration
@EnableConfigurationProperties(S3StorageProperties.class)
public class S3Config {

    @Bean(destroyMethod = "close")
    public S3Client s3Client(S3StorageProperties props) {
        S3ClientBuilder builder = S3Client.builder()
                .credentialsProvider(credentialsProvider(props))
                .region(Region.of(props.region()))
                .serviceConfiguration(serviceConfiguration(props));

        if (hasEndpoint(props)) {
            builder.endpointOverride(URI.create(props.endpoint().trim()));
        }

        return builder.build();
    }

    @Bean(destroyMethod = "close")
    public S3Presigner s3Presigner(S3StorageProperties props) {
        S3Presigner.Builder builder = S3Presigner.builder()
                .credentialsProvider(credentialsProvider(props))
                .region(Region.of(props.region()))
                .serviceConfiguration(serviceConfiguration(props));

        if (hasEndpoint(props)) {
            builder.endpointOverride(URI.create(props.endpoint().trim()));
        }

        return builder.build();
    }

    private StaticCredentialsProvider credentialsProvider(S3StorageProperties props) {
        return StaticCredentialsProvider.create(
                AwsBasicCredentials.create(props.accessKey(), props.secretKey())
        );
    }

    private S3Configuration serviceConfiguration(S3StorageProperties props) {
        return S3Configuration.builder()
                .pathStyleAccessEnabled(props.pathStyleAccess())
                .build();
    }

    private boolean hasEndpoint(S3StorageProperties props) {
        return props.endpoint() != null && !props.endpoint().isBlank();
    }
}
