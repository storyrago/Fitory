package com.fitory.ranking.domain.picks;

/** "이건 어때요?" 규칙의 설정값(4단계 설계서 10장, 5-A 설계서 10장). */
public record PickRules(int totalSlots, int maxSections, int minSlotsPerSection, int purchaseWeight,
                        double commonSalesShare, int newProductDays, int maxNewSlots, int wishWeight) {
}
