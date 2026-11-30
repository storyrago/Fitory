package com.fitory.product.seed;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.product.domain.CodeTable;
import com.fitory.product.domain.ProductDraft;
import com.fitory.product.support.IntegrationTest;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

class ProductSeederTest extends IntegrationTest {

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Autowired
    CodeTable codes;

    @TempDir
    Path imageDir;

    private void seed() {
        new ProductSeeder(jdbcTemplate, codes, new SeedProperties(60, 30, 20261130L, true, imageDir)).run(null);
    }

    private long count(String sql) {
        return jdbc.sql(sql).query(Long.class).single();
    }

    @Test
    void 설정한_수만큼_브랜드와_상품을_만든다() {
        seed();
        assertThat(count("SELECT count(*) FROM brands")).isEqualTo(30);
        assertThat(count("SELECT count(*) FROM products")).isEqualTo(60);
        assertThat(count("SELECT count(*) FROM products WHERE category = 'TOP'")).isEqualTo(25);
        assertThat(count("SELECT count(*) FROM products WHERE category = 'OUTER'")).isEqualTo(15);
        assertThat(count("SELECT count(*) FROM products WHERE category = 'BOTTOM'")).isEqualTo(20);
        assertThat(count("SELECT count(*) FROM product_images")).isEqualTo(180);
    }

    @Test
    void 모든_상품은_세부_유형의_필수_실측_항목을_모두_가진다() {
        seed();
        assertThat(count("""
                SELECT count(*)
                FROM product_variants v
                JOIN products p ON p.id = v.product_id
                JOIN sub_type_measurement_items r ON r.sub_type = p.sub_type
                LEFT JOIN variant_measurements m ON m.variant_id = v.id AND m.item = r.item
                WHERE m.variant_id IS NULL""")).isZero();
        assertThat(count("SELECT count(*) FROM product_variants v LEFT JOIN stocks s ON s.variant_id = v.id WHERE s.variant_id IS NULL")).isZero();
    }

    @Test
    void 판매_중지와_품절과_저재고_상품이_섞여_있다() {
        seed();
        assertThat(jdbc.sql("SELECT status FROM products WHERE id = 40").query(String.class).single()).isEqualTo("STOPPED");
        assertThat(count("""
                SELECT COALESCE(sum(s.quantity), 0) FROM product_variants v
                JOIN stocks s ON s.variant_id = v.id WHERE v.product_id = 25""")).isZero();
        assertThat(count("SELECT count(*) FROM stocks WHERE quantity BETWEEN 1 AND 5")).isPositive();
        assertThat(count("SELECT count(*) FROM stocks WHERE quantity = 0")).isPositive();
        assertThat(count("SELECT count(*) FROM products WHERE discount_rate = 0")).isPositive();
        assertThat(count("SELECT count(*) FROM products WHERE discount_rate >= 30")).isPositive();
    }

    @Test
    void 데이터가_이미_있으면_아무것도_하지_않는다() {
        seed();
        seed();
        assertThat(count("SELECT count(*) FROM products")).isEqualTo(60);
    }

    @Test
    void 시드_뒤에_새로_넣는_행의_번호가_겹치지_않는다() {
        seed();
        assertThat(brand("새 브랜드")).isEqualTo(31);
    }

    @Test
    void 같은_설정이면_같은_상품이_나온다() {
        SeedGenerator first = new SeedGenerator(codes, 20261130L, 30, 60);
        SeedGenerator second = new SeedGenerator(codes, 20261130L, 30, 60);
        ProductDraft a = first.product(7);
        assertThat(second.product(7)).isEqualTo(a);
        assertThat(a.violations(codes)).isEmpty();
        assertThat(second.brands()).isEqualTo(first.brands());
    }

    @Test
    void 자리표시_이미지_파일을_만든다() {
        seed();
        assertThat(imageDir.resolve("products/1/main.svg")).exists().content().contains("<svg");
        assertThat(imageDir.resolve("brands/1.svg")).exists();
    }

    @Test
    void 시드_데이터로_목록과_상세_API가_동작한다() {
        seed();
        assertThat(client.get("/api/products?category=TOP").body().get("items").size()).isEqualTo(20);
        assertThat(client.get("/api/products/1").body().get("sizeChart").get("sizes").size()).isPositive();
        assertThat(client.get("/api/products/40").body().get("status").asString()).isEqualTo("STOPPED");
    }
}
