package com.fitory.product.insight;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.product.domain.BusinessTime;
import com.fitory.product.domain.ProductStatus;
import com.fitory.product.domain.Season;
import com.fitory.product.insight.DiscountReason.BrokenSizes;
import com.fitory.product.insight.DiscountReason.OffSeason;
import com.fitory.product.insight.ProductInsightSnapshot.SizeStock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DiscountReasonCalculatorTest {

    static final LocalDate TODAY = LocalDate.parse("2026-12-12");
    static final InsightProperties PROPS = new InsightProperties(
            new InsightProperties.LongDiscount(90, 28, 30),
            new InsightProperties.Overstock(30, 30, 30, 90),
            new InsightProperties.BrokenSizes(3));

    final DiscountReasonCalculator calculator = new DiscountReasonCalculator(PROPS);

    /** 판매 중, 할인 20%, 계절과 출시일과 사이즈만 정한다. 판매량 100, 이력은 출시일부터 20% 한 줄. */
    static ProductInsightSnapshot snapshot(Set<Season> seasons, String launch, List<SizeStock> sizes) {
        LocalDate launchDate = LocalDate.parse(launch);
        return new ProductInsightSnapshot(ProductStatus.ON_SALE, 20, launchDate, seasons, sizes, 100,
                List.of(new PricePeriod(BusinessTime.startOfDay(launchDate), null, 50000, 20)));
    }

    /** "S:3 M:0 L:2"처럼 쓴 사이즈 목록. */
    static List<SizeStock> sizes(String spec) {
        List<SizeStock> sizes = new ArrayList<>();
        for (String part : spec.split(" ")) {
            String[] kv = part.split(":");
            sizes.add(new SizeStock(kv[0], Integer.parseInt(kv[1])));
        }
        return sizes;
    }

    static ProductInsightSnapshot withStatus(ProductInsightSnapshot s, ProductStatus status, int discountRate) {
        return new ProductInsightSnapshot(status, discountRate, s.launchDate(), s.seasons(), s.sizes(), s.recentSales(),
                s.history());
    }

    @Test
    void 판매_중이고_할인_중이고_재고가_있어야_판단한다() {
        ProductInsightSnapshot s = snapshot(Set.of(Season.SUMMER), "2026-03-01", sizes("S:3 M:0 L:2"));

        assertThat(calculator.evaluable(s)).isTrue();
        assertThat(calculator.evaluable(withStatus(s, ProductStatus.STOPPED, 20))).isFalse();
        assertThat(calculator.evaluable(withStatus(s, ProductStatus.ON_SALE, 0))).isFalse();
        assertThat(calculator.evaluable(snapshot(Set.of(Season.SUMMER), "2026-03-01", sizes("S:0 M:0 L:0")))).isFalse();
    }

    @Test
    void 계절이_지났고_출시_뒤에_그_계절이_끝났으면_시즌_지남이다() {
        ProductInsightSnapshot s = snapshot(Set.of(Season.SUMMER, Season.SPRING), "2026-03-01", sizes("S:1 M:1 L:1"));

        assertThat(calculator.offSeason(TODAY, s))
                .contains(new OffSeason(List.of(Season.SPRING, Season.SUMMER), Season.WINTER));
    }

    @Test
    void 출시가_계절이_끝난_뒤라면_시즌_지남이_아니다() {
        // 여름이 8월 31일에 끝난 뒤 10월에 나온 여름 상품
        assertThat(calculator.offSeason(TODAY, snapshot(Set.of(Season.SUMMER), "2026-10-01", sizes("S:1 M:1 L:1"))))
                .isEmpty();
        // 계절의 마지막 날 출시는 그 계절을 겪은 것으로 본다
        assertThat(calculator.offSeason(TODAY, snapshot(Set.of(Season.SUMMER), "2026-08-31", sizes("S:1 M:1 L:1"))))
                .isPresent();
    }

    @Test
    void 지금_계절의_상품이거나_계절_정보가_없으면_시즌_지남이_아니다() {
        assertThat(calculator.offSeason(TODAY, snapshot(Set.of(Season.FALL, Season.WINTER), "2026-03-01", sizes("S:1 M:1 L:1"))))
                .isEmpty();
        assertThat(calculator.offSeason(TODAY, snapshot(Set.of(), "2026-03-01", sizes("S:1 M:1 L:1")))).isEmpty();
    }

    @Test
    void 가운데_사이즈가_품절이고_끝_사이즈가_남아_있으면_사이즈_빠짐이다() {
        assertThat(calculator.brokenSizes(snapshot(Set.of(), "2026-03-01", sizes("S:3 M:0 L:0 XL:2"))))
                .contains(new BrokenSizes(List.of("M", "L"), List.of("S", "XL")));
        assertThat(calculator.brokenSizes(snapshot(Set.of(), "2026-03-01", sizes("S:0 M:0 L:4"))))
                .contains(new BrokenSizes(List.of("S", "M"), List.of("L")));
    }

    @Test
    void 사이즈_빠짐이_아닌_경우() {
        // 사이즈가 둘뿐
        assertThat(calculator.brokenSizes(snapshot(Set.of(), "2026-03-01", sizes("S:3 M:0")))).isEmpty();
        // FREE는 세지 않는다
        assertThat(calculator.brokenSizes(snapshot(Set.of(), "2026-03-01", sizes("FREE:0 S:3 M:0")))).isEmpty();
        // 가운데는 다 있고 끝 하나만 품절
        assertThat(calculator.brokenSizes(snapshot(Set.of(), "2026-03-01", sizes("S:0 M:3 L:3")))).isEmpty();
        // 첫 사이즈와 끝 사이즈가 모두 품절
        assertThat(calculator.brokenSizes(snapshot(Set.of(), "2026-03-01", sizes("S:0 M:0 L:3 XL:0")))).isEmpty();
    }
}
