package com.fitory.ranking.application;

import com.fitory.ranking.application.product.ProductStatsRow;
import com.fitory.ranking.application.product.ProductUnavailableException;
import com.fitory.ranking.application.review.ReviewStatsRow;
import com.fitory.ranking.application.review.ReviewUnavailableException;
import com.fitory.ranking.domain.ProductStat;
import com.fitory.ranking.domain.ProductStatRepository;
import com.fitory.ranking.domain.RatingBaseline;
import com.fitory.ranking.infra.client.ProductClient;
import com.fitory.ranking.infra.client.ReviewClient;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * product와 review에서 통계를 받아 product_stats와 rating_baseline을 바꾼다(설계서 6장).
 * 판매량을 주문 이벤트로 세지 않는 이유는 설계서 2.3. 여러 인스턴스가 겹쳐 돌아도 결과가 같아 막지 않는다.
 */
@Service
public class StatsSyncService {

    private static final Logger log = LoggerFactory.getLogger(StatsSyncService.class);

    private final ProductClient products;
    private final ReviewClient reviews;
    private final ProductStatRepository stats;
    private final Clock clock;

    public StatsSyncService(ProductClient products, ReviewClient reviews, ProductStatRepository stats, Clock clock) {
        this.products = products;
        this.reviews = reviews;
        this.stats = stats;
        this.clock = clock;
    }

    /** 둘 다 받으면 바꾸고 true. 하나라도 받지 못하면 이전 데이터를 그대로 두고 false. 다음 주기에 다시 한다. */
    public boolean syncOnce() {
        List<ProductStatsRow> productRows;
        List<ReviewStatsRow> reviewRows;
        try {
            productRows = products.stats();
            reviewRows = reviews.stats();
        } catch (ProductUnavailableException | ReviewUnavailableException e) {
            log.warn("통계를 받지 못해 이전 데이터로 응답합니다: {}", e.getMessage());
            return false;
        }
        Map<Long, ReviewStatsRow> reviewByProduct = reviewRows.stream()
                .collect(Collectors.toMap(ReviewStatsRow::productId, Function.identity(), (a, b) -> a));
        List<ProductStat> merged = productRows.stream()
                .map(p -> {
                    ReviewStatsRow r = reviewByProduct.get(p.productId());
                    return new ProductStat(p.productId(), p.category(), p.subType(), p.launchedAt(), p.sales30d(),
                            r == null ? 0 : r.count(), r == null ? 0 : r.ratingSum());
                })
                .toList();
        stats.replaceAll(merged, RatingBaseline.from(merged), clock.instant());
        log.info("상품 통계 {}개로 바꿨습니다", merged.size());
        return true;
    }
}
