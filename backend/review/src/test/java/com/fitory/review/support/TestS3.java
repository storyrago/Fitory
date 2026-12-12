package com.fitory.review.support;

import com.fitory.review.application.ReviewProperties;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.BucketAlreadyExistsException;
import software.amazon.awssdk.services.s3.model.BucketAlreadyOwnedByYouException;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;

/** 테스트에서 MinIO를 직접 다룬다. 버킷 만들기, 파일 넣기, 있는지 보기, 미리 서명한 주소로 PUT. */
public class TestS3 implements AutoCloseable {

    public static final String ACCESS_KEY = "minio-user";
    public static final String SECRET_KEY = "minio-password";
    public static final String BUCKET = "review-photos";
    public static final String PUBLIC_BASE_URL = "https://photos.test";

    private static final HttpClient HTTP = HttpClient.newHttpClient();

    private final String endpoint;
    private final S3Client client;

    public TestS3(String endpoint) {
        this.endpoint = endpoint;
        this.client = S3Client.builder()
                .endpointOverride(URI.create(endpoint))
                .region(Region.US_EAST_1)
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(ACCESS_KEY, SECRET_KEY)))
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build())
                .requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
                .responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED)
                .httpClientBuilder(UrlConnectionHttpClient.builder())
                .build();
    }

    public ReviewProperties.R2 r2() {
        return new ReviewProperties.R2(endpoint, "us-east-1", BUCKET, ACCESS_KEY, SECRET_KEY, PUBLIC_BASE_URL);
    }

    public void createBucket() {
        try {
            client.createBucket(b -> b.bucket(BUCKET));
        } catch (BucketAlreadyOwnedByYouException | BucketAlreadyExistsException ignored) {
            // 이미 있다
        }
    }

    public void put(String key, byte[] bytes, String contentType) {
        client.putObject(b -> b.bucket(BUCKET).key(key).contentType(contentType), RequestBody.fromBytes(bytes));
    }

    public boolean exists(String key) {
        try {
            client.headObject(b -> b.bucket(BUCKET).key(key));
            return true;
        } catch (NoSuchKeyException e) {
            return false;
        }
    }

    /** 브라우저처럼 미리 서명한 주소로 PUT한다. Content-Length는 HttpClient가 본문 길이로 붙인다. 응답 상태 코드를 돌려준다. */
    public static int upload(String url, byte[] bytes, String contentType) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .header("Content-Type", contentType)
                    .PUT(HttpRequest.BodyPublishers.ofByteArray(bytes))
                    .build();
            return HTTP.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
        } catch (IOException | InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public void close() {
        client.close();
    }
}
