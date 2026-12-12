package com.fitory.review.infra.storage;

import com.fitory.review.application.ReviewProperties;
import com.fitory.review.application.photo.PhotoStorage;
import com.fitory.review.application.photo.PhotoStorageUnavailableException;
import com.fitory.review.application.photo.PresignedUpload;
import com.fitory.review.application.photo.StoredObject;
import java.net.URI;
import java.time.Duration;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;

/**
 * S3 API로 R2(테스트에서는 MinIO)를 쓴다. 미리 서명은 네트워크를 쓰지 않고, HEAD와 삭제만 R2에 묻는다.
 * R2와 MinIO 모두 버킷을 주소 경로에 넣는 방식(path-style)으로 부른다.
 */
public class S3PhotoStorage implements PhotoStorage, AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(S3PhotoStorage.class);

    private final S3Client client;
    private final S3Presigner presigner;
    private final String bucket;
    private final String publicBaseUrl;

    public S3PhotoStorage(ReviewProperties.R2 r2) {
        URI endpoint = URI.create(r2.endpoint());
        Region region = Region.of(r2.region());
        StaticCredentialsProvider credentials = StaticCredentialsProvider.create(
                AwsBasicCredentials.create(r2.accessKey(), r2.secretKey()));
        S3Configuration pathStyle = S3Configuration.builder().pathStyleAccessEnabled(true).build();
        this.client = S3Client.builder()
                .endpointOverride(endpoint)
                .region(region)
                .credentialsProvider(credentials)
                .serviceConfiguration(pathStyle)
                // SDK 2.30부터 기본으로 붙는 체크섬을 필요할 때만 붙인다. S3 호환 저장소마다 지원이 달라서다
                .requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
                .responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED)
                .httpClientBuilder(UrlConnectionHttpClient.builder()
                        .connectionTimeout(Duration.ofSeconds(2))
                        .socketTimeout(Duration.ofSeconds(5)))
                .build();
        this.presigner = S3Presigner.builder()
                .endpointOverride(endpoint)
                .region(region)
                .credentialsProvider(credentials)
                .serviceConfiguration(pathStyle)
                .build();
        this.bucket = r2.bucket();
        this.publicBaseUrl = r2.publicBaseUrl().endsWith("/")
                ? r2.publicBaseUrl().substring(0, r2.publicBaseUrl().length() - 1)
                : r2.publicBaseUrl();
    }

    @Override
    public PresignedUpload presignUpload(String objectKey, String contentType, long size, Duration ttl) {
        try {
            PutObjectRequest put = PutObjectRequest.builder()
                    .bucket(bucket).key(objectKey).contentType(contentType).contentLength(size).build();
            PresignedPutObjectRequest presigned = presigner.presignPutObject(
                    r -> r.signatureDuration(ttl).putObjectRequest(put));
            return new PresignedUpload(presigned.url().toString(), presigned.expiration());
        } catch (SdkException e) {
            throw unavailable("업로드 주소를 만들지 못했습니다", e);
        }
    }

    @Override
    public Optional<StoredObject> head(String objectKey) {
        try {
            HeadObjectResponse r = client.headObject(b -> b.bucket(bucket).key(objectKey));
            return Optional.of(new StoredObject(r.contentLength(), r.contentType()));
        } catch (NoSuchKeyException e) {
            return Optional.empty();
        } catch (S3Exception e) {
            if (e.statusCode() == 404) {
                return Optional.empty();
            }
            throw unavailable("사진을 확인하지 못했습니다: " + objectKey, e);
        } catch (SdkException e) {
            throw unavailable("사진을 확인하지 못했습니다: " + objectKey, e);
        }
    }

    @Override
    public void delete(String objectKey) {
        try {
            client.deleteObject(b -> b.bucket(bucket).key(objectKey));
        } catch (SdkException e) {
            throw unavailable("사진을 지우지 못했습니다: " + objectKey, e);
        }
    }

    @Override
    public String publicUrl(String objectKey) {
        return publicBaseUrl + "/" + objectKey;
    }

    @Override
    public void close() {
        presigner.close();
        client.close();
    }

    private static PhotoStorageUnavailableException unavailable(String message, SdkException e) {
        log.warn("R2 요청 실패. {}: {}", message, e.getMessage());
        return new PhotoStorageUnavailableException(message, e);
    }
}
