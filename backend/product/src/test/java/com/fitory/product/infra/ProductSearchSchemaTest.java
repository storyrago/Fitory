package com.fitory.product.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.product.support.IntegrationTest;
import org.junit.jupiter.api.Test;

class ProductSearchSchemaTest extends IntegrationTest {

    private static final String T = "2026-01-01T00:00:00Z";

    private boolean matches(long productId, String query) {
        return jdbc.sql("SELECT document @@ to_tsquery('simple', ?) FROM product_search WHERE product_id = ?")
                .params(query, productId).query(Boolean.class).single();
    }

    private String document(long productId) {
        return jdbc.sql("SELECT document::text FROM product_search WHERE product_id = ?")
                .param(productId).query(String.class).single();
    }

    @Test
    void 상품을_넣으면_상품명_브랜드명_세부_유형_핏으로_찾힌다() {
        long p = product(brand("노던 웍스"), "TOP", "SHORT_SLEEVE_TEE", "SLIM", "NORMAL", null,
                "에센셜 코튼 티", 29000, 0, "ON_SALE", T);

        assertThat(matches(p, "에센:*")).isTrue();
        assertThat(matches(p, "노던:* & 웍스:*")).isTrue();
        assertThat(matches(p, "반소매:*")).isTrue();
        assertThat(matches(p, "슬림:*")).isTrue();
        assertThat(matches(p, "니트:*")).isFalse();
    }

    @Test
    void 핏은_단어_단위로_맞추고_하의는_하의_이름으로_찾힌다() {
        long brand = brand("브랜드");
        long semiOver = product(brand, "TOP", "HOODIE", "SEMI_OVER", "NORMAL", null, "후드", 59000, 0, "ON_SALE", T);
        long over = product(brand, "TOP", "HOODIE", "OVER", "NORMAL", null, "후드", 59000, 0, "ON_SALE", T);
        long wide = product(brand, "BOTTOM", "DENIM", "OVER", null, "STRAIGHT", "데님 팬츠", 69000, 0, "ON_SALE", T);

        assertThat(matches(semiOver, "오버:*")).isFalse();
        assertThat(matches(semiOver, "세미오버:*")).isTrue();
        assertThat(matches(over, "오버:*")).isTrue();
        assertThat(matches(over, "와이드:*")).isFalse();
        assertThat(matches(wide, "와이드:*")).isTrue();
        assertThat(matches(wide, "오버:*")).isFalse();
    }

    @Test
    void 소재_계절_두께가_바뀌면_문서를_다시_만든다() {
        long p = product(brand("브랜드"), "TOP", "SHIRT", "썸머 셔츠", 39000, 0, "ON_SALE", T);
        assertThat(matches(p, "린넨:*")).isFalse();

        material(p, "LINEN", 100);
        season(p, "SUMMER");
        jdbc.sql("UPDATE products SET thickness = 'THIN' WHERE id = ?").param(p).update();
        assertThat(matches(p, "린넨:* & 여름:* & 얇은:*")).isTrue();
        assertThat(matches(p, "얇음:*")).isTrue();

        jdbc.sql("DELETE FROM product_materials WHERE product_id = ?").param(p).update();
        jdbc.sql("DELETE FROM product_seasons WHERE product_id = ?").param(p).update();
        assertThat(matches(p, "린넨:*")).isFalse();
        assertThat(matches(p, "여름:*")).isFalse();
    }

    @Test
    void 상품명이나_브랜드명이_바뀌면_문서를_다시_만든다() {
        long brand = brand("옛이름");
        long p = product(brand, "TOP", "SHIRT", "셔츠", 39000, 0, "ON_SALE", T);

        jdbc.sql("UPDATE products SET name = '옥스포드 셔츠' WHERE id = ?").param(p).update();
        jdbc.sql("UPDATE brands SET name = '새이름' WHERE id = ?").param(brand).update();

        assertThat(matches(p, "옥스:*")).isTrue();
        assertThat(matches(p, "새이름:*")).isTrue();
        assertThat(matches(p, "옛이름:*")).isFalse();
    }

    @Test
    void 상품명과_브랜드명은_가중치_A이고_속성은_B다() {
        long p = product(brand("브랜드"), "TOP", "SHIRT", "린넨 셔츠", 39000, 0, "ON_SALE", T);

        String doc = document(p);
        assertThat(doc).contains("'린넨':1A");
        // 세부 유형 SHIRT의 동의어 '남방'은 속성 부분에만 있다
        assertThat(doc).containsPattern("'남방':\\d+B");
    }
}
