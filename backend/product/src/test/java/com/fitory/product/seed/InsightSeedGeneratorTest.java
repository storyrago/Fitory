package com.fitory.product.seed;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.product.domain.BusinessTime;
import com.fitory.product.domain.Category;
import com.fitory.product.domain.ProductStatus;
import com.fitory.product.seed.InsightSeedGenerator.HistoryRow;
import com.fitory.product.seed.InsightSeedGenerator.ProductInput;
import com.fitory.product.seed.InsightSeedGenerator.SalesRow;
import com.fitory.product.seed.InsightSeedGenerator.VariantInput;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

class InsightSeedGeneratorTest {

    static final LocalDate BASE = LocalDate.parse("2026-12-12");
    static final InsightSeedProperties PROPS = new InsightSeedProperties(BASE, "HYPOTHESIS",
            List.of(0.85, 0.80, 0.95, 1.00, 1.00, 0.95, 0.90, 0.90, 1.00, 1.05, 1.15, 1.25),
            List.of(1.60, 1.40, 1.25, 1.15, 1.10, 1.05, 1.00, 1.00),
            List.of(21, 35, 49, 70, 98),
            Map.of(10, 15, 20, 25, 30, 30, 40, 15, 50, 10, 60, 5),
            40, 0.7, 90, 7, 100, 6);

    final InsightSeedGenerator generator = new InsightSeedGenerator(PROPS, 20261130L);

    /** 2026-01-01부터 300일 사이에 출시한 상품. id로 출시일과 할인율이 정해진다. */
    static ProductInput input(long id, String subType, Category category, int discountRate, ProductStatus status) {
        Instant createdAt = Instant.parse("2026-01-01T00:00:00Z").plusSeconds((id * 7919 % 300) * 86400 + 3600);
        return new ProductInput(id, subType, category, 59000, discountRate, status, createdAt,
                List.of(new VariantInput(id * 10 + 1, "S", 20), new VariantInput(id * 10 + 2, "M", 0),
                        new VariantInput(id * 10 + 3, "L", 40)));
    }

    @Test
    void 소재_정보는_규칙을_따른다() {
        for (long id = 1; id <= 50; id++) {
            InsightSeedGenerator.Attributes coat = generator.attributes(input(id, "COAT", Category.OUTER, 0, ProductStatus.ON_SALE));
            InsightSeedGenerator.Attributes tee = generator.attributes(input(id, "SHORT_SLEEVE_TEE", Category.TOP, 0, ProductStatus.ON_SALE));

            assertThat(coat.materials().values().stream().mapToInt(Integer::intValue).sum()).isEqualTo(100);
            assertThat(coat.hasLining()).isNotNull();
            assertThat(coat.seasons()).isEqualTo(MaterialRules.of("COAT").seasons());
            assertThat(tee.hasLining()).isNull();
            assertThat(MaterialRules.of("SHORT_SLEEVE_TEE").thickness()).contains(tee.thickness());
        }
    }

    @Test
    void 가격_이력은_출시부터_이어지고_지금_가격으로_끝난다() {
        for (long id = 1; id <= 300; id++) {
            int rate = id % 3 == 0 ? 0 : (int) (5 + id % 60);
            ProductInput p = input(id, "SHIRT", Category.TOP, rate, ProductStatus.ON_SALE);

            List<HistoryRow> rows = generator.history(p);

            assertThat(rows.getFirst().from()).as("상품 %d", id).isEqualTo(p.createdAt());
            assertThat(rows.getLast().to()).isNull();
            assertThat(rows.getLast().discountRate()).isEqualTo(rate);
            for (int i = 0; i < rows.size(); i++) {
                HistoryRow row = rows.get(i);
                assertThat(row.listPrice()).isEqualTo(59000);
                assertThat(row.discountRate()).isBetween(0, 99);
                if (i + 1 < rows.size()) {
                    assertThat(row.to()).isEqualTo(rows.get(i + 1).from());
                    assertThat(row.from()).isBefore(row.to());
                }
            }
            if (rate > 0 && rows.size() > 1) {
                LocalDate start = BusinessTime.date(rows.getLast().from());
                assertThat(start).isBetween(BASE.minusDays(100), BASE.minusDays(7));
            }
        }
    }

    @Test
    void 판매량은_최근_90일_안에_있고_판매_중이면_최근_30일에_하나_이상_팔린다() {
        for (long id = 1; id <= 200; id++) {
            ProductInput p = input(id, "DENIM", Category.BOTTOM, 20, ProductStatus.ON_SALE);

            List<SalesRow> rows = generator.sales(p);

            LocalDate launch = BusinessTime.date(p.createdAt());
            LocalDate from = launch.isAfter(BASE.minusDays(89)) ? launch : BASE.minusDays(89);
            assertThat(rows).allMatch(r -> !r.date().isBefore(from) && !r.date().isAfter(BASE) && r.quantity() > 0);
            assertThat(rows.stream().filter(r -> !r.date().isBefore(BASE.minusDays(29))).mapToInt(SalesRow::quantity).sum())
                    .as("상품 %d", id).isPositive();
        }
    }

    @Test
    void 판매_중지_상품과_재고가_없는_상품은_판매량을_만들지_않는다() {
        assertThat(generator.sales(input(1, "DENIM", Category.BOTTOM, 20, ProductStatus.STOPPED))).isEmpty();
        ProductInput soldOut = new ProductInput(2, "DENIM", Category.BOTTOM, 59000, 20, ProductStatus.ON_SALE,
                Instant.parse("2026-03-01T00:00:00Z"), List.of(new VariantInput(21, "S", 0)));
        assertThat(generator.sales(soldOut)).isEmpty();
    }

    @Test
    void 같은_입력이면_같은_결과다() {
        ProductInput p = input(7, "KNIT", Category.TOP, 30, ProductStatus.ON_SALE);

        assertThat(generator.history(p)).isEqualTo(generator.history(p));
        assertThat(generator.sales(p)).isEqualTo(generator.sales(p));
        assertThat(generator.attributes(p)).isEqualTo(generator.attributes(p));
    }

    @Test
    void 포아송_난수의_평균은_람다에_가깝다() {
        Random r = new Random(1);
        double sum = 0;
        for (int i = 0; i < 20_000; i++) {
            sum += InsightSeedGenerator.poisson(r, 3.0);
        }
        assertThat(sum / 20_000).isBetween(2.9, 3.1);
        assertThat(InsightSeedGenerator.poisson(r, 0)).isZero();
    }
}
