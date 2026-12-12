package com.fitory.product.seed;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import org.junit.jupiter.api.Test;

class MaterialRulesTest {

    private static final Set<String> ALL = Set.of("SHORT_SLEEVE_TEE", "LONG_SLEEVE_TEE", "SHIRT", "SWEATSHIRT",
            "HOODIE", "KNIT", "JACKET", "COAT", "PADDING", "JUMPER", "CARDIGAN", "VEST", "DENIM", "SLACKS",
            "COTTON_PANTS", "TRAINING_PANTS", "SHORTS");

    @Test
    void 세부_유형_17개마다_규칙이_있고_혼용률의_합은_100이다() {
        assertThat(MaterialRules.subTypes()).isEqualTo(ALL);
        for (String subType : ALL) {
            MaterialRules.Rule rule = MaterialRules.of(subType);
            assertThat(rule.blends()).as(subType).isNotEmpty()
                    .allMatch(blend -> blend.values().stream().mapToInt(Integer::intValue).sum() == 100);
            assertThat(rule.thickness()).as(subType).isNotEmpty();
            assertThat(rule.sheerness()).as(subType).isNotEmpty();
            assertThat(rule.stretch()).as(subType).isNotEmpty();
            assertThat(rule.seasons()).as(subType).isNotEmpty();
        }
    }

    @Test
    void 안감_비율은_아우터만_있다() {
        assertThat(MaterialRules.of("PADDING").liningPercent()).isEqualTo(100);
        assertThat(MaterialRules.of("CARDIGAN").liningPercent()).isZero();
        assertThat(MaterialRules.of("SHIRT").liningPercent()).isNull();
        assertThat(MaterialRules.of("DENIM").liningPercent()).isNull();
    }
}
