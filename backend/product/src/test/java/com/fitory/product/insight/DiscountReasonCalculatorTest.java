package com.fitory.product.insight;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.product.domain.BusinessTime;
import com.fitory.product.domain.ProductStatus;
import com.fitory.product.domain.Season;
import com.fitory.product.insight.DiscountReason.BrokenSizes;
import com.fitory.product.insight.DiscountReason.LongDiscount;
import com.fitory.product.insight.DiscountReason.OffSeason;
import com.fitory.product.insight.DiscountReason.Overstock;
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

    static ProductInsightSnapshot withSales(ProductInsightSnapshot s, int recentSales) {
        return new ProductInsightSnapshot(s.status(), s.discountRate(), s.launchDate(), s.seasons(), s.sizes(),
                recentSales, s.history());
    }

    static ProductInsightSnapshot withHistory(ProductInsightSnapshot s, List<PricePeriod> history) {
        return new ProductInsightSnapshot(s.status(), s.discountRate(), s.launchDate(), s.seasons(), s.sizes(),
                s.recentSales(), history);
    }

    /** 서울 날짜 자정에 시작하는 가격 구간. to가 null이면 열린 구간. */
    static PricePeriod period(String from, String to, int discountRate) {
        return new PricePeriod(BusinessTime.startOfDay(LocalDate.parse(from)),
                to == null ? null : BusinessTime.startOfDay(LocalDate.parse(to)), 50000, discountRate);
    }

    /** 오늘에서 n일 전 날짜 문자열. */
    static String daysAgo(int n) {
        return TODAY.minusDays(n).toString();
    }

    @Test
    void 판매_속도로_비교_일수_안에_다_팔지_못하면_재고_정리다() {
        // 겨울 상품, 12월 12일: 겨울이 끝날 때까지 79일. 240벌을 30일에 45벌씩 팔면 160일분
        ProductInsightSnapshot s = withSales(snapshot(Set.of(Season.WINTER), "2026-10-01",
                sizes("S:80 M:80 L:80")), 45);

        assertThat(calculator.overstock(TODAY, s)).contains(new Overstock(240, 45, 160, 79, Season.WINTER));
    }

    @Test
    void 재고_정리의_경계() {
        // 재고 × 30 = 비교 일수 × 판매면 아니다: 79 × 30 = 79 × 30
        assertThat(calculator.overstock(TODAY, withSales(snapshot(Set.of(Season.WINTER), "2026-10-01",
                sizes("S:79")), 30))).isEmpty();
        assertThat(calculator.overstock(TODAY, withSales(snapshot(Set.of(Season.WINTER), "2026-10-01",
                sizes("S:80")), 30))).contains(new Overstock(80, 30, 80, 79, Season.WINTER));
        // 재고 29벌은 보지 않는다
        assertThat(calculator.overstock(TODAY, withSales(snapshot(Set.of(Season.WINTER), "2026-10-01",
                sizes("S:29")), 0))).isEmpty();
        // 출시 29일째는 보지 않고 30일째부터 본다
        assertThat(calculator.overstock(TODAY, withSales(snapshot(Set.of(), daysAgo(29), sizes("S:100")), 0))).isEmpty();
        assertThat(calculator.overstock(TODAY, withSales(snapshot(Set.of(), daysAgo(30), sizes("S:100")), 0))).isPresent();
    }

    @Test
    void 판매가_없으면_며칠분인지는_null이다() {
        assertThat(calculator.overstock(TODAY, withSales(snapshot(Set.of(Season.WINTER), "2026-10-01",
                sizes("S:60 M:60")), 0))).contains(new Overstock(120, 0, null, 79, Season.WINTER));
    }

    @Test
    void 사계절_상품이나_계절_밖이면_기본_비교_일수_90일이다() {
        Set<Season> all = Set.of(Season.SPRING, Season.SUMMER, Season.FALL, Season.WINTER);
        assertThat(calculator.overstock(TODAY, withSales(snapshot(all, "2026-03-01", sizes("S:100")), 30)))
                .contains(new Overstock(100, 30, 100, 90, null));
        assertThat(calculator.overstock(TODAY, withSales(snapshot(Set.of(Season.SUMMER), "2026-03-01",
                sizes("S:100")), 30))).contains(new Overstock(100, 30, 100, 90, null));
    }

    @Test
    void 이어지는_상품_계절이_끝날_때까지를_비교_일수로_쓴다() {
        // 가을·겨울 상품을 10월 1일에 보면 겨울이 끝나는 2027-02-28까지 151일
        LocalDate oct1 = LocalDate.parse("2026-10-01");
        assertThat(calculator.overstock(oct1, withSales(snapshot(Set.of(Season.FALL, Season.WINTER), "2026-08-01",
                sizes("S:200")), 30))).contains(new Overstock(200, 30, 200, 151, Season.WINTER));
        // 윤년: 2027-12-12의 겨울 상품은 2028-02-29까지 80일
        LocalDate leap = LocalDate.parse("2027-12-12");
        assertThat(calculator.overstock(leap, withSales(snapshot(Set.of(Season.WINTER), "2027-10-01",
                sizes("S:200")), 30))).contains(new Overstock(200, 30, 200, 80, Season.WINTER));
    }

    @Test
    void 최근_90일_중_정가일이_28일보다_적으면_상시_할인이다() {
        ProductInsightSnapshot base = snapshot(Set.of(), "2026-01-01", sizes("S:1 M:1 L:1"));

        // 90일 창: 오늘 포함 89일 전부터. 정가 27일
        ProductInsightSnapshot full27 = withHistory(base, List.of(
                period("2026-01-01", daysAgo(62), 0), period(daysAgo(62), null, 30)));
        ProductInsightSnapshot full28 = withHistory(base, List.of(
                period("2026-01-01", daysAgo(61), 0), period(daysAgo(61), null, 30)));

        assertThat(calculator.longDiscount(TODAY, full27)).contains(new LongDiscount(90, 27));
        assertThat(calculator.longDiscount(TODAY, full28)).isEmpty();
    }

    @Test
    void 이력이_짧으면_창을_줄이고_30일보다_짧으면_판단하지_않는다() {
        ProductInsightSnapshot base = snapshot(Set.of(), daysAgo(29), sizes("S:1 M:1 L:1"));

        assertThat(calculator.longDiscount(TODAY, withHistory(base, List.of(period(daysAgo(28), null, 30)))))
                .isEmpty();
        assertThat(calculator.longDiscount(TODAY, withHistory(base, List.of(period(daysAgo(29), null, 30)))))
                .contains(new LongDiscount(30, 0));
        // 30일 창의 기준은 28 × 30 / 90 = 9.33일. 정가 9일은 상시 할인, 10일은 아니다
        assertThat(calculator.longDiscount(TODAY, withHistory(base, List.of(
                period(daysAgo(29), daysAgo(20), 0), period(daysAgo(20), null, 30)))))
                .contains(new LongDiscount(30, 9));
        assertThat(calculator.longDiscount(TODAY, withHistory(base, List.of(
                period(daysAgo(29), daysAgo(19), 0), period(daysAgo(19), null, 30))))).isEmpty();
    }

    @Test
    void 하루_중_한_번이라도_정가였으면_정가일이다() {
        ProductInsightSnapshot base = snapshot(Set.of(), "2026-01-01", sizes("S:1 M:1 L:1"));
        // 정오에 끝난 정가 구간은 그날까지 정가일로 센다
        Instant noon = BusinessTime.startOfDay(TODAY.minusDays(70)).plusSeconds(12 * 3600);
        ProductInsightSnapshot s = withHistory(base, List.of(
                new PricePeriod(BusinessTime.startOfDay(LocalDate.parse("2026-01-01")), noon, 50000, 0),
                new PricePeriod(noon, null, 50000, 30)));

        // 창은 89일 전부터, 정가일은 89일 전 ~ 70일 전 = 20일
        assertThat(calculator.longDiscount(TODAY, s)).contains(new LongDiscount(90, 20));
    }

    @Test
    void 사유는_정해진_순서로_모두_붙고_판단_대상이_아니면_비어_있다() {
        ProductInsightSnapshot s = withHistory(withSales(snapshot(Set.of(Season.SUMMER), "2026-03-01",
                sizes("S:50 M:0 L:50")), 0), List.of(period("2026-03-01", null, 30)));

        List<DiscountReason> reasons = calculator.reasons(TODAY, s);

        assertThat(reasons).extracting(r -> r.getClass().getSimpleName())
                .containsExactly("OffSeason", "Overstock", "BrokenSizes", "LongDiscount");
        assertThat(calculator.reasons(TODAY, withStatus(s, ProductStatus.STOPPED, 30))).isEmpty();
    }
}
