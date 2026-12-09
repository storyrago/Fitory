package com.fitory.size.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.size.application.product.SizeOption;
import com.fitory.size.domain.Category;
import com.fitory.size.domain.Fit;
import com.fitory.size.domain.MeasurementItem;
import com.fitory.size.domain.ShoulderType;
import com.fitory.size.domain.SubType;
import com.fitory.size.domain.recommend.Candidate;
import com.fitory.size.domain.recommend.RecommendationPolicy;
import com.fitory.size.domain.recommend.RecommendationResult;
import com.fitory.size.domain.recommend.Recommender;
import com.fitory.size.domain.recommend.TargetProduct;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class RecommendationResponseTest {

    private static Map<MeasurementItem, BigDecimal> chestAndLength(String chest, String length) {
        return Map.of(MeasurementItem.CHEST, new BigDecimal(chest), MeasurementItem.TOTAL_LENGTH, new BigDecimal(length));
    }

    private static Candidate garment(long id, SubType subType, Fit fit, String chest, String length) {
        return new Candidate("옷" + id, id, false, subType, fit, ShoulderType.NORMAL, null, chestAndLength(chest, length));
    }

    @Test
    void 위치는_소수_둘째_자리까지_반올림하고_basis를_묶는다() {
        TargetProduct product = new TargetProduct(Category.TOP, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR,
                ShoulderType.NORMAL, null, List.of(
                new SizeOption(44, "S", chestAndLength("50", "68")),
                new SizeOption(45, "M", chestAndLength("52.5", "70")),
                new SizeOption(46, "L", chestAndLength("55", "72")),
                new SizeOption(47, "XL", chestAndLength("57.5", "74"))));
        RecommendationResult result = new Recommender(RecommendationPolicy.defaults()).recommend(product, List.of(
                garment(1, SubType.SWEATSHIRT, Fit.REGULAR, "54", "71"),
                garment(2, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, "55.5", "72.5"),
                garment(3, SubType.SHORT_SLEEVE_TEE, Fit.OVER, "64", "73")), Optional.empty());

        RecommendationResponse r = RecommendationResponse.from(result);

        // 2.05, 2.225 → 2.23
        assertThat(r.ladder().position()).isEqualTo(2.05);
        assertThat(r.ladder().points()).extracting(RecommendationResponse.PointResponse::position)
                .containsExactly(1.6, 2.23, 2.15);
        assertThat(r.basis()).isEqualTo(new RecommendationResponse.Basis(3, false, 0.0, false));
        assertThat(r.ladder().points()).extracting(RecommendationResponse.PointResponse::sourceCategory)
                .containsOnly(Category.TOP);
        assertThat(r.summary()).isEqualTo(new RecommendationResult.Summary(1, 2, "옷3"));
    }

    private static double ladderPositionOf(double position) {
        RecommendationResult.Ladder ladder = new RecommendationResult.Ladder(List.of("S", "M"), position, List.of());
        RecommendationResult result = new RecommendationResult(com.fitory.size.domain.recommend.RecommendationStatus.RECOMMENDED,
                Category.TOP, List.of("M"), null, 1, false, 0.0, false, ladder, null, List.of(), List.of(), null);
        return RecommendationResponse.from(result).ladder().position();
    }

    @Test
    void 수학적으로_x_xx5인_위치는_부동소수_오차로_내림되지_않는다() {
        double computed = 0.1 * 20 + 0.01 + 0.005; // 2.015여야 하지만 2.0149999999999997

        assertThat(computed).isLessThan(2.015);
        assertThat(ladderPositionOf(computed)).isEqualTo(2.02);
        assertThat(ladderPositionOf(2.0375)).isEqualTo(2.04);
    }

    @Test
    void 로그인하지_않았으면_LOGIN_REQUIRED와_빈_값이다() {
        RecommendationResponse r = RecommendationResponse.from(RecommendationResult.loginRequired());

        assertThat(r.status().name()).isEqualTo("LOGIN_REQUIRED");
        assertThat(r.sizes()).isEmpty();
        assertThat(r.basis()).isEqualTo(new RecommendationResponse.Basis(0, false, 0.0, false));
        assertThat(r.ladder()).isNull();
        assertThat(r.summary()).isNull();
        assertThat(r.category()).isNull();
    }

    @Test
    void 상의_비중은_소수_둘째_자리까지_반올림한다() {
        RecommendationResult.Ladder ladder = new RecommendationResult.Ladder(List.of("S", "M"), 1.0, List.of());
        RecommendationResult result = new RecommendationResult(com.fitory.size.domain.recommend.RecommendationStatus.CLOSE,
                Category.OUTER, List.of("M", "L"), null, 2, false, 0.3 / 1.3, false, ladder, null, List.of(), List.of(), null);

        assertThat(RecommendationResponse.from(result).basis().crossCategoryShare()).isEqualTo(0.23);
    }
}
