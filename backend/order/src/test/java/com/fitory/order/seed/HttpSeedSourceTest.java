package com.fitory.order.seed;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.order.seed.HttpSeedSource.Chooser;
import com.fitory.order.seed.HttpSeedSource.ProductDetail;
import com.fitory.order.seed.HttpSeedSource.Size;
import com.fitory.order.seed.HttpSeedSource.SizeChart;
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
    void H3_의도한_사이즈가_없는_상품은_고르지_않는다() {
        // 가운데 사이즈로 대체하지 않는다
        assertThat(HttpSeedSource.pickSize(LETTERS, List.of("100"))).isEmpty();
        assertThat(HttpSeedSource.pickSize(List.of(new Size(21, "26"), new Size(22, "28"), new Size(23, "30")),
                List.of("32", "L"))).isEmpty();
    }

    @Test
    void H4_사이즈가_없으면_빈_값이다() {
        assertThat(HttpSeedSource.pickSize(List.of(), List.of("L"))).isEmpty();
    }

    private static ProductDetail product(long id, String fit, List<Size> sizes) {
        return product(id, fit, null, sizes);
    }

    private static ProductDetail product(long id, String fit, String silhouette, List<Size> sizes) {
        return new ProductDetail(id, fit, silhouette, new SizeChart(sizes));
    }

    @Test
    void H5_의도한_사이즈가_없는_상품을_건너뛰고_있는_상품을_고른다() {
        Chooser chooser = new Chooser("SLIM", null, List.of("32", "L"));
        chooser.offer(product(1, "SLIM", List.of(new Size(21, "26"), new Size(22, "28"), new Size(23, "30"))));
        chooser.offer(product(2, "SLIM", INCHES));

        assertThat(chooser.result()).hasValue(13);
        assertThat(chooser.usesOtherFit()).isFalse();
    }

    @Test
    void H6_앞의_표기가_있는_상품을_뒤의_표기만_있는_상품보다_먼저_고른다() {
        Chooser chooser = new Chooser("REGULAR", null, List.of("32", "L"));
        // 먼저 나온 상품은 문자 사이즈뿐이다. 뒤에 나온 인치 사이즈 상품이 의도한 표기다
        assertThat(chooser.offer(product(1, "REGULAR", LETTERS))).isFalse();
        assertThat(chooser.offer(product(2, "REGULAR", INCHES))).isTrue();

        assertThat(chooser.result()).hasValue(13);
    }

    @Test
    void H7_핏이_맞는_상품을_사이즈_표기보다_먼저_본다() {
        Chooser chooser = new Chooser("REGULAR", null, List.of("32", "L"));
        chooser.offer(product(1, "OVER", INCHES));
        chooser.offer(product(2, "REGULAR", LETTERS));

        assertThat(chooser.result()).hasValue(3);
        assertThat(chooser.usesOtherFit()).isFalse();
    }

    @Test
    void H8_핏이_맞는_상품이_없으면_다른_핏에서_의도한_사이즈가_있는_상품을_고른다() {
        Chooser chooser = new Chooser("SLIM", null, List.of("32"));
        chooser.offer(product(1, "SLIM", List.of(new Size(21, "26"), new Size(22, "28"))));
        chooser.offer(product(2, "REGULAR", INCHES));

        assertThat(chooser.result()).hasValue(13);
        assertThat(chooser.usesOtherFit()).isTrue();
    }

    @Test
    void H9_의도한_사이즈가_있는_상품이_하나도_없으면_빈_값이다() {
        Chooser chooser = new Chooser("SLIM", null, List.of("32"));
        chooser.offer(product(1, "SLIM", List.of(new Size(21, "26"), new Size(22, "28"), new Size(23, "30"))));
        chooser.offer(product(2, "REGULAR", LETTERS));

        assertThat(chooser.result()).isEmpty();
    }

    @Test
    void H10_원하는_실루엣의_상품을_먼저_고른다() {
        Chooser chooser = new Chooser("REGULAR", "STRAIGHT", List.of("32", "L"));
        assertThat(chooser.offer(product(1, "REGULAR", "TAPERED", INCHES))).isFalse();
        assertThat(chooser.offer(product(2, "REGULAR", "STRAIGHT", LETTERS))).isFalse();
        assertThat(chooser.result()).hasValue(3);

        assertThat(chooser.offer(product(3, "REGULAR", "STRAIGHT", List.of(new Size(31, "30"), new Size(32, "32")))))
                .isTrue();
        assertThat(chooser.result()).hasValue(32);
    }

    @Test
    void H11_원하는_실루엣의_상품이_없으면_핏과_사이즈가_맞는_다른_실루엣을_고른다() {
        Chooser chooser = new Chooser("REGULAR", "STRAIGHT", List.of("32"));
        chooser.offer(product(1, "OVER", "STRAIGHT", INCHES));
        chooser.offer(product(2, "REGULAR", "BOOTCUT", List.of(new Size(41, "32"))));
        // product가 실루엣을 주지 않는 경우(실루엣 항목이 생기기 전)
        chooser.offer(product(3, "REGULAR", null, List.of(new Size(51, "32"))));

        assertThat(chooser.result()).hasValue(41);
        assertThat(chooser.usesOtherFit()).isFalse();
    }
}
