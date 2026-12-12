package com.fitory.review.infra.storage;

import com.fitory.review.application.ReviewProperties;
import com.fitory.review.application.photo.PhotoStorage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PhotoStorageConfig {

    private static final Logger log = LoggerFactory.getLogger(PhotoStorageConfig.class);

    @Bean
    PhotoStorage photoStorage(ReviewProperties props) {
        return create(props.r2());
    }

    /** R2 값이 모두 있으면 S3 클라이언트, 하나라도 비면 모든 사진 요청을 503으로 돌리는 구현. */
    static PhotoStorage create(ReviewProperties.R2 r2) {
        if (!r2.configured()) {
            log.warn("R2 설정이 비어 있습니다. 사진 없는 후기만 쓸 수 있고 사진 관련 요청은 503을 돌려줍니다");
            return new UnconfiguredPhotoStorage();
        }
        return new S3PhotoStorage(r2);
    }
}
