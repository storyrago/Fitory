package com.fitory.ranking.domain;

import static com.fitory.ranking.support.Stats.stat;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class CommonProductsTest {

    @Test
    void 판매량_순으로_더해_절반을_채우는_상품까지_흔한_상품이다() {
        // 합 100. 50만으로 절반을 채운다
        assertThat(CommonProducts.of(List.of(stat(1, "HOODIE", 20), stat(2, "HOODIE", 50), stat(3, "HOODIE", 30)), 0.5))
                .containsExactlyInAnyOrder(2L);
    }

    @Test
    void 절반_경계에_걸친_상품도_흔한_상품이다() {
        // 40까지는 절반이 안 되고 35를 더하면 75로 넘는다. 35인 상품까지 뺀다
        assertThat(CommonProducts.of(List.of(stat(1, "HOODIE", 40), stat(2, "HOODIE", 35), stat(3, "HOODIE", 25)), 0.5))
                .containsExactlyInAnyOrder(1L, 2L);
    }

    @Test
    void 판매량이_같으면_번호가_작은_상품이_먼저다() {
        assertThat(CommonProducts.of(List.of(stat(2, "HOODIE", 30), stat(1, "HOODIE", 30), stat(3, "HOODIE", 40)), 0.5))
                .containsExactlyInAnyOrder(3L, 1L);
    }

    @Test
    void 판매량_합이_0이면_빼지_않는다() {
        assertThat(CommonProducts.of(List.of(stat(1, "HOODIE", 0), stat(2, "HOODIE", 0)), 0.5)).isEmpty();
        assertThat(CommonProducts.of(List.of(), 0.5)).isEmpty();
    }
}
