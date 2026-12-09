package com.fitory.size.domain.recommend;

import static com.fitory.size.domain.MeasurementItem.CHEST;
import static com.fitory.size.domain.MeasurementItem.SHOULDER;
import static com.fitory.size.domain.MeasurementItem.SLEEVE;
import static com.fitory.size.domain.MeasurementItem.TOTAL_LENGTH;
import static com.fitory.size.domain.recommend.RecommendFixtures.cm;
import static com.fitory.size.domain.recommend.RecommendFixtures.garment;
import static com.fitory.size.domain.recommend.RecommendFixtures.sizes;
import static com.fitory.size.domain.recommend.RecommendFixtures.top;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.fitory.size.domain.Fit;
import com.fitory.size.domain.MeasurementItem;
import com.fitory.size.domain.SubType;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * 판정 단계의 경계. 지금 규칙이 이 경우에 어떻게 판정하는지를 고정하고 README 표와 맞춘다.
 * 기대값은 설정(부위 자르기 칸 수, 범위 밖 칸 수)에서 계산한다.
 */
class RecommenderBoundaryTest {

    private final RecommendationPolicy policy = RecommendationPolicy.defaults();
    private final Recommender recommender = new Recommender(policy);

    /** 네 부위 모두 한 칸이 같은 긴팔티 레귤러. 사이즈 0~3. */
    private static final TargetProduct LONG_TEE = top(SubType.LONG_SLEEVE_TEE, Fit.REGULAR,
            sizes("S", "M", "L", "XL")
                    .item(TOTAL_LENGTH, 66, 68, 70, 72)
                    .item(SHOULDER, 44, 46, 48, 50)
                    .item(CHEST, 50, 52, 54, 56)
                    .item(SLEEVE, 58, 60, 62, 64)
                    .build());

    private static final List<MeasurementItem> ITEMS = List.of(TOTAL_LENGTH, SHOULDER, CHEST, SLEEVE);

    /**
     * 네 부위 중 k개가 가장 작은 사이즈보다 아주 멀리(20칸) 작고 나머지는 가장 작은 사이즈와 같다.
     * 부위는 끝에서 자르는 칸 수까지만 세므로 옷 위치는 −k × 자르는 칸 수 ÷ 4다.
     * 범위 밖은 이 위치가 범위 밖 칸 수를 넘을 때만이다. 기본값이면 네 부위 중 셋이 벗어나야 범위 밖이다.
     */
    @Test
    void 부위_중_일부만_멀리_벗어나면_부위_가중치의_과반이_벗어나야_범위_밖이다() {
        for (int k = 0; k <= ITEMS.size(); k++) {
            Map<MeasurementItem, BigDecimal> m = new EnumMap<>(MeasurementItem.class);
            for (int i = 0; i < ITEMS.size(); i++) {
                double smallest = LONG_TEE.sizes().getFirst().measurements().get(ITEMS.get(i)).doubleValue();
                m.put(ITEMS.get(i), BigDecimal.valueOf(i < k ? smallest - 40 : smallest));
            }
            RecommendationResult r = recommender.recommend(LONG_TEE,
                    List.of(garment(1, SubType.LONG_SLEEVE_TEE, Fit.REGULAR, m)), Optional.empty());

            double expected = -k * policy.itemPositionClampSteps() / ITEMS.size();
            assertThat(r.ladder().position()).as("벗어난 부위 %d개", k).isCloseTo(expected, within(1e-9));
            boolean outOfRange = -expected > policy.outOfRangeSteps() + 1e-9;
            assertThat(r.status()).as("벗어난 부위 %d개", k)
                    .isEqualTo(outOfRange ? RecommendationStatus.TOO_LARGE : RecommendationStatus.RECOMMENDED);
            if (!outOfRange) {
                assertThat(r.sizes()).containsExactly("S");
            }
        }
    }

    @Test
    void 기본값에서는_네_부위_중_둘이_아무리_벗어나도_가장_작은_사이즈를_추천한다() {
        Map<MeasurementItem, BigDecimal> m = new EnumMap<>(cm(TOTAL_LENGTH, 66, SHOULDER, 44, CHEST, 50, SLEEVE, 58));
        m.put(CHEST, BigDecimal.valueOf(10));
        m.put(SHOULDER, BigDecimal.valueOf(10));

        RecommendationResult r = recommender.recommend(LONG_TEE,
                List.of(garment(1, SubType.LONG_SLEEVE_TEE, Fit.REGULAR, m)), Optional.empty());

        assertThat(r.status()).isEqualTo(RecommendationStatus.RECOMMENDED);
        assertThat(r.sizes()).containsExactly("S");
    }

    /** 가중치가 같은 옷 두 벌이 2.0과 4.0. 전체 위치가 정확히 3.0이라 이웃이 없고, 3을 가리키는 옷이 없어도 단일 추천이다. */
    @Test
    void 전체_위치가_정수이면_추천_사이즈를_가리키는_옷이_없어도_단일_추천이다() {
        TargetProduct tee = top(SubType.SHORT_SLEEVE_TEE, Fit.REGULAR,
                sizes("XS", "S", "M", "L", "XL", "XXL").item(CHEST, 48, 50, 52, 54, 56, 58).build());

        RecommendationResult exact = recommender.recommend(tee, List.of(
                garment(1, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, cm(CHEST, 52)),
                garment(2, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, cm(CHEST, 56))), Optional.empty());
        RecommendationResult tilted = recommender.recommend(tee, List.of(
                garment(1, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, cm(CHEST, 52)),
                garment(2, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, cm(CHEST, 56.1))), Optional.empty());

        assertThat(exact.ladder().position()).isCloseTo(3.0, within(1e-9));
        assertThat(exact.status()).isEqualTo(RecommendationStatus.RECOMMENDED);
        assertThat(exact.sizes()).containsExactly("L");
        // 조금이라도 기울면 지지 약함으로 근소가 된다
        assertThat(tilted.status()).isEqualTo(RecommendationStatus.CLOSE);
        assertThat(tilted.sizes()).containsExactly("L", "XL");
    }

    /**
     * 근소의 둘째 후보는 "전체 위치가 기운 쪽의 이웃"이다. 옷마다의 지지와는 따로 정해진다.
     * 옷 네 벌(위치 0, 0, 2, 3)이면 전체 1.25 → S를 가리키는 옷이 없어 근소이고, 둘째 후보는 M이다.
     */
    @Test
    void 근소의_첫째_후보는_가리키는_옷이_없을_수_있고_둘째_후보는_기운_쪽_이웃이다() {
        TargetProduct tee = top(SubType.SHORT_SLEEVE_TEE, Fit.REGULAR,
                sizes("XS", "S", "M", "L", "XL").item(CHEST, 48, 50, 52, 54, 56).build());
        List<Candidate> garments = new ArrayList<>();
        double[] chest = {48, 48, 52, 54};
        for (int i = 0; i < chest.length; i++) {
            garments.add(garment(i + 1, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, cm(CHEST, chest[i])));
        }

        RecommendationResult r = recommender.recommend(tee, garments, Optional.empty());

        assertThat(r.ladder().position()).isCloseTo(1.25, within(1e-9));
        assertThat(r.status()).isEqualTo(RecommendationStatus.CLOSE);
        assertThat(r.sizes()).containsExactly("S", "M");
        assertThat(r.ladder().points()).extracting(RecommendationResult.Point::position)
                .noneMatch(p -> Math.abs(p - 1.0) < 0.5);
    }
}
