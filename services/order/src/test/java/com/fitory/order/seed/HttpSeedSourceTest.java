package com.fitory.order.seed;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.order.seed.HttpSeedSource.Size;
import java.util.List;
import org.junit.jupiter.api.Test;

class HttpSeedSourceTest {

    private static final List<Size> LETTERS =
            List.of(new Size(1, "S"), new Size(2, "M"), new Size(3, "L"), new Size(4, "XL"));
    private static final List<Size> INCHES =
            List.of(new Size(11, "28"), new Size(12, "30"), new Size(13, "32"), new Size(14, "34"));

    @Test
    void H1_원하는_사이즈를_고른다() {
        assertThat(HttpSeedSource.pickSize(LETTERS, List.of("L"))).hasValue(3);
    }

    @Test
    void H2_앞의_라벨이_없으면_다음_라벨을_고른다() {
        assertThat(HttpSeedSource.pickSize(INCHES, List.of("L", "32"))).hasValue(13);
    }

    @Test
    void H3_맞는_라벨이_없으면_가운데_사이즈를_고른다() {
        assertThat(HttpSeedSource.pickSize(LETTERS, List.of("100"))).hasValue(3);
    }

    @Test
    void H4_사이즈가_없으면_빈_값이다() {
        assertThat(HttpSeedSource.pickSize(List.of(), List.of("L"))).isEmpty();
    }
}
