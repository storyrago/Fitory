package com.fitory.size.domain.recommend;

import com.fitory.size.domain.MeasurementItem;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 추천 계산의 설정값. 값은 application.yml의 size.recommendation에 있고 기본값의 근거는 README "사이즈 추천 > 계산 방식"에 있다.
 * 경험칙에서 온 값이라 "실사용 정확도 미검증"이다. 단위 테스트는 defaults()를 쓴다.
 * 값을 바꾸면 README 근거 표를 먼저 고친다.
 *
 * @param closeFractionMin 전체 위치의 소수 부분이 이 값 이상이고
 * @param closeFractionMax 이 값 이하이면 근소
 * @param closeWeightShare 추천 사이즈를 가리키는 옷의 가중치 합이 전체의 이 비율 미만이면 근소
 * @param outOfRangeSteps  끝 사이즈에서 이 칸 수를 넘게 벗어나면 범위 밖
 * @param minStepCm        한 칸 길이가 이 값보다 작으면 부위 가중치를 (한 칸 길이 ÷ 이 값)으로 줄인다
 * @param shirtChestCm     셔츠와 앞이 막힌 상의 사이의 가슴 보정(가설)
 * @param itemPositionClampSteps 부위 하나의 위치를 맨 작은 사이즈에서 이 칸 수 아래, 맨 큰 사이즈에서 이 칸 수 위까지로 자른다.
 *                         outOfRangeSteps보다 커야 범위 밖 판정이 나올 수 있다
 * @param crossCategoryWarningShare 아우터 추천에서 상의 비중이 이 값 이상이면 주의 문구를 보인다(2-B 4.4)
 * @param fitSteps         핏 한 단계마다 더하는 둘레(6.3 표)
 * @param weights          후보 가중치 배율(6.5 표)
 */
@ConfigurationProperties("size.recommendation")
public record RecommendationPolicy(double closeFractionMin, double closeFractionMax, double closeWeightShare,
                                   double outOfRangeSteps, double minStepCm, double shirtChestCm,
                                   double itemPositionClampSteps, double crossCategoryWarningShare,
                                   FitSteps fitSteps, Weights weights) {

    public RecommendationPolicy {
        // 부위 위치를 범위 밖 한계 안쪽에서 자르면 옷 위치가 그 한계를 넘을 수 없어 "가장 큰 사이즈도 작음"이 영영 나오지 않는다
        if (itemPositionClampSteps <= outOfRangeSteps) {
            throw new IllegalArgumentException(
                    "size.recommendation.item-position-clamp-steps는 out-of-range-steps보다 커야 합니다: "
                            + itemPositionClampSteps + " <= " + outOfRangeSteps);
        }
    }

    /** 각 목록은 [슬림→레귤러, 레귤러→세미오버, 세미오버→오버] 순서의 cm. */
    public record FitSteps(List<Double> chest, List<Double> thigh, List<Double> hip) {

        public FitSteps {
            chest = threeSteps(chest, "chest");
            thigh = threeSteps(thigh, "thigh");
            hip = threeSteps(hip, "hip");
        }

        /** 핏 보정을 하는 둘레 항목이면 단계별 값, 아니면 빈 목록. */
        public List<Double> forItem(MeasurementItem item) {
            return switch (item) {
                case CHEST -> chest;
                case THIGH -> thigh;
                case HIP -> hip;
                default -> List.of();
            };
        }

        private static List<Double> threeSteps(List<Double> steps, String name) {
            if (steps == null || steps.size() != 3) {
                throw new IllegalArgumentException("size.recommendation.fit-steps." + name + "는 값 3개여야 합니다");
            }
            return List.copyOf(steps);
        }
    }

    /**
     * 후보 가중치 배율. crossCategory는 상의로 아우터를 볼 때(세부 유형 배율 대신 곱한다),
     * fitFeedbackGood은 잘 맞음, fitFeedbackOff는 큼·작음 표시.
     */
    public record Weights(double semiOver, double over, double subTypeDiffers, double usualSize,
                          double crossCategory, double fitFeedbackGood, double fitFeedbackOff) {}

    /** application.yml과 같은 값. 값을 바꾸면 README 근거 표를 먼저 고친다. */
    public static RecommendationPolicy defaults() {
        return new RecommendationPolicy(0.35, 0.65, 0.5, 0.5, 1.0, 6.0, 1.0, 0.5,
                new FitSteps(List.of(2.5, 4.5, 5.0), List.of(2.0, 2.0, 2.0), List.of(1.5, 1.5, 1.5)),
                new Weights(0.7, 0.5, 0.5, 0.5, 0.3, 1.5, 0.3));
    }
}
