package com.fitory.size.domain.recommend;

import static com.fitory.size.domain.MeasurementItem.CHEST;
import static com.fitory.size.domain.MeasurementItem.TOTAL_LENGTH;
import static com.fitory.size.domain.recommend.RecommendFixtures.cm;
import static com.fitory.size.domain.recommend.RecommendFixtures.garment;
import static com.fitory.size.domain.recommend.RecommendFixtures.sizes;
import static com.fitory.size.domain.recommend.RecommendFixtures.top;
import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.size.domain.Fit;
import com.fitory.size.domain.SubType;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * 속성 테스트: 정답 위치 근처에 흩어진 기준 옷을 늘릴수록 전체 위치의 오차가 줄어든다.
 * 난수 기준값을 고정해 매번 같은 옷이 나온다. 새 라이브러리 없이 JUnit만 쓴다.
 */
class RecommenderPropertyTest {

    private static final long SEED = 20261208L;
    private static final int TRIALS = 300;

    /** 가슴 한 칸 2.5cm, 총장 한 칸 2cm. */
    private static final TargetProduct PRODUCT = top(SubType.SHORT_SLEEVE_TEE, Fit.REGULAR,
            sizes("XS", "S", "M", "L", "XL", "XXL")
                    .item(CHEST, 47.5, 50, 52.5, 55, 57.5, 60)
                    .item(TOTAL_LENGTH, 66, 68, 70, 72, 74, 76)
                    .build());

    private final Recommender recommender = new Recommender(RecommendationPolicy.defaults());

    @Test
    void 정답에_가까운_기준_옷을_늘릴수록_오차가_줄어든다() {
        Random random = new Random(SEED);
        double errorOf1 = meanAbsoluteError(random, 1);
        double errorOf4 = meanAbsoluteError(random, 4);
        double errorOf16 = meanAbsoluteError(random, 16);

        assertThat(errorOf4).isLessThan(errorOf1);
        assertThat(errorOf16).isLessThan(errorOf4);
    }

    /**
     * 시도마다 정답 위치를 1.0~4.0 사이에서 고르고, 옷마다 가슴과 총장을 정답 실측에서 표준편차 1.5cm로 흔든다.
     * 핏과 세부 유형도 섞되 실측은 그 핏으로 환산한 값으로 만든다. 전체 위치와 정답 위치의 차이 평균을 돌려준다.
     */
    private double meanAbsoluteError(Random random, int garmentCount) {
        double sum = 0;
        for (int t = 0; t < TRIALS; t++) {
            double truth = 1.0 + random.nextDouble() * 3.0;
            double trueChest = 47.5 + 2.5 * truth;
            double trueLength = 66 + 2 * truth;
            List<Candidate> garments = new ArrayList<>();
            for (int g = 0; g < garmentCount; g++) {
                Fit fit = random.nextBoolean() ? Fit.REGULAR : Fit.OVER;
                double fitShift = fit == Fit.OVER ? 9.5 : 0;
                SubType subType = random.nextBoolean() ? SubType.SHORT_SLEEVE_TEE : SubType.SWEATSHIRT;
                garments.add(garment(g + 1, subType, fit, cm(
                        CHEST, round1(trueChest + fitShift + random.nextGaussian() * 1.5),
                        TOTAL_LENGTH, round1(trueLength + random.nextGaussian() * 1.5))));
            }
            RecommendationResult r = recommender.recommend(PRODUCT, garments, Optional.empty());
            sum += Math.abs(r.ladder().position() - truth);
        }
        return sum / TRIALS;
    }

    /** 판매자 실측처럼 0.1cm 단위로 적는다. */
    private static double round1(double cm) {
        return Math.round(cm * 10) / 10.0;
    }
}
