package com.fitory.product.search;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param readTimeout 검색 요청의 응답 제한 시간
 * @param bulkTimeout 색인과 인덱스 관리 요청의 응답 제한 시간
 * @param jobsEnabled false면 색인 작업과 재색인을 돌리지 않는다
 */
@ConfigurationProperties("fitory.search")
public record SearchProperties(String url, Duration connectTimeout, Duration readTimeout, Duration bulkTimeout,
                               boolean jobsEnabled, Duration syncDelay, int syncBatchSize, int rebuildBatchSize,
                               Duration checkInterval) {
}
