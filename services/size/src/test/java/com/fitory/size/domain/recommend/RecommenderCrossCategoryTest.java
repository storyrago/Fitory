package com.fitory.size.domain.recommend;

import static com.fitory.size.domain.MeasurementItem.CHEST;
import static com.fitory.size.domain.MeasurementItem.SHOULDER;
import static com.fitory.size.domain.MeasurementItem.SLEEVE;
import static com.fitory.size.domain.MeasurementItem.TOTAL_LENGTH;
import static com.fitory.size.domain.recommend.RecommendFixtures.cm;
import static com.fitory.size.domain.recommend.RecommendFixtures.garment;
import static com.fitory.size.domain.recommend.RecommendFixtures.outer;
import static com.fitory.size.domain.recommend.RecommendFixtures.sizes;
import static com.fitory.size.domain.recommend.RecommendFixtures.top;
import static com.fitory.size.domain.recommend.RecommendFixtures.usualTop;
import static com.fitory.size.domain.recommend.RecommendFixtures.withFeedback;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.fitory.size.domain.Category;
import com.fitory.size.domain.Fit;
import com.fitory.size.domain.FitFeedback;
import com.fitory.size.domain.SubType;
import com.fitory.size.domain.recommend.RecommendationResult.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** 2-B 설계서 4장: 상의로 아우터 보기, 상의 비중과 주의 문구, 핏 표시. */
class RecommenderCrossCategoryTest {

    private final Recommender recommender = new Recommender(RecommendationPolicy.defaults());

    /** 4.5의 재킷 레귤러. 가슴 한 칸 2.5cm. 상의 후보와 비교하지 않는 부위도 넣는다. */
    private static final TargetProduct JACKET = outer(SubType.JACKET, Fit.REGULAR, sizes("S", "M", "L", "XL")
            .item(CHEST, 56, 58.5, 61, 63.5)
            .item(TOTAL_LENGTH, 68, 70, 72, 74)
            .item(SHOULDER, 45, 46.5, 48, 49.5)
            .item(SLEEVE, 61, 62, 63, 64)
            .build());

    /** 가슴만 있는 재킷. 산 재킷의 위치가 가슴으로만 정해지게 할 때 쓴다. */
    private static final TargetProduct CHEST_JACKET = outer(SubType.JACKET, Fit.REGULAR,
            sizes("S", "M", "L", "XL").item(CHEST, 56, 58.5, 61, 63.5).build());

    private static Candidate jacket(long id, double chest) {
        return garment(id, SubType.JACKET, Fit.REGULAR, cm(CHEST, chest));
    }

    private static Candidate tee(long id, double chest) {
        return garment(id, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, cm(CHEST, chest));
    }

    private RecommendationResult recommend(TargetProduct product, List<Candidate> candidates) {
        return recommender.recommend(product, candidates, Optional.empty());
    }

    // 정답 픽스처 (4.5)

    @Test
    void 계산_예시_산_재킷과_반팔티면_M_또는_L이고_주의_문구가_없다() {
        RecommendationResult r = recommend(CHEST_JACKET, List.of(jacket(1, 59.0), tee(2, 55.5)));

        assertThat(r.status()).isEqualTo(RecommendationStatus.CLOSE);
        assertThat(r.sizes()).containsExactly("M", "L");
        List<Point> points = r.ladder().points();
        assertThat(points.get(0).position()).isCloseTo(1.2, within(1e-9));
        assertThat(points.get(0).sourceCategory()).isEqualTo(Category.OUTER);
        assertThat(points.get(1).position()).isCloseTo(2.2, within(1e-9));
        assertThat(points.get(1).sourceCategory()).isEqualTo(Category.TOP);
        assertThat(r.ladder().position()).isCloseTo((1.2 * 1.0 + 2.2 * 0.3) / 1.3, within(1e-9));
        assertThat(r.crossCategoryShare()).isCloseTo(0.3 / 1.3, within(1e-9));
        assertThat(r.crossCategoryWarning()).isFalse();
        assertThat(r.garmentCount()).isEqualTo(2);
    }

    @Test
    void 계산_예시_반팔티만_있으면_추천_L이고_주의_문구가_있다() {
        RecommendationResult r = recommend(JACKET, List.of(tee(2, 55.5)));

        assertThat(r.status()).isEqualTo(RecommendationStatus.RECOMMENDED);
        assertThat(r.sizes()).containsExactly("L");
        assertThat(r.ladder().position()).isCloseTo(2.2, within(1e-9));
        assertThat(r.crossCategoryShare()).isCloseTo(1.0, within(1e-9));
        assertThat(r.crossCategoryWarning()).isTrue();
        // 상의는 가슴만 비교하므로 총장·어깨·소매는 비교하지 못한 항목이다
        assertThat(r.missingItems()).containsExactlyInAnyOrder(TOTAL_LENGTH, SHOULDER, SLEEVE);
    }

    @Test
    void 상의_평소_사이즈만_있어도_아우터를_추천한다() {
        RecommendationResult r = recommend(JACKET, List.of(usualTop("M", Fit.REGULAR, cm(CHEST, 50.0))));

        assertThat(r.status()).isEqualTo(RecommendationStatus.RECOMMENDED);
        assertThat(r.sizes()).containsExactly("S");
        assertThat(r.usesUsualSize()).isTrue();
        assertThat(r.garmentCount()).isZero();
        assertThat(r.crossCategoryWarning()).isTrue();
        assertThat(r.ladder().points().getFirst().sourceCategory()).isEqualTo(Category.TOP);
    }

    @Test
    void 아우터에_후보가_없으면_평소_사이즈를_입력하라고_한다() {
        assertThat(recommend(JACKET, List.of()).noDataReason()).isEqualTo(NoDataReason.NO_PROFILE);
    }

    @Test
    void 상의_상품은_상의_비중이_0이고_주의_문구가_없다() {
        TargetProduct tee = top(SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, sizes("M", "L").item(CHEST, 52, 54).build());

        RecommendationResult r = recommend(tee, List.of(tee(1, 53.0)));

        assertThat(r.crossCategoryShare()).isZero();
        assertThat(r.crossCategoryWarning()).isFalse();
    }

    @Test
    void 사이즈가_하나인_아우터도_상의_비중을_준다() {
        TargetProduct free = outer(SubType.JACKET, Fit.REGULAR, sizes("FREE").item(CHEST, 60).build());

        RecommendationResult r = recommend(free, List.of(tee(1, 55.5)));

        assertThat(r.status()).isEqualTo(RecommendationStatus.SINGLE_SIZE);
        assertThat(r.crossCategoryShare()).isCloseTo(1.0, within(1e-9));
        assertThat(r.crossCategoryWarning()).isTrue();
    }

    @Test
    void 상의_비중이_정확히_0_5이면_주의_문구를_보인다() {
        // 재킷에 작음 표시 1.0 × 0.3 = 0.3, 반팔티 0.3 → 0.3 ÷ 0.6 = 0.5
        Candidate tightJacket = withFeedback(jacket(1, 59.0), FitFeedback.TIGHT);

        RecommendationResult r = recommend(CHEST_JACKET, List.of(tightJacket, tee(2, 55.5)));

        assertThat(r.crossCategoryShare()).isCloseTo(0.5, within(1e-9));
        assertThat(r.crossCategoryWarning()).isTrue();
    }

    // 성질 (10.2)

    @Test
    void 상의_후보의_가슴_외_부위는_결과에_영향을_주지_않는다() {
        Random random = new Random(20261209);
        for (int i = 0; i < 300; i++) {
            double chest = 50 + random.nextDouble() * 12;
            Candidate base = garment(2, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, cm(CHEST, chest));
            Candidate noisy = garment(2, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, cm(CHEST, chest,
                    TOTAL_LENGTH, 50 + random.nextDouble() * 40,
                    SHOULDER, 35 + random.nextDouble() * 20,
                    SLEEVE, 15 + random.nextDouble() * 50));

            double expected = recommend(JACKET, List.of(jacket(1, 59.0), base)).ladder().position();
            assertThat(recommend(JACKET, List.of(jacket(1, 59.0), noisy)).ladder().position())
                    .as("가슴 %.2f", chest).isCloseTo(expected, within(1e-9));
        }
    }

    @Test
    void 같은_상의_근거에_산_아우터를_더할수록_상의_비중이_줄어든다() {
        List<Candidate> candidates = new ArrayList<>(List.of(tee(11, 55.5), tee(12, 54.0),
                usualTop("L", Fit.REGULAR, cm(CHEST, 54.0))));
        double previous = recommend(JACKET, candidates).crossCategoryShare();
        assertThat(previous).isCloseTo(1.0, within(1e-9));
        for (int i = 1; i <= 5; i++) {
            candidates.add(jacket(i, 57 + i));
            double share = recommend(JACKET, candidates).crossCategoryShare();
            assertThat(share).as("아우터 %d벌", i).isLessThan(previous);
            previous = share;
        }
    }

    @Test
    void 잘_맞음은_그_옷_쪽으로만_당기고_큼_작음은_그_옷에서만_멀어지게_한다() {
        Random random = new Random(1209);
        for (int i = 0; i < 300; i++) {
            Candidate a = garment(1, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, cm(CHEST, 50 + random.nextDouble() * 12));
            Candidate b = garment(2, SubType.SWEATSHIRT, Fit.REGULAR, cm(CHEST, 50 + random.nextDouble() * 12));
            TargetProduct tee = top(SubType.SHORT_SLEEVE_TEE, Fit.REGULAR,
                    sizes("S", "M", "L", "XL").item(CHEST, 50, 52.5, 55, 57.5).build());

            RecommendationResult plain = recommender.recommend(tee, List.of(a, b), Optional.empty());
            double pa = plain.ladder().points().get(0).position();
            double pb = plain.ladder().points().get(1).position();
            if (Math.abs(pa - pb) < 1e-6) {
                continue;
            }
            double before = Math.abs(plain.ladder().position() - pa);
            for (FitFeedback f : FitFeedback.values()) {
                double after = Math.abs(recommender.recommend(tee, List.of(withFeedback(a, f), b), Optional.empty())
                        .ladder().position() - pa);
                if (f == FitFeedback.GOOD) {
                    assertThat(after).as("잘 맞음 %d", i).isLessThan(before);
                } else {
                    assertThat(after).as("%s %d", f, i).isGreaterThan(before);
                }
            }
        }
    }
}
