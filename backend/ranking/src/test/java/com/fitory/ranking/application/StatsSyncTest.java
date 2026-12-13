package com.fitory.ranking.application;

import static com.fitory.ranking.support.RankingTestData.stat;
import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.ranking.application.product.ProductStatsRow;
import com.fitory.ranking.application.review.ReviewStatsRow;
import com.fitory.ranking.domain.Category;
import com.fitory.ranking.domain.ProductStat;
import com.fitory.ranking.domain.ProductStatRepository;
import com.fitory.ranking.domain.RatingBaseline;
import com.fitory.ranking.support.IntegrationTest;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class StatsSyncTest extends IntegrationTest {

    private static final LocalDate DAY = LocalDate.parse("2026-12-01");

    @Autowired
    StatsSyncService sync;

    @Autowired
    ProductStatRepository stats;

    @Test
    void 받은_통계로_통째로_바꾸고_후기_통계를_합친다() {
        stat(jdbc, 99, "SHIRT", 7);
        products.stats(new ProductStatsRow(1, Category.TOP, "HOODIE", DAY, 10),
                new ProductStatsRow(2, Category.OUTER, "COAT", DAY, 0));
        // 7번은 판매 중이 아니라 product 통계에 없다. 그 후기는 쓰지 않는다
        reviews.stats(new ReviewStatsRow(1, 2, 9), new ReviewStatsRow(7, 1, 1));

        assertThat(sync.syncOnce()).isTrue();

        assertThat(stats.findAll()).containsExactly(
                new ProductStat(1, Category.TOP, "HOODIE", DAY, 10, 2, 9),
                new ProductStat(2, Category.OUTER, "COAT", DAY, 0, 0, 0));
        // 후기가 있는 상품은 1번뿐: C = 9 / 2 = 4.50, m = 2
        assertThat(stats.baseline()).hasValueSatisfying(b -> {
            assertThat(b.meanRating()).isEqualByComparingTo("4.50");
            assertThat(b.priorCount()).isEqualTo(2);
        });
    }

    @Test
    void 후기가_없으면_기준값은_4점과_1이다() {
        products.stats(new ProductStatsRow(1, Category.TOP, "HOODIE", DAY, 10));

        sync.syncOnce();

        assertThat(stats.baseline()).hasValue(new RatingBaseline(new BigDecimal("4.00"), 1));
    }

    @Test
    void product가_응답하지_않으면_이전_데이터를_그대로_둔다() {
        products.stats(new ProductStatsRow(1, Category.TOP, "HOODIE", DAY, 10));
        sync.syncOnce();
        products.stats(new ProductStatsRow(2, Category.TOP, "HOODIE", DAY, 3));
        products.down(true);

        assertThat(sync.syncOnce()).isFalse();

        assertThat(stats.findAll()).extracting(ProductStat::productId).containsExactly(1L);
    }

    @Test
    void review가_응답하지_않으면_이전_데이터를_그대로_둔다() {
        products.stats(new ProductStatsRow(1, Category.TOP, "HOODIE", DAY, 10));
        sync.syncOnce();
        products.stats(new ProductStatsRow(2, Category.TOP, "HOODIE", DAY, 3));
        reviews.down(true);

        assertThat(sync.syncOnce()).isFalse();

        assertThat(stats.findAll()).extracting(ProductStat::productId).containsExactly(1L);
    }

    @Test
    void 한_번도_성공하지_못했으면_기준값이_없다() {
        products.down(true);

        sync.syncOnce();

        assertThat(stats.baseline()).isEmpty();
    }
}
