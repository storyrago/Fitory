package com.fitory.ranking.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SubTypesTest {

    @Test
    void product_코드_표와_같은_17종이다() {
        assertThat(SubTypes.all()).hasSize(17);
        assertThat(SubTypes.of("HOODIE")).hasValueSatisfying(s -> {
            assertThat(s.category()).isEqualTo(Category.TOP);
            assertThat(s.name()).isEqualTo("후드");
        });
        assertThat(SubTypes.of("SHORTS").orElseThrow().category()).isEqualTo(Category.BOTTOM);
        assertThat(SubTypes.of("SHOES")).isEmpty();
        assertThat(SubTypes.sortOrder("SHORT_SLEEVE_TEE")).isEqualTo(1);
        assertThat(SubTypes.sortOrder("SHOES")).isEqualTo(Integer.MAX_VALUE);
    }
}
