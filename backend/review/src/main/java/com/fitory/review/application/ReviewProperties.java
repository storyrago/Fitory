package com.fitory.review.application;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

/** application.yml의 review.* 값. events와 outbox는 각자의 설정 레코드가 읽는다. */
@ConfigurationProperties("review")
public record ReviewProperties(int pageSize, Content content, Photo photo, R2 r2) {

    public record Content(int minLength, int maxLength) {
    }

    public record Photo(int maxCount, DataSize maxBytes, List<String> allowedTypes, Duration uploadUrlTtl,
                        Duration orphanTtl, Duration cleanupDelay, int cleanupBatchSize) {
    }

    /** Cloudflare R2(S3 API). 값은 .env에서 온다. */
    public record R2(String endpoint, String region, String bucket, String accessKey, String secretKey,
                     String publicBaseUrl) {

        /** 사진에 필요한 값이 모두 있다. region은 기본값(auto)이 있어 보지 않는다. */
        public boolean configured() {
            return filled(endpoint) && filled(bucket) && filled(accessKey) && filled(secretKey) && filled(publicBaseUrl);
        }

        private static boolean filled(String s) {
            return s != null && !s.isBlank();
        }
    }
}
