package com.fitory.size.domain.recommend;

import static com.fitory.size.domain.MeasurementItem.CHEST;
import static com.fitory.size.domain.MeasurementItem.THIGH;
import static com.fitory.size.domain.MeasurementItem.TOTAL_LENGTH;
import static com.fitory.size.domain.MeasurementItem.WAIST;

import com.fitory.size.application.product.SizeOption;
import com.fitory.size.domain.Category;
import com.fitory.size.domain.FitPreference;
import com.fitory.size.domain.MeasurementItem;
import com.fitory.size.domain.recommend.RecommendationResult.Difference;
import com.fitory.size.domain.recommend.RecommendationResult.Ladder;
import com.fitory.size.domain.recommend.RecommendationResult.Point;
import com.fitory.size.domain.recommend.RecommendationResult.Summary;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** 사이즈 사다리 계산과 판정(README "사이즈 추천 > 계산 방식"). 상태가 없고 DB나 HTTP를 모른다. */
public class Recommender {

    /** 0.35, 0.5 같은 경계값이 부동소수 오차로 반대쪽에 떨어지지 않게 하는 여유. */
    private static final double EPS = 1e-9;

    private final RecommendationPolicy policy;
    private final CandidateAdjuster adjuster;

    public Recommender(RecommendationPolicy policy) {
        this.policy = policy;
        this.adjuster = new CandidateAdjuster(policy);
    }

    /** 옷 한 벌의 사다리 위 위치. */
    private record Placed(AdjustedCandidate candidate, double position) {}

    public RecommendationResult recommend(TargetProduct product, List<Candidate> candidates,
                                          Optional<FitPreference> preference) {
        if (candidates.isEmpty()) {
            return RecommendationResult.noData(product.category(), NoDataReason.NO_PROFILE);
        }
        List<AdjustedCandidate> adjusted = candidates.stream().map(c -> adjuster.adjust(c, product)).toList();
        if (product.sizes().size() == 1) {
            return singleSize(product, adjusted);
        }
        return ladder(product, adjusted, preference.orElse(null));
    }

    private RecommendationResult ladder(TargetProduct product, List<AdjustedCandidate> adjusted,
                                        FitPreference preference) {
        Set<MeasurementItem> productItems = productItems(product);
        Map<MeasurementItem, ItemScale> scales = new EnumMap<>(MeasurementItem.class);
        for (MeasurementItem item : productItems) {
            ItemScale.of(item, product.sizes()).ifPresent(scale -> scales.put(item, scale));
        }

        int lastIndex = product.sizes().size() - 1;
        // ①② 옷마다 따로 상품과 비교한다. 비교할 부위가 하나도 없는 옷은 계산에서 빠진다
        Set<MeasurementItem> compared = EnumSet.noneOf(MeasurementItem.class);
        List<Placed> placed = new ArrayList<>();
        for (AdjustedCandidate candidate : adjusted) {
            double sum = 0;
            double weightSum = 0;
            for (Map.Entry<MeasurementItem, Double> e : candidate.values().entrySet()) {
                ItemScale scale = scales.get(e.getKey());
                if (scale == null) {
                    continue;
                }
                ItemScale.Placement p = scale.place(e.getValue());
                double itemWeight = Math.min(1.0, p.step() / policy.minStepCm());
                // 부위 하나가 사다리에서 멀리 벗어나도 끝에서 정해진 칸 수까지만 센다. 한 부위가 다른 부위를 덮지 않게 한다.
                // 옷 위치와 전체 위치는 자르지 않는다
                double position = Math.clamp(p.position(), -policy.itemPositionClampSteps(),
                        lastIndex + policy.itemPositionClampSteps());
                sum += itemWeight * position;
                weightSum += itemWeight;
                compared.add(e.getKey());
            }
            if (weightSum > 0) {
                placed.add(new Placed(candidate, sum / weightSum));
            }
        }
        if (placed.isEmpty()) {
            return RecommendationResult.noData(product.category(), NoDataReason.NO_COMPARABLE_ITEMS);
        }

        // ③ 6.5 가중치로 가중 평균한다
        double total = 0;
        double weighted = 0;
        for (Placed p : placed) {
            total += p.candidate().weight();
            weighted += p.candidate().weight() * p.position();
        }
        double overall = weighted / total;

        List<String> labels = product.sizes().stream().map(SizeOption::sizeLabel).toList();
        int last = labels.size() - 1;
        List<MeasurementItem> missing = productItems.stream().filter(i -> !compared.contains(i)).toList();

        // ④ 판정
        if (overall < -policy.outOfRangeSteps() - EPS) {
            return result(RecommendationStatus.TOO_LARGE, product, List.of(labels.getFirst()), null, 0,
                    labels, overall, placed, missing);
        }
        if (overall > last + policy.outOfRangeSteps() + EPS) {
            return result(RecommendationStatus.TOO_SMALL, product, List.of(labels.getLast()), null, last,
                    labels, overall, placed, missing);
        }
        int recommended = clamp(roundHalfUp(overall), last);
        // 둘째 후보는 전체 위치가 기운 쪽의 이웃 사이즈다. 기운 쪽에 사이즈가 없으면 근소로 보지 않는다
        int neighbor = overall > recommended + EPS ? recommended + 1
                : overall < recommended - EPS ? recommended - 1 : -1;
        boolean hasNeighbor = neighbor >= 0 && neighbor <= last;

        double fraction = overall - Math.floor(overall);
        boolean nearHalf = fraction >= policy.closeFractionMin() - EPS && fraction <= policy.closeFractionMax() + EPS;
        double pointing = 0;
        for (Placed p : placed) {
            if (clamp(roundHalfUp(p.position()), last) == recommended) {
                pointing += p.candidate().weight();
            }
        }
        boolean weakSupport = pointing < policy.closeWeightShare() * total - EPS;

        if (hasNeighbor && (nearHalf || weakSupport)) {
            int smaller = Math.min(recommended, neighbor);
            int larger = Math.max(recommended, neighbor);
            // 저장된 선호가 있으면 그 쪽을 보여 줄 추천 사이즈로 삼는다. 화면은 preference로 강조한다
            int shown = preference == null ? recommended : preference == FitPreference.SNUG ? smaller : larger;
            return result(RecommendationStatus.CLOSE, product, List.of(labels.get(smaller), labels.get(larger)),
                    preference, shown, labels, overall, placed, missing);
        }
        return result(RecommendationStatus.RECOMMENDED, product, List.of(labels.get(recommended)), null,
                recommended, labels, overall, placed, missing);
    }

    private RecommendationResult result(RecommendationStatus status, TargetProduct product, List<String> sizes,
                                        FitPreference preference, int shownIndex, List<String> labels,
                                        double overall, List<Placed> placed, List<MeasurementItem> missing) {
        List<AdjustedCandidate> used = placed.stream().map(Placed::candidate).toList();
        List<Point> points = placed.stream()
                .map(p -> {
                    Candidate source = p.candidate().source();
                    return new Point(source.garmentId(), source.name(), source.usualSize(), source.sourceCategory(),
                            p.position());
                })
                .toList();
        double share = crossCategoryShare(used, product);
        return new RecommendationResult(status, product.category(), sizes, preference,
                garmentCount(used), usesUsualSize(used), share, warns(product, share),
                new Ladder(labels, overall, points), summary(placed, shownIndex), List.of(), missing, null);
    }

    /** 6.7 [바꾸기]의 "작은 쪽 n벌 / 큰 쪽 m벌"과 가장 가까운 옷. 기준 옷만 센다. */
    private static Summary summary(List<Placed> placed, int shownIndex) {
        int smaller = 0;
        int larger = 0;
        String closest = null;
        double closestDistance = Double.MAX_VALUE;
        for (Placed p : placed) {
            if (p.candidate().source().usualSize()) {
                continue;
            }
            if (p.position() < shownIndex - EPS) {
                smaller++;
            } else if (p.position() > shownIndex + EPS) {
                larger++;
            }
            double distance = Math.abs(p.position() - shownIndex);
            if (distance < closestDistance - EPS) {
                closestDistance = distance;
                closest = p.candidate().source().name();
            }
        }
        return new Summary(smaller, larger, closest);
    }

    /**
     * 사이즈가 하나뿐인 상품. 상의·아우터는 가슴과 총장, 바지는 허리와 허벅지 중 값이 있는 부위만
     * 후보 값의 가중 평균과 비교한다.
     */
    private RecommendationResult singleSize(TargetProduct product, List<AdjustedCandidate> adjusted) {
        SizeOption only = product.sizes().getFirst();
        List<MeasurementItem> items = product.category() == Category.BOTTOM
                ? List.of(WAIST, THIGH) : List.of(CHEST, TOTAL_LENGTH);
        List<Difference> differences = new ArrayList<>();
        List<AdjustedCandidate> used = new ArrayList<>();
        for (MeasurementItem item : items) {
            BigDecimal productCm = only.measurements().get(item);
            if (productCm == null) {
                continue;
            }
            double sum = 0;
            double weightSum = 0;
            for (AdjustedCandidate c : adjusted) {
                Double cm = c.values().get(item);
                if (cm == null) {
                    continue;
                }
                sum += c.weight() * cm;
                weightSum += c.weight();
                if (!used.contains(c)) {
                    used.add(c);
                }
            }
            if (weightSum > 0) {
                differences.add(new Difference(item, roundToHalf(productCm.doubleValue() - sum / weightSum)));
            }
        }
        if (differences.isEmpty()) {
            return RecommendationResult.noData(product.category(), NoDataReason.NO_COMPARABLE_ITEMS);
        }
        List<MeasurementItem> missing = only.measurements().keySet().stream()
                .filter(item -> adjusted.stream().noneMatch(c -> c.values().containsKey(item)))
                .sorted()
                .toList();
        double share = crossCategoryShare(used, product);
        return new RecommendationResult(RecommendationStatus.SINGLE_SIZE, product.category(),
                List.of(only.sizeLabel()), null, garmentCount(used), usesUsualSize(used), share, warns(product, share),
                null, null, differences, missing, null);
    }

    private static Set<MeasurementItem> productItems(TargetProduct product) {
        Set<MeasurementItem> items = EnumSet.noneOf(MeasurementItem.class);
        product.sizes().forEach(size -> items.addAll(size.measurements().keySet()));
        return items;
    }

    private static int garmentCount(List<AdjustedCandidate> used) {
        return (int) used.stream().filter(c -> !c.source().usualSize()).count();
    }

    private static boolean usesUsualSize(List<AdjustedCandidate> used) {
        return used.stream().anyMatch(c -> c.source().usualSize());
    }

    /** 2-B 4.4 상의 비중. 계산에 쓰인 후보 중 다른 카테고리 후보의 가중치 합 ÷ 전체 가중치 합. */
    private static double crossCategoryShare(List<AdjustedCandidate> used, TargetProduct product) {
        double total = 0;
        double cross = 0;
        for (AdjustedCandidate c : used) {
            total += c.weight();
            if (c.source().crossCategory(product.category())) {
                cross += c.weight();
            }
        }
        return total == 0 ? 0 : cross / total;
    }

    /** 아우터에서 상의 비중이 설정값 이상이면 주의 문구를 보인다. */
    private boolean warns(TargetProduct product, double share) {
        return product.category() == Category.OUTER && share >= policy.crossCategoryWarningShare() - EPS;
    }

    /** 0.5는 올린다. */
    private static int roundHalfUp(double position) {
        return (int) Math.floor(position + 0.5 + EPS);
    }

    private static int clamp(int index, int last) {
        return Math.max(0, Math.min(last, index));
    }

    /** 0.5cm 단위로 반올림한다. 0.25는 0.5로, −0.25는 −0.5로. */
    private static double roundToHalf(double cm) {
        return roundHalfUpAwayFromZero(cm * 2, 0) / 2;
    }

    /**
     * 소수 scale 자리까지 HALF_UP으로 반올림한다. 경계값이 부동소수 오차로 반대쪽에 떨어지지 않게
     * 0에서 먼 쪽으로 EPS만큼 밀고 나서 반올림한다. 결과가 0이면 -0.0이 아니라 0.0이다.
     */
    public static double roundHalfUpAwayFromZero(double value, int scale) {
        double snapped = value + Math.copySign(EPS, value);
        return BigDecimal.valueOf(snapped).setScale(scale, RoundingMode.HALF_UP).doubleValue() + 0.0;
    }
}
