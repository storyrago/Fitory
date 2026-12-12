package com.fitory.product.seed;

import java.util.List;
import java.util.Set;

/** 할인 사유를 시연하고 확인하는 시나리오 상품. 수치는 ScenarioPlans에, 기대 사유는 여기에 있다. */
public enum SeedScenario {
    LONG_DISCOUNT(Set.of("DENIM", "SLACKS", "COTTON_PANTS", "TRAINING_PANTS"), 3, List.of("LONG_DISCOUNT")),
    OFF_SEASON_DAY_50(Set.of("SHORT_SLEEVE_TEE", "SHORTS"), 3, List.of("OFF_SEASON")),
    OFF_SEASON_DAY_70(Set.of("SHORT_SLEEVE_TEE", "SHORTS"), 3, List.of("OFF_SEASON", "LONG_DISCOUNT")),
    OVERSTOCK(Set.of("PADDING"), 3, List.of("OVERSTOCK")),
    SALES_STOPPED(Set.of("COAT"), 3, List.of("OVERSTOCK")),
    SALES_STOPPED_LOW_STOCK(Set.of("COAT", "JUMPER", "KNIT"), 3, List.of()),
    BROKEN_SIZES(Set.of("DENIM", "SLACKS", "COTTON_PANTS", "TRAINING_PANTS"), 4, List.of("BROKEN_SIZES")),
    BROKEN_SIZES_EDGES_SOLD_OUT(Set.of("DENIM", "SLACKS", "COTTON_PANTS", "TRAINING_PANTS"), 3, List.of()),
    NO_REASON(Set.of("DENIM", "SLACKS", "COTTON_PANTS", "TRAINING_PANTS"), 3, List.of()),
    NEW_PRODUCT(Set.of("HOODIE", "SWEATSHIRT"), 3, List.of());

    final Set<String> subTypes;
    final int minSizes;
    /** 기준일에 붙어야 하는 사유의 kind. 표시 순서대로다. */
    final List<String> expectedKinds;

    SeedScenario(Set<String> subTypes, int minSizes, List<String> expectedKinds) {
        this.subTypes = subTypes;
        this.minSizes = minSizes;
        this.expectedKinds = expectedKinds;
    }
}
