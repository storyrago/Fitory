package com.fitory.size.domain.recommend;

import static com.fitory.size.domain.MeasurementItem.CHEST;
import static com.fitory.size.domain.MeasurementItem.HEM;
import static com.fitory.size.domain.MeasurementItem.HIP;
import static com.fitory.size.domain.MeasurementItem.SHOULDER;
import static com.fitory.size.domain.MeasurementItem.SLEEVE;
import static com.fitory.size.domain.MeasurementItem.THIGH;
import static com.fitory.size.domain.MeasurementItem.TOTAL_LENGTH;

import com.fitory.size.domain.Category;
import com.fitory.size.domain.Fit;
import com.fitory.size.domain.FitFeedback;
import com.fitory.size.domain.MeasurementItem;
import com.fitory.size.domain.ShoulderType;
import com.fitory.size.domain.Silhouette;
import com.fitory.size.domain.SubType;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 후보를 보고 있는 상품에 맞춘다. 순서: 비교할 수 없는 항목 빼기 → 핏 맞추기 → 앞트임 보정, 그리고 가중치.
 * 상의로 아우터를 볼 때는 가슴만 남기고 앞트임 보정을 한다(2-B 4.2).
 */
final class CandidateAdjuster {

    /** 평소 사이즈 가상 옷을 셔츠 보정에서 볼 때의 종류. 앞이 막힌 상의라면 어느 것이든 같다. */
    private static final SubType CLOSED_FRONT_TOP = SubType.SHORT_SLEEVE_TEE;

    private final RecommendationPolicy policy;

    CandidateAdjuster(RecommendationPolicy policy) {
        this.policy = policy;
    }

    AdjustedCandidate adjust(Candidate candidate, TargetProduct product) {
        Set<MeasurementItem> excluded = excludedItems(candidate, product);
        Map<MeasurementItem, Double> values = new EnumMap<>(MeasurementItem.class);
        candidate.measurements().forEach((item, cm) -> {
            if (!excluded.contains(item)) {
                values.put(item, cm.doubleValue());
            }
        });

        Fit from = effectiveFit(candidate.fit());
        Fit to = effectiveFit(product.fit());
        for (MeasurementItem item : circumferenceItems(product.category())) {
            double shift = cumulative(item, to) - cumulative(item, from);
            values.computeIfPresent(item, (k, cm) -> cm + shift);
        }

        double frontShift = frontOpeningShift(candidate, product);
        if (frontShift != 0) {
            values.computeIfPresent(CHEST, (k, cm) -> cm + frontShift);
        }
        return new AdjustedCandidate(candidate, weight(candidate, product), values);
    }

    /**
     * 상품과 후보가 다르게 만들어져 비교할 수 없는 항목. 보정값을 새로 만들지 않고 빼는 것으로 처리한다.
     * 상의(TOP)는 드롭숄더·세부 유형·핏이 다르면 그 차이로 달라지는 길이·폭 부위를 함께 뺀다. 아우터에는 이 상의
     * 규칙을 쓰지 않는다(아우터 세부 유형 차이는 README 한계). 바지는 핏이 다르면 밑단을 뺀다.
     */
    static Set<MeasurementItem> excludedItems(Candidate c, TargetProduct p) {
        // 2-B 4.2 상의 → 아우터는 가슴만 비교한다. 총장·어깨·소매는 두 카테고리 사이의 보정 근거가 없다
        if (c.crossCategory(p.category())) {
            Set<MeasurementItem> all = EnumSet.allOf(MeasurementItem.class);
            all.remove(CHEST);
            return all;
        }
        Set<MeasurementItem> out = EnumSet.noneOf(MeasurementItem.class);
        boolean top = p.category() == Category.TOP;
        if (onlyOne(c.shoulderType() == ShoulderType.DROP, p.shoulderType() == ShoulderType.DROP)) {
            out.add(SHOULDER);
            // 드롭숄더는 어깨선이 팔 쪽으로 내려와 소매를 재는 시작점도 달라진다
            if (top) {
                out.add(SLEEVE);
            }
        }
        // 상의는 세부 유형마다 기장과 소매 길이가 다르게 만들어진다(셔츠가 니트보다 길다 등)
        if (top && c.subType() != null && p.subType() != null && c.subType() != p.subType()) {
            out.addAll(List.of(TOTAL_LENGTH, SLEEVE));
        }
        // 핏 맞추기는 둘레만 한다. 핏에 따라 같이 넓어지는 상의 어깨와 바지 밑단은 빼서 둘레만 남긴다
        if (effectiveFit(c.fit()) != effectiveFit(p.fit())) {
            if (top) {
                out.add(SHOULDER);
            } else if (p.category() == Category.BOTTOM) {
                out.add(HEM);
            }
        }
        if (c.silhouette() != null && p.silhouette() != null && c.silhouette() != p.silhouette()) {
            out.add(HEM);
        }
        if (onlyOne(c.silhouette() == Silhouette.BALLOON, p.silhouette() == Silhouette.BALLOON)) {
            out.addAll(List.of(THIGH, HIP));
        }
        if (onlyOne(c.subType() == SubType.SHORTS, p.subType() == SubType.SHORTS)) {
            out.addAll(List.of(TOTAL_LENGTH, HEM));
        }
        if (onlyOne(c.subType() == SubType.SHORT_SLEEVE_TEE, p.subType() == SubType.SHORT_SLEEVE_TEE)) {
            out.add(SLEEVE);
        }
        // 코트는 총장이 다른 아우터보다 30cm 넘게 길어 사이즈와 상관없이 총장이 어긋난다
        if (onlyOne(c.subType() == SubType.COAT, p.subType() == SubType.COAT)) {
            out.add(TOTAL_LENGTH);
        }
        return out;
    }

    /** 핏이 비어 있으면 레귤러로 본다. */
    private static Fit effectiveFit(Fit fit) {
        return fit == null ? Fit.REGULAR : fit;
    }

    /** 표시 없는 레귤러 구매 = 1.0에 배율을 곱한다(2-A 6.5, 2-B 4.3). */
    double weight(Candidate c, TargetProduct p) {
        RecommendationPolicy.Weights w = policy.weights();
        double weight = 1.0;
        if (c.fit() == Fit.SEMI_OVER) {
            weight *= w.semiOver();
        } else if (c.fit() == Fit.OVER) {
            weight *= w.over();
        }
        if (c.crossCategory(p.category())) {
            // 카테고리가 다르면 세부 유형은 늘 다르므로 세부 유형 배율은 곱하지 않는다
            weight *= w.crossCategory();
        } else if (c.subType() != null && p.subType() != null && c.subType() != p.subType()) {
            weight *= w.subTypeDiffers();
        }
        if (c.usualSize()) {
            weight *= w.usualSize();
        }
        if (c.fitFeedback() == FitFeedback.GOOD) {
            weight *= w.fitFeedbackGood();
        } else if (c.fitFeedback() == FitFeedback.LOOSE || c.fitFeedback() == FitFeedback.TIGHT) {
            weight *= w.fitFeedbackOff();
        }
        return weight;
    }

    /** 핏 맞추기를 하는 둘레 항목. 길이 항목과 허리는 그대로 둔다. */
    private static List<MeasurementItem> circumferenceItems(Category category) {
        return category == Category.BOTTOM ? List.of(THIGH, HIP) : List.of(CHEST);
    }

    /** 슬림에서 이 핏까지 더한 둘레. 두 핏의 차이가 한 핏에서 다른 핏으로 옮길 때 더할 값이다. */
    private double cumulative(MeasurementItem item, Fit fit) {
        List<Double> steps = policy.fitSteps().forItem(item);
        int level = switch (fit) {
            case SLIM -> 0;
            case REGULAR -> 1;
            case SEMI_OVER -> 2;
            case OVER -> 3;
        };
        double sum = 0;
        for (int i = 0; i < level && i < steps.size(); i++) {
            sum += steps.get(i);
        }
        return sum;
    }

    /**
     * 앞트임 차이로 가슴에 더할 값. 평소 사이즈 가상 옷은 앞이 막힌 상의로 본다(여유분 레귤러·세미오버·오버가
     * 앞이 막힌 옷 식에서 왔다).
     * - 상의 → 아우터: 아우터는 모두 앞이 열리는 옷으로 본다. 앞이 막힌 상의는 +셔츠 보정값, 셔츠는 0(2-B 4.2).
     * - 상의 → 상의: 둘 중 하나만 셔츠일 때 셔츠 후보는 −, 앞이 막힌 후보는 +셔츠 보정값(2-A 6.3).
     * - 그 밖(아우터 → 아우터, 바지, 세부 유형을 모르는 기준 옷): 0.
     */
    private double frontOpeningShift(Candidate candidate, TargetProduct p) {
        SubType kind = candidate.usualSize() ? CLOSED_FRONT_TOP : candidate.subType();
        if (candidate.crossCategory(p.category())) {
            return kind == SubType.SHIRT ? 0 : policy.shirtChestCm();
        }
        if (p.category() != Category.TOP || p.subType() == null || kind == null) {
            return 0;
        }
        if (!onlyOne(kind == SubType.SHIRT, p.subType() == SubType.SHIRT)) {
            return 0;
        }
        return kind == SubType.SHIRT ? -policy.shirtChestCm() : policy.shirtChestCm();
    }

    private static boolean onlyOne(boolean a, boolean b) {
        return a != b;
    }
}
