package com.fitory.size.domain.recommend;

import static com.fitory.size.domain.MeasurementItem.CHEST;
import static com.fitory.size.domain.MeasurementItem.SHOULDER;
import static com.fitory.size.domain.MeasurementItem.SLEEVE;
import static com.fitory.size.domain.MeasurementItem.THIGH;
import static com.fitory.size.domain.MeasurementItem.TOTAL_LENGTH;
import static com.fitory.size.domain.MeasurementItem.WAIST;
import static com.fitory.size.domain.recommend.RecommendFixtures.bottom;
import static com.fitory.size.domain.recommend.RecommendFixtures.cm;
import static com.fitory.size.domain.recommend.RecommendFixtures.garment;
import static com.fitory.size.domain.recommend.RecommendFixtures.pants;
import static com.fitory.size.domain.recommend.RecommendFixtures.sizes;
import static com.fitory.size.domain.recommend.RecommendFixtures.top;
import static com.fitory.size.domain.recommend.RecommendFixtures.usualSize;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.fitory.size.application.product.SizeOption;
import com.fitory.size.domain.Category;
import com.fitory.size.domain.Fit;
import com.fitory.size.domain.FitPreference;
import com.fitory.size.domain.ShoulderType;
import com.fitory.size.domain.Silhouette;
import com.fitory.size.domain.SubType;
import com.fitory.size.domain.recommend.RecommendationResult.Difference;
import com.fitory.size.domain.recommend.RecommendationResult.Point;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class RecommenderTest {

    private final Recommender recommender = new Recommender(RecommendationPolicy.defaults());

    /** 한 칸 2cm인 가슴만 있는 반팔티 레귤러. 위치 p인 옷의 가슴은 50 + 2p. */
    private static final TargetProduct EVEN_TEE = top(SubType.SHORT_SLEEVE_TEE, Fit.REGULAR,
            sizes("S", "M", "L", "XL").item(CHEST, 50, 52, 54, 56).build());

    private static Candidate teeWithChest(long id, double chest) {
        return garment(id, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, cm(CHEST, chest));
    }

    private RecommendationResult recommend(TargetProduct product, Candidate... candidates) {
        return recommender.recommend(product, List.of(candidates), Optional.empty());
    }

    // README "사이즈 추천 > 계산 방식"의 계산 예시

    @Test
    void README_계산_예시를_그대로_재현한다() {
        TargetProduct product = top(SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, sizes("S", "M", "L", "XL")
                .item(CHEST, 50, 52.5, 55, 57.5)
                .item(TOTAL_LENGTH, 68, 70, 72, 74)
                .build());
        Candidate sweatshirt = garment(1, SubType.SWEATSHIRT, Fit.REGULAR, cm(CHEST, 54.0, TOTAL_LENGTH, 71.0));
        Candidate tee = garment(2, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, cm(CHEST, 55.5, TOTAL_LENGTH, 72.5));
        Candidate overTee = garment(3, SubType.SHORT_SLEEVE_TEE, Fit.OVER, cm(CHEST, 64.0, TOTAL_LENGTH, 73.0));

        RecommendationResult r = recommend(product, sweatshirt, tee, overTee);

        assertThat(r.status()).isEqualTo(RecommendationStatus.RECOMMENDED);
        assertThat(r.sizes()).containsExactly("L");
        assertThat(r.category()).isEqualTo(Category.TOP);
        assertThat(r.ladder().sizeLabels()).containsExactly("S", "M", "L", "XL");
        // 맨투맨은 세부 유형이 달라 총장을 빼고 가슴만 잰다(1.6). 오버 반팔티는 핏만 달라 총장을 그대로 쓴다
        // (1.6 × 0.5 + 2.225 × 1.0 + 2.15 × 0.5) ÷ 2.0 = 2.05
        assertThat(r.ladder().position()).isCloseTo(2.05, within(1e-9));
        assertThat(r.ladder().points()).extracting(Point::position)
                .satisfiesExactly(
                        p -> assertThat(p).isCloseTo(1.6, within(1e-9)),
                        p -> assertThat(p).isCloseTo(2.225, within(1e-9)),
                        p -> assertThat(p).isCloseTo(2.15, within(1e-9)));
        assertThat(r.ladder().points()).extracting(Point::garmentId).containsExactly(1L, 2L, 3L);
        assertThat(r.garmentCount()).isEqualTo(3);
        assertThat(r.usesUsualSize()).isFalse();
        assertThat(r.summary().smallerCount()).isEqualTo(1);
        assertThat(r.summary().largerCount()).isEqualTo(2);
        assertThat(r.summary().closestGarmentName()).isEqualTo("옷3");
        assertThat(r.missingItems()).isEmpty();
        assertThat(r.differences()).isEmpty();
        assertThat(r.noDataReason()).isNull();
    }

    // 칸 위치

    @Test
    void 간격이_고르지_않은_표에서도_칸으로_잰다() {
        TargetProduct product = top(SubType.SHORT_SLEEVE_TEE, Fit.REGULAR,
                sizes("S", "M", "L", "XL").item(CHEST, 50, 52, 55, 59).build());

        RecommendationResult r = recommend(product, teeWithChest(1, 56));

        assertThat(r.ladder().position()).isCloseTo(2.25, within(1e-9));
        assertThat(r.sizes()).containsExactly("L");
    }

    @Test
    void 끝_사이즈_밖은_끝_칸의_길이로_이어서_잰다() {
        TargetProduct product = top(SubType.SHORT_SLEEVE_TEE, Fit.REGULAR,
                sizes("S", "M", "L", "XL").item(CHEST, 50, 52, 55, 59).build());

        RecommendationResult r = recommend(product, teeWithChest(1, 60));

        assertThat(r.ladder().position()).isCloseTo(3.25, within(1e-9));
        assertThat(r.status()).isEqualTo(RecommendationStatus.RECOMMENDED);
        assertThat(r.sizes()).containsExactly("XL");
    }

    /** 가슴과 총장이 모두 한 칸 2cm인 반팔티 레귤러. 위치 p인 옷은 가슴 50 + 2p, 총장 68 + 2p. */
    private static final TargetProduct TWO_ITEM_TEE = top(SubType.SHORT_SLEEVE_TEE, Fit.REGULAR,
            sizes("S", "M", "L", "XL").item(CHEST, 50, 52, 54, 56).item(TOTAL_LENGTH, 68, 70, 72, 74).build());

    private static Candidate tee(long id, double chest, double length) {
        return garment(id, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, cm(CHEST, chest, TOTAL_LENGTH, length));
    }

    @Test
    void 한_부위가_끝에서_한_칸_넘게_벗어나면_한_칸으로_자른다() {
        // 총장 44는 S보다 12칸 아래지만 -1로 잘린다. 가슴은 1.5 → (1.5 - 1) ÷ 2
        RecommendationResult below = recommend(TWO_ITEM_TEE, tee(1, 53, 44));
        // 총장 100은 XL보다 13칸 위지만 XL + 1 = 4로 잘린다 → (1.5 + 4) ÷ 2
        RecommendationResult above = recommend(TWO_ITEM_TEE, tee(1, 53, 100));

        assertThat(below.ladder().position()).isCloseTo(0.25, within(1e-9));
        assertThat(below.status()).isEqualTo(RecommendationStatus.RECOMMENDED);
        assertThat(below.sizes()).containsExactly("S");
        assertThat(above.ladder().position()).isCloseTo(2.75, within(1e-9));
    }

    @Test
    void 끝에서_정확히_한_칸까지는_자르지_않는다() {
        RecommendationResult r = recommend(TWO_ITEM_TEE, tee(1, 53, 76));

        assertThat(r.ladder().position()).isCloseTo((1.5 + 4.0) / 2, within(1e-9));
    }

    @Test
    void 모든_부위가_끝에서_멀리_벗어나면_옷_위치는_끝에서_한_칸이고_범위_밖이다() {
        // 가슴과 총장이 모두 XL + 3칸. 부위마다 XL + 1로 잘려도 0.5칸을 넘으므로 범위 밖 판정은 그대로 나온다
        RecommendationResult tooSmall = recommend(TWO_ITEM_TEE, tee(1, 62, 80));
        // 모두 S - 3칸
        RecommendationResult tooLarge = recommend(TWO_ITEM_TEE, tee(1, 44, 62));

        assertThat(tooSmall.ladder().position()).isCloseTo(4.0, within(1e-9));
        assertThat(tooSmall.status()).isEqualTo(RecommendationStatus.TOO_SMALL);
        assertThat(tooSmall.sizes()).containsExactly("XL");
        assertThat(tooLarge.ladder().position()).isCloseTo(-1.0, within(1e-9));
        assertThat(tooLarge.status()).isEqualTo(RecommendationStatus.TOO_LARGE);
        assertThat(tooLarge.sizes()).containsExactly("S");
    }

    @Test
    void 자르는_칸_수는_설정값을_따른다() {
        RecommendationPolicy d = RecommendationPolicy.defaults();
        Recommender wide = new Recommender(new RecommendationPolicy(d.closeFractionMin(), d.closeFractionMax(),
                d.closeWeightShare(), d.outOfRangeSteps(), d.minStepCm(), d.shirtChestCm(), 2.0,
                d.crossCategoryWarningShare(), d.fitSteps(), d.weights()));

        RecommendationResult r = wide.recommend(TWO_ITEM_TEE, List.of(tee(1, 53, 44)), Optional.empty());

        assertThat(r.ladder().position()).isCloseTo((1.5 - 2.0) / 2, within(1e-9));
    }

    @Test
    void 재킷_기록으로_코트를_보면_총장을_빼고_잰다() {
        // 통합 환경에서 본 사례. 총장을 넣으면 (69 - 100.5) ÷ 2.5 = -12.6칸이 되어 "S도 큼"이 나왔다
        TargetProduct coat = new TargetProduct(Category.OUTER, SubType.COAT, Fit.REGULAR, ShoulderType.NORMAL, null,
                sizes("S", "M", "L", "XL", "XXL")
                        .item(TOTAL_LENGTH, 100.5, 103, 105.5, 108, 110.5)
                        .item(SHOULDER, 46.5, 48, 49.5, 51, 52.5)
                        .item(CHEST, 54, 57, 60, 63, 66)
                        .item(SLEEVE, 61, 62, 63, 64, 65).build());
        Candidate jacket = garment(9, SubType.JACKET, Fit.REGULAR,
                cm(CHEST, 58.5, SHOULDER, 49.0, SLEEVE, 62.5, TOTAL_LENGTH, 69.0));

        RecommendationResult r = recommend(coat, jacket);

        // 가슴 1.5, 어깨 1.667, 소매 1.5의 평균
        assertThat(r.ladder().position()).isCloseTo(14.0 / 9, within(1e-9));
        assertThat(r.status()).isEqualTo(RecommendationStatus.CLOSE);
        assertThat(r.sizes()).containsExactly("M", "L");
        assertThat(r.missingItems()).containsExactly(TOTAL_LENGTH);
    }

    @Test
    void 간격이_0인_부위는_쓰지_않고_비교하지_못한_항목으로_알린다() {
        TargetProduct product = top(SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, sizes("S", "M", "L", "XL")
                .item(CHEST, 50, 52, 54, 56)
                .item(SHOULDER, 44, 45, 45, 46)
                .build());

        // 어깨 47을 썼다면 위치가 (2 + 4) ÷ 2 = 3이 된다
        RecommendationResult r = recommend(product,
                garment(1, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, cm(CHEST, 54.0, SHOULDER, 47.0)));

        assertThat(r.ladder().position()).isCloseTo(2.0, within(1e-9));
        assertThat(r.missingItems()).containsExactly(SHOULDER);
    }

    @Test
    void 한_칸이_1cm보다_좁은_부위는_가중치를_줄인다() {
        TargetProduct product = top(SubType.LONG_SLEEVE_TEE, Fit.REGULAR, sizes("S", "M", "L", "XL")
                .item(CHEST, 50, 52, 54, 56)
                .item(SLEEVE, 60, 60.5, 61, 61.5)
                .build());

        // 가슴 위치 2 (가중치 1), 소매 위치 3 (한 칸 0.5cm라 가중치 0.5). (2 + 1.5) ÷ 1.5
        RecommendationResult r = recommend(product,
                garment(1, SubType.LONG_SLEEVE_TEE, Fit.REGULAR, cm(CHEST, 54.0, SLEEVE, 61.5)));

        assertThat(r.ladder().position()).isCloseTo(3.5 / 1.5, within(1e-9));
    }

    @Test
    void 옷마다_따로_비교해_한_벌에만_소매가_없어도_다른_옷의_소매는_쓴다() {
        TargetProduct product = top(SubType.LONG_SLEEVE_TEE, Fit.REGULAR, sizes("S", "M", "L", "XL")
                .item(CHEST, 50, 52, 54, 56)
                .item(SLEEVE, 60, 61, 62, 63)
                .build());
        Candidate withSleeve = garment(1, SubType.LONG_SLEEVE_TEE, Fit.REGULAR, cm(CHEST, 52.0, SLEEVE, 63.0));
        Candidate chestOnly = garment(2, SubType.LONG_SLEEVE_TEE, Fit.REGULAR, cm(CHEST, 54.0));

        RecommendationResult r = recommend(product, withSleeve, chestOnly);

        // 공통 부위(가슴)만 썼다면 옷1은 1.0, 전체는 1.5다
        assertThat(r.ladder().points().get(0).position()).isCloseTo(2.0, within(1e-9));
        assertThat(r.ladder().points().get(1).position()).isCloseTo(2.0, within(1e-9));
        assertThat(r.ladder().position()).isCloseTo(2.0, within(1e-9));
        assertThat(r.missingItems()).isEmpty();
    }

    @Test
    void 반팔티_기록으로_셔츠를_보면_보정한_가슴으로_잰다() {
        TargetProduct shirt = top(SubType.SHIRT, Fit.REGULAR,
                sizes("S", "M", "L", "XL").item(CHEST, 50, 52, 54, 56).build());

        RecommendationResult r = recommend(shirt, teeWithChest(1, 48));

        assertThat(r.ladder().position()).isCloseTo(2.0, within(1e-9));
        assertThat(r.sizes()).containsExactly("L");
    }

    @Test
    void 평소_사이즈로_셔츠를_보면_앞이_막힌_상의로_보고_보정한_가슴으로_잰다() {
        TargetProduct shirt = top(SubType.SHIRT, Fit.REGULAR,
                sizes("S", "M", "L", "XL").item(CHEST, 56, 58, 60, 62).build());

        // 54 + 6 = 60 → L. 보정이 없으면 54는 S보다 한 칸 작아 "가장 작은 사이즈도 큼"이 된다
        RecommendationResult r = recommend(shirt, usualSize("L", Fit.REGULAR, cm(CHEST, 54.0)));

        assertThat(r.status()).isEqualTo(RecommendationStatus.RECOMMENDED);
        assertThat(r.ladder().position()).isCloseTo(2.0, within(1e-9));
        assertThat(r.sizes()).containsExactly("L");
    }

    @Test
    void 레귤러_옷으로_세미오버_상품을_보면_핏_보정한_가슴으로_잰다() {
        TargetProduct semiOver = top(SubType.SHORT_SLEEVE_TEE, Fit.SEMI_OVER,
                sizes("S", "M", "L", "XL").item(CHEST, 55, 57, 59, 61).build());

        // 54 + 4.5 = 58.5 → 1 + 1.5 ÷ 2 = 1.75
        RecommendationResult r = recommend(semiOver, teeWithChest(1, 54));

        assertThat(r.ladder().position()).isCloseTo(1.75, within(1e-9));
        assertThat(r.sizes()).containsExactly("L");
    }

    @Test
    void 바지는_실루엣이_벌룬이면_허벅지를_빼고_허리로만_잰다() {
        TargetProduct balloon = bottom(SubType.COTTON_PANTS, Fit.REGULAR, Silhouette.BALLOON,
                sizes("S", "M", "L").item(WAIST, 38, 40, 42).item(THIGH, 30, 31, 32).build());

        RecommendationResult r = recommend(balloon,
                pants(1, SubType.COTTON_PANTS, Fit.REGULAR, Silhouette.STRAIGHT, cm(WAIST, 40.0, THIGH, 33.0)));

        assertThat(r.ladder().position()).isCloseTo(1.0, within(1e-9));
        assertThat(r.missingItems()).containsExactly(THIGH);
    }

    // 판정 경계

    @Test
    void 소수_부분_0_34는_단일_추천이다() {
        RecommendationResult r = recommend(EVEN_TEE, teeWithChest(1, 52.68));

        assertThat(r.ladder().position()).isCloseTo(1.34, within(1e-9));
        assertThat(r.status()).isEqualTo(RecommendationStatus.RECOMMENDED);
        assertThat(r.sizes()).containsExactly("M");
    }

    @Test
    void 소수_부분_0_35는_근소다() {
        RecommendationResult r = recommend(EVEN_TEE, teeWithChest(1, 52.7));

        assertThat(r.status()).isEqualTo(RecommendationStatus.CLOSE);
        assertThat(r.sizes()).containsExactly("M", "L");
        assertThat(r.preference()).isNull();
    }

    @Test
    void 소수_부분_0_65는_근소다() {
        RecommendationResult r = recommend(EVEN_TEE, teeWithChest(1, 53.3));

        assertThat(r.status()).isEqualTo(RecommendationStatus.CLOSE);
        assertThat(r.sizes()).containsExactly("M", "L");
    }

    @Test
    void 소수_부분_0_66은_단일_추천이다() {
        RecommendationResult r = recommend(EVEN_TEE, teeWithChest(1, 53.32));

        assertThat(r.status()).isEqualTo(RecommendationStatus.RECOMMENDED);
        assertThat(r.sizes()).containsExactly("L");
    }

    @Test
    void 추천_사이즈를_가리키는_옷의_가중치가_절반_미만이면_근소다() {
        // 1.2(M을 가리킴)와 2.6(XL을 가리킴). 전체 1.9 → L이지만 L을 가리키는 옷이 없다
        RecommendationResult r = recommend(EVEN_TEE, teeWithChest(1, 52.4), teeWithChest(2, 55.2));

        assertThat(r.ladder().position()).isCloseTo(1.9, within(1e-9));
        assertThat(r.status()).isEqualTo(RecommendationStatus.CLOSE);
        // 전체 위치가 L보다 작은 쪽으로 기울었다
        assertThat(r.sizes()).containsExactly("M", "L");
    }

    @Test
    void 추천_사이즈를_가리키는_옷의_가중치가_정확히_절반이면_단일_추천이다() {
        // 1.9(L)와 2.6(XL). 전체 2.25 → L, L을 가리키는 가중치 1 / 2
        RecommendationResult r = recommend(EVEN_TEE, teeWithChest(1, 53.8), teeWithChest(2, 55.2));

        assertThat(r.ladder().position()).isCloseTo(2.25, within(1e-9));
        assertThat(r.status()).isEqualTo(RecommendationStatus.RECOMMENDED);
        assertThat(r.sizes()).containsExactly("L");
    }

    @Test
    void 가중치가_낮은_옷만_추천_사이즈를_가리키면_소수_부분과_상관없이_근소다() {
        // 맨투맨 2.0(L, 가중치 0.5), 반팔티 1.3(M), 반팔티 2.6(XL). 전체 4.9 ÷ 2.5 = 1.96 → L, 소수 부분 0.96
        // L을 가리키는 가중치 0.5 < 2.5의 절반
        Candidate sweatshirt = garment(1, SubType.SWEATSHIRT, Fit.REGULAR, cm(CHEST, 54.0));
        RecommendationResult r = recommend(EVEN_TEE, sweatshirt, teeWithChest(2, 52.6), teeWithChest(3, 55.2));

        assertThat(r.ladder().position()).isCloseTo(1.96, within(1e-9));
        assertThat(r.status()).isEqualTo(RecommendationStatus.CLOSE);
        assertThat(r.sizes()).containsExactly("M", "L");
    }

    @Test
    void 가장_큰_사이즈에서_0_5칸은_범위_안이고_0_51칸은_범위_밖이다() {
        RecommendationResult inside = recommend(EVEN_TEE, teeWithChest(1, 57.0));
        RecommendationResult outside = recommend(EVEN_TEE, teeWithChest(1, 57.02));

        assertThat(inside.ladder().position()).isCloseTo(3.5, within(1e-9));
        assertThat(inside.status()).isEqualTo(RecommendationStatus.RECOMMENDED);
        assertThat(inside.sizes()).containsExactly("XL");
        assertThat(outside.ladder().position()).isCloseTo(3.51, within(1e-9));
        assertThat(outside.status()).isEqualTo(RecommendationStatus.TOO_SMALL);
        assertThat(outside.sizes()).containsExactly("XL");
        assertThat(outside.ladder()).isNotNull();
        assertThat(outside.summary().smallerCount()).isZero();
        assertThat(outside.summary().largerCount()).isEqualTo(1);
    }

    @Test
    void 가장_작은_사이즈에서_0_5칸은_범위_안이고_0_51칸은_범위_밖이다() {
        RecommendationResult inside = recommend(EVEN_TEE, teeWithChest(1, 49.0));
        RecommendationResult outside = recommend(EVEN_TEE, teeWithChest(1, 48.98));

        assertThat(inside.ladder().position()).isCloseTo(-0.5, within(1e-9));
        assertThat(inside.status()).isEqualTo(RecommendationStatus.RECOMMENDED);
        assertThat(inside.sizes()).containsExactly("S");
        assertThat(outside.ladder().position()).isCloseTo(-0.51, within(1e-9));
        assertThat(outside.status()).isEqualTo(RecommendationStatus.TOO_LARGE);
        assertThat(outside.sizes()).containsExactly("S");
    }

    // 저장된 선호

    @Test
    void 근소할_때_저장된_선호가_있으면_그_쪽을_기준으로_요약한다() {
        Candidate c = teeWithChest(1, 52.8); // 1.4 → 반올림 M, 근소 [M, L]

        RecommendationResult snug = recommender.recommend(EVEN_TEE, List.of(c), Optional.of(FitPreference.SNUG));
        RecommendationResult roomy = recommender.recommend(EVEN_TEE, List.of(c), Optional.of(FitPreference.ROOMY));

        assertThat(snug.status()).isEqualTo(RecommendationStatus.CLOSE);
        assertThat(snug.sizes()).containsExactly("M", "L");
        assertThat(snug.preference()).isEqualTo(FitPreference.SNUG);
        assertThat(snug.summary().largerCount()).isEqualTo(1);
        assertThat(roomy.preference()).isEqualTo(FitPreference.ROOMY);
        assertThat(roomy.summary().smallerCount()).isEqualTo(1);
    }

    @Test
    void 근소가_아니면_저장된_선호를_쓰지_않는다() {
        RecommendationResult r = recommender.recommend(EVEN_TEE, List.of(teeWithChest(1, 54.0)),
                Optional.of(FitPreference.ROOMY));

        assertThat(r.status()).isEqualTo(RecommendationStatus.RECOMMENDED);
        assertThat(r.sizes()).containsExactly("L");
        assertThat(r.preference()).isNull();
    }

    // 평소 사이즈

    @Test
    void 평소_사이즈만_있으면_한_벌로_세고_요약에는_넣지_않는다() {
        RecommendationResult r = recommend(EVEN_TEE, usualSize("L", Fit.REGULAR, cm(CHEST, 54.0)));

        assertThat(r.sizes()).containsExactly("L");
        assertThat(r.garmentCount()).isZero();
        assertThat(r.usesUsualSize()).isTrue();
        assertThat(r.ladder().points()).singleElement()
                .satisfies(p -> {
                    assertThat(p.usualSize()).isTrue();
                    assertThat(p.garmentId()).isNull();
                    assertThat(p.name()).isEqualTo("평소 사이즈 L");
                });
        assertThat(r.summary().smallerCount()).isZero();
        assertThat(r.summary().largerCount()).isZero();
        assertThat(r.summary().closestGarmentName()).isNull();
    }

    // FREE

    @Test
    void 사이즈가_하나뿐이면_판정_없이_가슴과_총장의_cm_차이만_준다() {
        TargetProduct free = top(SubType.SHORT_SLEEVE_TEE, Fit.REGULAR,
                sizes("FREE").item(CHEST, 60).item(TOTAL_LENGTH, 70).item(SHOULDER, 50).build());
        Candidate tee = garment(1, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, cm(CHEST, 56.0, TOTAL_LENGTH, 71.0));
        Candidate sweatshirt = garment(2, SubType.SWEATSHIRT, Fit.REGULAR, cm(CHEST, 58.0, TOTAL_LENGTH, 69.0));

        RecommendationResult r = recommend(free, tee, sweatshirt);

        // 가슴: 60 − (56 × 1 + 58 × 0.5) ÷ 1.5 = 3.33 → 3.5. 총장: 맨투맨은 세부 유형이 달라 빼므로 70 − 71 = −1
        assertThat(r.status()).isEqualTo(RecommendationStatus.SINGLE_SIZE);
        assertThat(r.sizes()).containsExactly("FREE");
        assertThat(r.differences()).containsExactly(new Difference(CHEST, 3.5), new Difference(TOTAL_LENGTH, -1.0));
        assertThat(r.ladder()).isNull();
        assertThat(r.summary()).isNull();
        assertThat(r.garmentCount()).isEqualTo(2);
        assertThat(r.missingItems()).containsExactly(SHOULDER);
    }

    @Test
    void 차이가_정확히_0_25여도_부동소수_오차와_상관없이_0에서_먼_쪽으로_반올림한다() {
        TargetProduct free = top(SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, sizes("FREE").item(CHEST, 63.6).build());
        Candidate a = garment(1, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, cm(CHEST, 66.1));
        Candidate b = garment(2, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, cm(CHEST, 61.6));

        // 63.6 − (66.1 + 61.6) ÷ 2 = −0.25 → −0.5. 계산값은 −0.2499999999999929
        assertThat(recommend(free, a, b).differences()).containsExactly(new Difference(CHEST, -0.5));
    }

    @Test
    void 사이즈가_하나뿐인_바지는_허리와_허벅지_중_값이_있는_부위만_준다() {
        TargetProduct free = bottom(SubType.TRAINING_PANTS, Fit.REGULAR, Silhouette.JOGGER,
                sizes("FREE").item(WAIST, 42).item(THIGH, 33).build());

        RecommendationResult r = recommend(free,
                pants(1, SubType.TRAINING_PANTS, Fit.REGULAR, Silhouette.JOGGER, cm(WAIST, 40.0)));

        assertThat(r.differences()).containsExactly(new Difference(WAIST, 2.0));
        assertThat(r.missingItems()).containsExactly(THIGH);
    }

    // 추천하지 않는 경우

    @Test
    void 후보가_없으면_평소_사이즈를_입력하라고_한다() {
        RecommendationResult r = recommend(EVEN_TEE);

        assertThat(r.status()).isEqualTo(RecommendationStatus.NO_DATA);
        assertThat(r.noDataReason()).isEqualTo(NoDataReason.NO_PROFILE);
        assertThat(r.ladder()).isNull();
    }

    @Test
    void 아우터에_후보가_없으면_구매_기록이_생기면_추천한다고_한다() {
        TargetProduct jacket = new TargetProduct(Category.OUTER, SubType.JACKET, Fit.REGULAR, ShoulderType.NORMAL,
                null, sizes("M", "L").item(CHEST, 56, 58).build());

        assertThat(recommend(jacket).noDataReason()).isEqualTo(NoDataReason.OUTER_NEEDS_PURCHASE);
    }

    @Test
    void 비교할_부위가_있는_옷이_없으면_추천하지_않는다() {
        RecommendationResult r = recommend(EVEN_TEE,
                garment(1, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, cm(TOTAL_LENGTH, 70.0)));

        assertThat(r.status()).isEqualTo(RecommendationStatus.NO_DATA);
        assertThat(r.noDataReason()).isEqualTo(NoDataReason.NO_COMPARABLE_ITEMS);
    }

    @Test
    void 비교할_부위가_없는_옷은_근거_수에서_빠진다() {
        RecommendationResult r = recommend(EVEN_TEE, teeWithChest(1, 54.0),
                garment(2, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, cm(TOTAL_LENGTH, 70.0)));

        assertThat(r.garmentCount()).isEqualTo(1);
        assertThat(r.ladder().points()).extracting(Point::garmentId).containsExactly(1L);
    }

    @Test
    void 사이즈표는_항목이_있는_사이즈가_둘_이상이어야_한다() {
        List<SizeOption> none = List.of();
        TargetProduct empty = top(SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, none);

        assertThat(recommend(empty, teeWithChest(1, 54.0)).noDataReason())
                .isEqualTo(NoDataReason.NO_COMPARABLE_ITEMS);
    }
}
