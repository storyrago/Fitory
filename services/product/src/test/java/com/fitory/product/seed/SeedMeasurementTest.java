package com.fitory.product.seed;

import static com.fitory.product.domain.MeasurementItem.CHEST;
import static com.fitory.product.domain.MeasurementItem.HEM;
import static com.fitory.product.domain.MeasurementItem.HIP;
import static com.fitory.product.domain.MeasurementItem.SHOULDER;
import static com.fitory.product.domain.MeasurementItem.THIGH;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.fitory.product.domain.Category;
import com.fitory.product.domain.CodeTable;
import com.fitory.product.domain.Fit;
import com.fitory.product.domain.MeasurementItem;
import com.fitory.product.domain.ProductDraft;
import com.fitory.product.domain.ShoulderType;
import com.fitory.product.domain.Silhouette;
import com.fitory.product.domain.VariantDraft;
import com.fitory.product.support.IntegrationTest;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * 시드 실측이 사이즈 추천의 계산 규칙(설계서 6.3, 11장)과 맞는지 본다. 기본 설정(600개)으로 만든 상품 전체를 쓴다.
 * 평균은 기준 사이즈(L, 100, 32)의 값으로 잰다.
 */
class SeedMeasurementTest extends IntegrationTest {

    /** 사이즈 목록의 네 번째 칸. 핏과 세부 유형의 차이는 이 사이즈에서 규칙 값 그대로다. */
    private static final Set<String> ANCHOR_LABELS = Set.of("L", "100", "32");
    private static final List<String> CLOSED_TOPS =
            List.of("SHORT_SLEEVE_TEE", "LONG_SLEEVE_TEE", "SWEATSHIRT", "HOODIE", "KNIT");

    @Autowired
    CodeTable codes;

    private List<ProductDraft> generated() {
        SeedGenerator generator = new SeedGenerator(codes, 20261130L, 30, 600);
        return LongStream.rangeClosed(1, 600).mapToObj(generator::product).toList();
    }

    /** 조건에 맞는 상품의 기준 사이즈 실측 평균. 해당 상품이 없으면 테스트가 실패한다. */
    private double average(List<ProductDraft> products, Predicate<ProductDraft> filter, MeasurementItem item) {
        List<Double> values = new ArrayList<>();
        for (ProductDraft p : products) {
            if (!filter.test(p)) {
                continue;
            }
            for (VariantDraft v : p.variants()) {
                if (ANCHOR_LABELS.contains(v.sizeLabel())) {
                    values.add(v.measurements().get(item).doubleValue());
                }
            }
        }
        assertThat(values).as("기준 사이즈가 있는 상품").isNotEmpty();
        return values.stream().mapToDouble(Double::doubleValue).average().orElseThrow();
    }

    private double chest(List<ProductDraft> products, String subType, Fit fit) {
        return average(products, p -> p.subType().equals(subType) && p.fit() == fit, CHEST);
    }

    @Test
    void 같은_세부_유형과_사이즈에서_핏_단계_사이_가슴_차이는_추천_규칙과_같다() {
        List<ProductDraft> all = generated();
        List<String> subTypes = new ArrayList<>(CLOSED_TOPS);
        subTypes.add("SHIRT");
        for (String subType : subTypes) {
            double slim = chest(all, subType, Fit.SLIM);
            double regular = chest(all, subType, Fit.REGULAR);
            double semiOver = chest(all, subType, Fit.SEMI_OVER);
            double over = chest(all, subType, Fit.OVER);

            assertThat(regular - slim).as(subType + " SLIM→REGULAR").isCloseTo(2.5, within(1.0));
            assertThat(semiOver - regular).as(subType + " REGULAR→SEMI_OVER").isCloseTo(4.5, within(1.0));
            assertThat(over - semiOver).as(subType + " SEMI_OVER→OVER").isCloseTo(5.0, within(1.0));
            assertThat(over - regular).as(subType + " REGULAR→OVER").isCloseTo(9.5, within(1.0));
        }
    }

    @Test
    void 같은_상품_구성이면_브랜드에_따른_가슴_차이는_0_5cm를_넘지_않는다() {
        List<ProductDraft> tees = generated().stream()
                .filter(p -> p.subType().equals("SHORT_SLEEVE_TEE") && p.fit() == Fit.REGULAR).toList();
        List<Double> values = new ArrayList<>();
        for (ProductDraft p : tees) {
            p.variants().stream().filter(v -> ANCHOR_LABELS.contains(v.sizeLabel()))
                    .forEach(v -> values.add(v.measurements().get(CHEST).doubleValue()));
        }
        double max = values.stream().mapToDouble(Double::doubleValue).max().orElseThrow();
        double min = values.stream().mapToDouble(Double::doubleValue).min().orElseThrow();

        assertThat(values).hasSizeGreaterThan(1);
        assertThat(max - min).isLessThanOrEqualTo(1.0);
    }

    @Test
    void 앞이_막힌_상의는_같은_핏과_사이즈에서_가슴이_거의_같고_셔츠는_6cm_크다() {
        List<ProductDraft> all = generated();
        for (Fit fit : Fit.values()) {
            double tee = chest(all, "SHORT_SLEEVE_TEE", fit);
            for (String subType : CLOSED_TOPS) {
                assertThat(chest(all, subType, fit)).as(subType + " " + fit).isCloseTo(tee, within(1.0));
            }
            assertThat(chest(all, "SHIRT", fit) - tee).as("SHIRT " + fit).isCloseTo(6.0, within(1.0));
        }
    }

    @Test
    void 일반_어깨_상의의_어깨너비는_세부_유형이_달라도_비슷하고_드롭숄더는_넓다() {
        List<ProductDraft> tops = generated().stream().filter(p -> p.category() == Category.TOP).toList();
        double tee = average(tops, p -> p.subType().equals("SHORT_SLEEVE_TEE") && p.fit() == Fit.REGULAR, SHOULDER);
        for (String subType : List.of("SWEATSHIRT", "HOODIE", "KNIT", "LONG_SLEEVE_TEE", "SHIRT")) {
            assertThat(average(tops, p -> p.subType().equals(subType) && p.fit() == Fit.REGULAR, SHOULDER))
                    .as(subType).isCloseTo(tee, within(2.5));
        }
        for (Fit fit : List.of(Fit.SEMI_OVER, Fit.OVER)) {
            double normal = average(tops, p -> p.fit() == fit && p.shoulderType() == ShoulderType.NORMAL, SHOULDER);
            double drop = average(tops, p -> p.fit() == fit && p.shoulderType() == ShoulderType.DROP, SHOULDER);
            assertThat(drop - normal).as("DROP - NORMAL " + fit).isGreaterThan(3.0);
        }
    }

    /** 세부 유형, 핏, 사이즈가 같은 두 실루엣 상품의 실측 차이(first − second). 브랜드 편차만 남는다. */
    private List<Double> differences(List<ProductDraft> bottoms, Silhouette first, Silhouette second,
                                     MeasurementItem item) {
        List<Double> differences = new ArrayList<>();
        for (ProductDraft a : bottoms) {
            if (a.silhouette() != first) {
                continue;
            }
            for (ProductDraft b : bottoms) {
                if (b.silhouette() != second || !b.subType().equals(a.subType()) || b.fit() != a.fit()) {
                    continue;
                }
                for (VariantDraft va : a.variants()) {
                    b.variants().stream().filter(vb -> vb.sizeLabel().equals(va.sizeLabel()))
                            .forEach(vb -> differences.add(va.measurements().get(item).doubleValue()
                                    - vb.measurements().get(item).doubleValue()));
                }
            }
        }
        assertThat(differences).as(first + " 대 " + second + " 비교 쌍").isNotEmpty();
        return differences;
    }

    private double mean(List<Double> values) {
        return values.stream().mapToDouble(Double::doubleValue).average().orElseThrow();
    }

    @Test
    void 바지_실측은_실루엣에_따라_다르다() {
        List<ProductDraft> bottoms = generated().stream().filter(p -> p.category() == Category.BOTTOM).toList();

        // 벌룬은 허벅지와 엉덩이가 넓다
        assertThat(differences(bottoms, Silhouette.BALLOON, Silhouette.STRAIGHT, THIGH)).allMatch(d -> d > 0);
        assertThat(mean(differences(bottoms, Silhouette.BALLOON, Silhouette.STRAIGHT, HIP))).isGreaterThan(2.0);
        // 테이퍼드와 조거는 밑단이 좁고 부츠컷은 넓다
        assertThat(differences(bottoms, Silhouette.TAPERED, Silhouette.STRAIGHT, HEM)).allMatch(d -> d < 0);
        assertThat(differences(bottoms, Silhouette.JOGGER, Silhouette.STRAIGHT, HEM)).allMatch(d -> d < 0);
        // 조거가 테이퍼드보다 1.5cm 더 좁다. 브랜드 편차(±1)와 겹칠 수 있어 평균으로 본다
        assertThat(mean(differences(bottoms, Silhouette.JOGGER, Silhouette.TAPERED, HEM))).isLessThan(-0.5);
        assertThat(differences(bottoms, Silhouette.BOOTCUT, Silhouette.STRAIGHT, HEM)).allMatch(d -> d > 0);
        // 허벅지는 테이퍼드와 스트레이트가 같은 범위다
        assertThat(mean(differences(bottoms, Silhouette.TAPERED, Silhouette.STRAIGHT, THIGH)))
                .isCloseTo(0.0, within(1.0));
    }

    @Test
    void 슬랙스와_면바지의_벌룬은_열에_하나를_넘지_않는다() {
        List<ProductDraft> bottoms = generated().stream().filter(p -> p.category() == Category.BOTTOM).toList();
        for (String subType : List.of("SLACKS", "COTTON_PANTS")) {
            List<ProductDraft> products = bottoms.stream().filter(p -> p.subType().equals(subType)).toList();
            long balloons = products.stream().filter(p -> p.silhouette() == Silhouette.BALLOON).count();

            assertThat(products).isNotEmpty();
            assertThat(balloons * 10).as(subType).isLessThanOrEqualTo(products.size());
        }
    }

    @Test
    void 모든_실측값은_0_5cm_단위의_양수다() {
        for (ProductDraft p : generated()) {
            for (VariantDraft v : p.variants()) {
                assertThat(v.measurements().values())
                        .allMatch(value -> value.signum() > 0 && value.doubleValue() * 2 % 1 == 0);
            }
        }
    }
}
