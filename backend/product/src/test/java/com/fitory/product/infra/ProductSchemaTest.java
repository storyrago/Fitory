package com.fitory.product.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitory.product.support.IntegrationTest;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;

class ProductSchemaTest extends IntegrationTest {

    private static final String AT = "2026-01-01T00:00:00Z";

    private long salePrice(long productId) {
        return jdbc.sql("SELECT sale_price FROM products WHERE id = ?").param(productId).query(Long.class).single();
    }

    @Test
    void 코드_테이블에_세부_유형_17개와_필수_실측_항목이_들어_있다() {
        assertThat(jdbc.sql("SELECT count(*) FROM sub_types").query(Long.class).single()).isEqualTo(17);
        assertThat(items("SHIRT")).containsExactly("TOTAL_LENGTH", "SHOULDER", "CHEST", "SLEEVE");
        assertThat(items("COAT")).containsExactly("TOTAL_LENGTH", "SHOULDER", "CHEST", "SLEEVE");
        assertThat(items("VEST")).containsExactly("TOTAL_LENGTH", "SHOULDER", "CHEST");
        assertThat(items("DENIM")).containsExactly("TOTAL_LENGTH", "WAIST", "HIP", "THIGH", "RISE", "HEM");
    }

    private List<String> items(String subType) {
        return jdbc.sql("SELECT item FROM sub_type_measurement_items WHERE sub_type = ? ORDER BY sort_order")
                .param(subType).query(String.class).list();
    }

    @Test
    void 카테고리와_세부_유형의_짝이_맞지_않으면_거부한다() {
        long b = brand("브랜드");
        assertThatThrownBy(() -> product(b, "TOP", "COAT", "코트", 100000, 0, "ON_SALE", AT))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(product(b, "OUTER", "COAT", "코트", 100000, 0, "ON_SALE", AT)).isPositive();
    }

    @Test
    void 판매가는_DB가_계산하고_원_미만은_버린다() {
        long b = brand("브랜드");
        assertThat(salePrice(product(b, "TOP", "SHIRT", "셔츠1", 39900, 15, "ON_SALE", AT))).isEqualTo(33915);
        assertThat(salePrice(product(b, "TOP", "SHIRT", "셔츠2", 9990, 33, "ON_SALE", AT))).isEqualTo(6693);
        assertThat(salePrice(product(b, "TOP", "SHIRT", "셔츠3", 50000, 0, "ON_SALE", AT))).isEqualTo(50000);
    }

    @Test
    void 판매가에_직접_값을_넣을_수_없다() {
        long b = brand("브랜드");
        long p = product(b, "TOP", "SHIRT", "셔츠", 39900, 15, "ON_SALE", AT);
        assertThatThrownBy(() -> jdbc.sql("UPDATE products SET sale_price = 1 WHERE id = ?").param(p).update())
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    void 할인율과_정가와_상태는_범위를_벗어날_수_없다() {
        long b = brand("브랜드");
        assertThatThrownBy(() -> product(b, "TOP", "SHIRT", "셔츠", 39900, 100, "ON_SALE", AT))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> product(b, "TOP", "SHIRT", "셔츠", 39900, -1, "ON_SALE", AT))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> product(b, "TOP", "SHIRT", "셔츠", 0, 10, "ON_SALE", AT))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> product(b, "TOP", "SHIRT", "셔츠", 39900, 10, "SOLD_OUT", AT))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void 재고는_음수가_될_수_없고_실측값은_0보다_커야_한다() {
        long p = product(brand("브랜드"), "TOP", "SHIRT", "셔츠", 39900, 0, "ON_SALE", AT);
        assertThatThrownBy(() -> variant(p, "M", 1, -1, Map.of()))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> variant(p, "L", 2, 1, Map.of("CHEST", 0.0)))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> variant(p, "XL", 3, 1, Map.of("NECK", 40.0)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void 한_상품에_같은_사이즈_이름을_두_번_넣을_수_없다() {
        long p = product(brand("브랜드"), "TOP", "SHIRT", "셔츠", 39900, 0, "ON_SALE", AT);
        variant(p, "M", 1, 10, Map.of());
        assertThatThrownBy(() -> variant(p, "M", 2, 10, Map.of())).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void 어깨_구조는_상의와_아우터에만_반드시_있다() {
        long b = brand("브랜드");
        assertThat(product(b, "TOP", "HOODIE", "OVER", "DROP", null, "후드", 59000, 0, "ON_SALE", AT)).isPositive();
        assertThat(product(b, "OUTER", "JACKET", "REGULAR", "NORMAL", null, "자켓", 99000, 0, "ON_SALE", AT)).isPositive();
        // 상의인데 어깨 구조가 없음
        assertThatThrownBy(() -> product(b, "TOP", "HOODIE", "REGULAR", null, null, "후드", 59000, 0, "ON_SALE", AT))
                .isInstanceOf(DataIntegrityViolationException.class);
        // 없는 값
        assertThatThrownBy(() -> product(b, "OUTER", "JACKET", "REGULAR", "RAGLAN", null, "자켓", 99000, 0, "ON_SALE", AT))
                .isInstanceOf(DataIntegrityViolationException.class);
        // 바지인데 어깨 구조가 있음
        assertThatThrownBy(() -> product(b, "BOTTOM", "DENIM", "REGULAR", "NORMAL", "STRAIGHT", "데님", 69000, 0, "ON_SALE", AT))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void 실루엣은_바지에만_반드시_있다() {
        long b = brand("브랜드");
        assertThat(product(b, "BOTTOM", "TRAINING_PANTS", "REGULAR", null, "JOGGER", "조거", 49000, 0, "ON_SALE", AT))
                .isPositive();
        // 바지인데 실루엣이 없음
        assertThatThrownBy(() -> product(b, "BOTTOM", "DENIM", "REGULAR", null, null, "데님", 69000, 0, "ON_SALE", AT))
                .isInstanceOf(DataIntegrityViolationException.class);
        // 없는 값
        assertThatThrownBy(() -> product(b, "BOTTOM", "DENIM", "REGULAR", null, "WIDE", "데님", 69000, 0, "ON_SALE", AT))
                .isInstanceOf(DataIntegrityViolationException.class);
        // 상의인데 실루엣이 있음
        assertThatThrownBy(() -> product(b, "TOP", "SHIRT", "REGULAR", "NORMAL", "STRAIGHT", "셔츠", 39900, 0, "ON_SALE", AT))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
