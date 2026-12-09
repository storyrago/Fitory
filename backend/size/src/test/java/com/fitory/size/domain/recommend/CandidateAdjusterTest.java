package com.fitory.size.domain.recommend;

import static com.fitory.size.domain.MeasurementItem.CHEST;
import static com.fitory.size.domain.MeasurementItem.HEM;
import static com.fitory.size.domain.MeasurementItem.HIP;
import static com.fitory.size.domain.MeasurementItem.SHOULDER;
import static com.fitory.size.domain.MeasurementItem.SLEEVE;
import static com.fitory.size.domain.MeasurementItem.THIGH;
import static com.fitory.size.domain.MeasurementItem.TOTAL_LENGTH;
import static com.fitory.size.domain.MeasurementItem.WAIST;
import static com.fitory.size.domain.recommend.RecommendFixtures.bottom;
import static com.fitory.size.domain.recommend.RecommendFixtures.cm;
import static com.fitory.size.domain.recommend.RecommendFixtures.garment;
import static com.fitory.size.domain.recommend.RecommendFixtures.outer;
import static com.fitory.size.domain.recommend.RecommendFixtures.pants;
import static com.fitory.size.domain.recommend.RecommendFixtures.sizes;
import static com.fitory.size.domain.recommend.RecommendFixtures.top;
import static com.fitory.size.domain.recommend.RecommendFixtures.usualSize;
import static com.fitory.size.domain.recommend.RecommendFixtures.usualTop;
import static com.fitory.size.domain.recommend.RecommendFixtures.withFeedback;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.fitory.size.application.product.SizeOption;
import com.fitory.size.domain.Category;
import com.fitory.size.domain.Fit;
import com.fitory.size.domain.FitFeedback;
import com.fitory.size.domain.ShoulderType;
import com.fitory.size.domain.Silhouette;
import com.fitory.size.domain.SubType;
import java.util.List;
import org.junit.jupiter.api.Test;

class CandidateAdjusterTest {

    private final CandidateAdjuster adjuster = new CandidateAdjuster(RecommendationPolicy.defaults());

    private static final List<SizeOption> ANY_TOP = sizes("M", "L").item(CHEST, 52, 54).build();
    private static final List<SizeOption> ANY_BOTTOM = sizes("30", "32").item(WAIST, 40, 42).build();

    private static TargetProduct tee(Fit fit) {
        return top(SubType.SHORT_SLEEVE_TEE, fit, ANY_TOP);
    }

    // 핏 맞추기 (6.3)

    @Test
    void 레귤러_옷으로_세미오버_상품을_보면_가슴에_4_5를_더한다() {
        AdjustedCandidate a = adjuster.adjust(
                garment(1, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, cm(CHEST, 54.0, TOTAL_LENGTH, 71.0)),
                tee(Fit.SEMI_OVER));

        assertThat(a.values().get(CHEST)).isCloseTo(58.5, within(1e-9));
        assertThat(a.values().get(TOTAL_LENGTH)).isCloseTo(71.0, within(1e-9));
    }

    @Test
    void 오버_옷으로_레귤러_상품을_보면_가슴에서_9_5를_뺀다() {
        AdjustedCandidate a = adjuster.adjust(
                garment(1, SubType.SHORT_SLEEVE_TEE, Fit.OVER, cm(CHEST, 64.0)), tee(Fit.REGULAR));

        assertThat(a.values().get(CHEST)).isCloseTo(54.5, within(1e-9));
    }

    @Test
    void 슬림_옷으로_오버_상품을_보면_세_단계를_모두_더한다() {
        AdjustedCandidate a = adjuster.adjust(
                garment(1, SubType.SHORT_SLEEVE_TEE, Fit.SLIM, cm(CHEST, 50.0)), tee(Fit.OVER));

        assertThat(a.values().get(CHEST)).isCloseTo(62.0, within(1e-9));
    }

    @Test
    void 바지는_허벅지와_엉덩이만_핏을_맞추고_허리와_길이는_그대로다() {
        AdjustedCandidate a = adjuster.adjust(
                pants(1, SubType.DENIM, Fit.REGULAR, Silhouette.STRAIGHT,
                        cm(WAIST, 40.0, HIP, 50.0, THIGH, 30.0, TOTAL_LENGTH, 100.0)),
                bottom(SubType.DENIM, Fit.SEMI_OVER, Silhouette.STRAIGHT, ANY_BOTTOM));

        assertThat(a.values().get(THIGH)).isCloseTo(32.0, within(1e-9));
        assertThat(a.values().get(HIP)).isCloseTo(51.5, within(1e-9));
        assertThat(a.values().get(WAIST)).isCloseTo(40.0, within(1e-9));
        assertThat(a.values().get(TOTAL_LENGTH)).isCloseTo(100.0, within(1e-9));
    }

    @Test
    void 핏이_비어_있는_후보는_레귤러로_본다() {
        AdjustedCandidate a = adjuster.adjust(usualSize("L", null, cm(CHEST, 54.0)), tee(Fit.SEMI_OVER));

        assertThat(a.values().get(CHEST)).isCloseTo(58.5, within(1e-9));
    }

    // 셔츠 보정 (6.3)

    @Test
    void 반팔티_기록으로_셔츠를_보면_가슴에_6을_더한다() {
        AdjustedCandidate a = adjuster.adjust(
                garment(1, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, cm(CHEST, 48.0, TOTAL_LENGTH, 70.0)),
                top(SubType.SHIRT, Fit.REGULAR, ANY_TOP));

        assertThat(a.values().get(CHEST)).isCloseTo(54.0, within(1e-9));
        assertThat(a.values()).doesNotContainKey(TOTAL_LENGTH); // 세부 유형이 다르면 총장은 뺀다
        assertThat(a.weight()).isCloseTo(0.5, within(1e-9));
    }

    @Test
    void 셔츠_기록으로_반팔티를_보면_가슴에서_6을_뺀다() {
        AdjustedCandidate a = adjuster.adjust(
                garment(1, SubType.SHIRT, Fit.REGULAR, cm(CHEST, 60.0)), tee(Fit.REGULAR));

        assertThat(a.values().get(CHEST)).isCloseTo(54.0, within(1e-9));
    }

    @Test
    void 셔츠끼리는_보정하지_않는다() {
        AdjustedCandidate a = adjuster.adjust(
                garment(1, SubType.SHIRT, Fit.REGULAR, cm(CHEST, 54.0)), top(SubType.SHIRT, Fit.REGULAR, ANY_TOP));

        assertThat(a.values().get(CHEST)).isCloseTo(54.0, within(1e-9));
        assertThat(a.weight()).isCloseTo(1.0, within(1e-9));
    }

    @Test
    void 셔츠_보정은_핏_맞추기_뒤에_더해진다() {
        AdjustedCandidate a = adjuster.adjust(
                garment(1, SubType.SHIRT, Fit.OVER, cm(CHEST, 70.0)), tee(Fit.REGULAR));

        assertThat(a.values().get(CHEST)).isCloseTo(70.0 - 9.5 - 6.0, within(1e-9));
    }

    @Test
    void 평소_사이즈는_앞이_막힌_상의로_보고_셔츠를_보면_가슴에_6을_더한다() {
        AdjustedCandidate a = adjuster.adjust(usualSize("L", Fit.REGULAR, cm(CHEST, 54.0)),
                top(SubType.SHIRT, Fit.REGULAR, ANY_TOP));

        assertThat(a.values().get(CHEST)).isCloseTo(60.0, within(1e-9));
    }

    @Test
    void 평소_사이즈로_앞이_막힌_상의를_보면_셔츠_보정을_하지_않는다() {
        AdjustedCandidate a = adjuster.adjust(usualSize("L", Fit.REGULAR, cm(CHEST, 54.0)),
                top(SubType.KNIT, Fit.REGULAR, ANY_TOP));

        assertThat(a.values().get(CHEST)).isCloseTo(54.0, within(1e-9));
    }

    @Test
    void 아우터는_셔츠_보정을_하지_않는다() {
        TargetProduct jacket = new TargetProduct(Category.OUTER, SubType.JACKET, Fit.REGULAR,
                ShoulderType.NORMAL, null, ANY_TOP);

        AdjustedCandidate a = adjuster.adjust(garment(1, SubType.COAT, Fit.REGULAR, cm(CHEST, 54.0)), jacket);

        assertThat(a.values().get(CHEST)).isCloseTo(54.0, within(1e-9));
    }

    // 비교에서 빼는 항목 (6.4)

    @Test
    void 둘_중_하나만_드롭숄더이면_어깨를_뺀다() {
        Candidate drop = new Candidate("옷1", 1L, false, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR,
                ShoulderType.DROP, null, cm(CHEST, 54.0, SHOULDER, 50.0));
        Candidate normal = garment(2, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, cm(CHEST, 54.0, SHOULDER, 46.0));
        TargetProduct dropProduct = new TargetProduct(Category.TOP, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR,
                ShoulderType.DROP, null, ANY_TOP);

        assertThat(adjuster.adjust(drop, tee(Fit.REGULAR)).values()).containsOnlyKeys(CHEST);
        assertThat(adjuster.adjust(normal, dropProduct).values()).containsOnlyKeys(CHEST);
        assertThat(adjuster.adjust(drop, dropProduct).values()).containsOnlyKeys(CHEST, SHOULDER);
    }

    @Test
    void 실루엣이_다르면_밑단을_뺀다() {
        Candidate straight = pants(1, SubType.DENIM, Fit.REGULAR, Silhouette.STRAIGHT,
                cm(WAIST, 40.0, HEM, 20.0));

        assertThat(adjuster.adjust(straight, bottom(SubType.DENIM, Fit.REGULAR, Silhouette.TAPERED, ANY_BOTTOM))
                .values()).containsOnlyKeys(WAIST);
        assertThat(adjuster.adjust(straight, bottom(SubType.DENIM, Fit.REGULAR, Silhouette.STRAIGHT, ANY_BOTTOM))
                .values()).containsOnlyKeys(WAIST, HEM);
    }

    @Test
    void 둘_중_하나만_벌룬이면_허벅지와_엉덩이를_뺀다() {
        Candidate balloon = pants(1, SubType.COTTON_PANTS, Fit.REGULAR, Silhouette.BALLOON,
                cm(WAIST, 40.0, HIP, 52.0, THIGH, 34.0));
        Candidate balloon2 = pants(2, SubType.COTTON_PANTS, Fit.REGULAR, Silhouette.BALLOON,
                cm(WAIST, 40.0, HIP, 52.0, THIGH, 34.0));

        assertThat(adjuster.adjust(balloon,
                bottom(SubType.COTTON_PANTS, Fit.REGULAR, Silhouette.STRAIGHT, ANY_BOTTOM)).values())
                .containsOnlyKeys(WAIST);
        assertThat(adjuster.adjust(balloon2,
                bottom(SubType.COTTON_PANTS, Fit.REGULAR, Silhouette.BALLOON, ANY_BOTTOM)).values())
                .containsOnlyKeys(WAIST, HIP, THIGH);
    }

    @Test
    void 둘_중_하나만_반바지이면_총장과_밑단을_뺀다() {
        Candidate shorts = pants(1, SubType.SHORTS, Fit.REGULAR, Silhouette.STRAIGHT,
                cm(WAIST, 40.0, TOTAL_LENGTH, 50.0, HEM, 28.0));

        assertThat(adjuster.adjust(shorts,
                bottom(SubType.DENIM, Fit.REGULAR, Silhouette.STRAIGHT, ANY_BOTTOM)).values())
                .containsOnlyKeys(WAIST);
        assertThat(adjuster.adjust(shorts,
                bottom(SubType.SHORTS, Fit.REGULAR, Silhouette.STRAIGHT, ANY_BOTTOM)).values())
                .containsOnlyKeys(WAIST, TOTAL_LENGTH, HEM);
    }

    @Test
    void 둘_중_하나만_반팔티이면_소매를_뺀다() {
        Candidate longSleeve = garment(1, SubType.LONG_SLEEVE_TEE, Fit.REGULAR, cm(CHEST, 54.0, SLEEVE, 60.0));
        Candidate shortSleeve = garment(2, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, cm(CHEST, 54.0, SLEEVE, 20.0));

        assertThat(adjuster.adjust(longSleeve, tee(Fit.REGULAR)).values()).containsOnlyKeys(CHEST);
        assertThat(adjuster.adjust(shortSleeve, top(SubType.LONG_SLEEVE_TEE, Fit.REGULAR, ANY_TOP)).values())
                .containsOnlyKeys(CHEST);
        assertThat(adjuster.adjust(shortSleeve, tee(Fit.REGULAR)).values()).containsOnlyKeys(CHEST, SLEEVE);
    }

    @Test
    void 둘_중_하나만_코트이면_총장을_뺀다() {
        Candidate jacket = garment(1, SubType.JACKET, Fit.REGULAR, cm(CHEST, 58.5, TOTAL_LENGTH, 69.0));
        Candidate coat = garment(2, SubType.COAT, Fit.REGULAR, cm(CHEST, 60.0, TOTAL_LENGTH, 105.5));
        TargetProduct coatProduct = new TargetProduct(Category.OUTER, SubType.COAT, Fit.REGULAR,
                ShoulderType.NORMAL, null, ANY_TOP);
        TargetProduct jacketProduct = new TargetProduct(Category.OUTER, SubType.JACKET, Fit.REGULAR,
                ShoulderType.NORMAL, null, ANY_TOP);

        assertThat(adjuster.adjust(jacket, coatProduct).values()).containsOnlyKeys(CHEST);
        assertThat(adjuster.adjust(coat, jacketProduct).values()).containsOnlyKeys(CHEST);
        assertThat(adjuster.adjust(coat, coatProduct).values()).containsOnlyKeys(CHEST, TOTAL_LENGTH);
        assertThat(adjuster.adjust(jacket, jacketProduct).values()).containsOnlyKeys(CHEST, TOTAL_LENGTH);
    }

    // 가중치 (6.5)

    @Test
    void 가중치는_조건마다_배율을_곱한다() {
        TargetProduct tee = tee(Fit.REGULAR);

        assertThat(adjuster.adjust(garment(1, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, cm(CHEST, 54.0)), tee).weight())
                .isCloseTo(1.0, within(1e-9));
        assertThat(adjuster.adjust(garment(1, SubType.SHORT_SLEEVE_TEE, Fit.SLIM, cm(CHEST, 54.0)), tee).weight())
                .isCloseTo(1.0, within(1e-9));
        assertThat(adjuster.adjust(garment(1, SubType.SHORT_SLEEVE_TEE, Fit.SEMI_OVER, cm(CHEST, 54.0)), tee).weight())
                .isCloseTo(0.7, within(1e-9));
        assertThat(adjuster.adjust(garment(1, SubType.SHORT_SLEEVE_TEE, Fit.OVER, cm(CHEST, 54.0)), tee).weight())
                .isCloseTo(0.5, within(1e-9));
        assertThat(adjuster.adjust(garment(1, SubType.SWEATSHIRT, Fit.REGULAR, cm(CHEST, 54.0)), tee).weight())
                .isCloseTo(0.5, within(1e-9));
        assertThat(adjuster.adjust(garment(1, SubType.SWEATSHIRT, Fit.OVER, cm(CHEST, 54.0)), tee).weight())
                .isCloseTo(0.25, within(1e-9));
        assertThat(adjuster.adjust(usualSize("L", Fit.REGULAR, cm(CHEST, 54.0)), tee).weight())
                .isCloseTo(0.5, within(1e-9));
        assertThat(adjuster.adjust(usualSize("L", Fit.SEMI_OVER, cm(CHEST, 54.0)), tee).weight())
                .isCloseTo(0.35, within(1e-9));
    }

    // 상의 → 아우터 (2-B 4.2, 4.3)

    /** 2-B 설계서 4.5의 재킷. 가슴 56 / 58.5 / 61 / 63.5, 총장 68 / 70 / 72 / 74. */
    private static final TargetProduct JACKET = outer(SubType.JACKET, Fit.REGULAR, sizes("S", "M", "L", "XL")
            .item(CHEST, 56, 58.5, 61, 63.5)
            .item(TOTAL_LENGTH, 68, 70, 72, 74)
            .build());

    @Test
    void 반팔티로_재킷을_보면_가슴만_남기고_6을_더한다() {
        AdjustedCandidate a = adjuster.adjust(garment(1, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR,
                cm(CHEST, 55.5, TOTAL_LENGTH, 72.0, SHOULDER, 46.0, SLEEVE, 21.0)), JACKET);

        assertThat(a.values()).containsOnlyKeys(CHEST);
        assertThat(a.values().get(CHEST)).isCloseTo(61.5, within(1e-9));
        assertThat(a.weight()).isCloseTo(0.3, within(1e-9));
    }

    @Test
    void 셔츠로_재킷을_보면_앞트임_보정을_하지_않는다() {
        AdjustedCandidate a = adjuster.adjust(garment(1, SubType.SHIRT, Fit.REGULAR, cm(CHEST, 59.5)), JACKET);

        assertThat(a.values().get(CHEST)).isCloseTo(59.5, within(1e-9));
    }

    @Test
    void 상의_평소_사이즈로_재킷을_보면_6을_더하고_가중치는_0_15다() {
        AdjustedCandidate a = adjuster.adjust(usualTop("M", Fit.REGULAR, cm(CHEST, 50.0)), JACKET);

        assertThat(a.values().get(CHEST)).isCloseTo(56.0, within(1e-9));
        assertThat(a.weight()).isCloseTo(0.15, within(1e-9));
    }

    @Test
    void 오버_반팔티로_레귤러_재킷을_보면_핏을_맞춘_뒤_6을_더한다() {
        AdjustedCandidate a = adjuster.adjust(garment(1, SubType.SHORT_SLEEVE_TEE, Fit.OVER, cm(CHEST, 64.0)), JACKET);

        assertThat(a.values().get(CHEST)).isCloseTo(64.0 - 9.5 + 6.0, within(1e-9));
        assertThat(a.weight()).isCloseTo(0.5 * 0.3, within(1e-9));
    }

    @Test
    void 다른_카테고리_후보에는_세부_유형_배율을_곱하지_않는다() {
        AdjustedCandidate sweatshirt = adjuster.adjust(garment(1, SubType.SWEATSHIRT, Fit.REGULAR, cm(CHEST, 54.0)), JACKET);
        AdjustedCandidate coat = adjuster.adjust(garment(2, SubType.COAT, Fit.REGULAR, cm(CHEST, 59.0)), JACKET);

        assertThat(sweatshirt.weight()).isCloseTo(0.3, within(1e-9));
        // 같은 카테고리에서 세부 유형이 다르면 2-A대로 0.5
        assertThat(coat.weight()).isCloseTo(0.5, within(1e-9));
    }

    @Test
    void 아우터로_아우터를_보는_보정은_2_A와_같다() {
        AdjustedCandidate a = adjuster.adjust(garment(1, SubType.JACKET, Fit.REGULAR,
                cm(CHEST, 59.0, TOTAL_LENGTH, 70.0)), JACKET);

        assertThat(a.values()).containsOnlyKeys(CHEST, TOTAL_LENGTH);
        assertThat(a.values().get(CHEST)).isCloseTo(59.0, within(1e-9));
        assertThat(a.weight()).isCloseTo(1.0, within(1e-9));
    }

    // 핏 표시 (2-B 4.3)

    @Test
    void 잘_맞음은_1_5배_큼과_작음은_0_3배다() {
        TargetProduct tee = tee(Fit.REGULAR);
        Candidate regular = garment(1, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, cm(CHEST, 54.0));
        Candidate over = garment(2, SubType.SHORT_SLEEVE_TEE, Fit.OVER, cm(CHEST, 64.0));

        assertThat(adjuster.adjust(withFeedback(regular, FitFeedback.GOOD), tee).weight()).isCloseTo(1.5, within(1e-9));
        assertThat(adjuster.adjust(withFeedback(regular, FitFeedback.TIGHT), tee).weight()).isCloseTo(0.3, within(1e-9));
        assertThat(adjuster.adjust(withFeedback(over, FitFeedback.LOOSE), tee).weight()).isCloseTo(0.5 * 0.3, within(1e-9));
        assertThat(adjuster.adjust(regular, tee).weight()).isCloseTo(1.0, within(1e-9));
    }

    @Test
    void 상의에_붙인_핏_표시는_아우터_후보로_쓰일_때도_곱한다() {
        Candidate tee = withFeedback(garment(1, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, cm(CHEST, 55.5)), FitFeedback.GOOD);

        assertThat(adjuster.adjust(tee, JACKET).weight()).isCloseTo(0.3 * 1.5, within(1e-9));
    }

    @Test
    void 핏_표시는_보정값을_바꾸지_않는다() {
        Candidate plain = garment(1, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, cm(CHEST, 55.5, TOTAL_LENGTH, 72.0));

        for (FitFeedback f : FitFeedback.values()) {
            assertThat(adjuster.adjust(withFeedback(plain, f), JACKET).values())
                    .isEqualTo(adjuster.adjust(plain, JACKET).values());
        }
    }
}
