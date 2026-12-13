package com.fitory.ranking.domain.picks;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class SlotAllocatorTest {

    @Test
    void 구역이_하나면_전부다() {
        assertThat(SlotAllocator.allocate(List.of(10), 20, 4)).containsExactly(20);
    }

    @Test
    void 점수_비율대로_나누고_나머지는_소수_부분이_큰_쪽부터_준다() {
        // 20 × 3/4 = 15, 20 × 1/4 = 5
        assertThat(SlotAllocator.allocate(List.of(3, 1), 20, 4)).containsExactly(15, 5);
        // 10, 6, 4로 딱 나뉜다
        assertThat(SlotAllocator.allocate(List.of(5, 3, 2), 20, 4)).containsExactly(10, 6, 4);
    }

    @Test
    void 나머지가_같으면_앞_구역이_먼저_받는다() {
        // 6.67씩. 앞 두 구역이 1자리씩 더 받는다
        assertThat(SlotAllocator.allocate(List.of(1, 1, 1), 20, 4)).containsExactly(7, 7, 6);
    }

    @Test
    void 최소_자리보다_적은_구역은_최소로_올리고_나머지를_다시_나눈다() {
        // 16.7, 1.7, 1.7 → 뒤 둘을 4로 올리고 앞 구역이 남은 12
        assertThat(SlotAllocator.allocate(List.of(10, 1, 1), 20, 4)).containsExactly(12, 4, 4);
        // 12, 6, 2 → 마지막을 4로 올리고 16을 6:3으로 → 10.67, 5.33 → 11, 5
        assertThat(SlotAllocator.allocate(List.of(6, 3, 1), 20, 4)).containsExactly(11, 5, 4);
    }

    @Test
    void 구역이_없으면_빈_목록이다() {
        assertThat(SlotAllocator.allocate(List.of(), 20, 4)).isEmpty();
    }
}
