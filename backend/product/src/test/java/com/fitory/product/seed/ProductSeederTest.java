package com.fitory.product.seed;

import static com.fitory.product.domain.MeasurementItem.CHEST;
import static com.fitory.product.domain.MeasurementItem.SHOULDER;
import static com.fitory.product.domain.MeasurementItem.THIGH;
import static com.fitory.product.domain.MeasurementItem.WAIST;
import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.product.domain.Category;
import com.fitory.product.domain.CodeTable;
import com.fitory.product.domain.Fit;
import com.fitory.product.domain.MeasurementItem;
import com.fitory.product.domain.ProductDraft;
import com.fitory.product.domain.ShoulderType;
import com.fitory.product.domain.Silhouette;
import com.fitory.product.domain.VariantDraft;
import com.fitory.product.support.IntegrationTest;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.LongStream;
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

    /** application.yml의 기본 설정(600개)으로 만든 상품 전체. DB에 넣지 않는다. */
    private List<ProductDraft> generated() {
        SeedGenerator generator = new SeedGenerator(codes, 20261130L, 30, 600);
        return LongStream.rangeClosed(1, 600).mapToObj(generator::product).toList();
    }

    @Test
    void 드롭숄더는_세미오버와_오버_상의의_일부에만_있다() {
        List<ProductDraft> all = generated();
        List<ProductDraft> tops = all.stream().filter(p -> p.category() == Category.TOP).toList();
        List<ProductDraft> wideTops = tops.stream()
                .filter(p -> p.fit() == Fit.SEMI_OVER || p.fit() == Fit.OVER).toList();

        assertThat(tops).allMatch(p -> p.shoulderType() != null && p.silhouette() == null);
        assertThat(tops).filteredOn(p -> p.fit() == Fit.SLIM || p.fit() == Fit.REGULAR)
                .allMatch(p -> p.shoulderType() == ShoulderType.NORMAL);
        assertThat(wideTops).anyMatch(p -> p.shoulderType() == ShoulderType.DROP)
                .anyMatch(p -> p.shoulderType() == ShoulderType.NORMAL);
        assertThat(all).filteredOn(p -> p.category() == Category.OUTER)
                .allMatch(p -> p.shoulderType() == ShoulderType.NORMAL && p.silhouette() == null);
    }

    @Test
    void 바지는_다섯_실루엣이_섞여_있고_트레이닝_팬츠는_주로_조거다() {
        List<ProductDraft> bottoms = generated().stream().filter(p -> p.category() == Category.BOTTOM).toList();
        List<ProductDraft> training = bottoms.stream().filter(p -> p.subType().equals("TRAINING_PANTS")).toList();
        long joggers = training.stream().filter(p -> p.silhouette() == Silhouette.JOGGER).count();

        assertThat(bottoms).allMatch(p -> p.silhouette() != null && p.shoulderType() == null);
        assertThat(bottoms.stream().map(ProductDraft::silhouette).collect(Collectors.toSet()))
                .containsExactlyInAnyOrder(Silhouette.values());
        assertThat(training).isNotEmpty();
        assertThat(joggers * 2).isGreaterThan(training.size());
    }

    @Test
    void 시드_상품은_카테고리에_맞는_어깨_구조와_실루엣을_가진다() {
        seed();
        assertThat(count("SELECT count(*) FROM products WHERE shoulder_type IS NOT NULL")).isEqualTo(40);
        assertThat(count("SELECT count(*) FROM products WHERE silhouette IS NOT NULL")).isEqualTo(20);
    }

    /** 같은 세부 유형과 핏인 시드 상품에서 이웃한 사이즈 사이의 간격을 모두 모은다. FREE는 이웃이 없어 빠진다. */
    private Set<BigDecimal> gaps(List<ProductDraft> products, String subType, Fit fit, MeasurementItem item) {
        Set<BigDecimal> gaps = new HashSet<>();
        for (ProductDraft p : products) {
            if (!p.subType().equals(subType) || p.fit() != fit) {
                continue;
            }
            List<VariantDraft> v = p.variants();
            for (int i = 1; i < v.size(); i++) {
                gaps.add(v.get(i).measurements().get(item).subtract(v.get(i - 1).measurements().get(item)));
            }
        }
        return gaps;
    }

    @Test
    void 사이즈_간격은_세부_유형과_핏에_따라_다르다() {
        List<ProductDraft> all = generated();
        assertThat(gaps(all, "SHORT_SLEEVE_TEE", Fit.REGULAR, CHEST)).containsExactly(new BigDecimal("2.5"));
        assertThat(gaps(all, "KNIT", Fit.REGULAR, CHEST)).containsExactly(new BigDecimal("3.0"));
        assertThat(gaps(all, "SHIRT", Fit.SLIM, CHEST)).containsExactly(new BigDecimal("2.0"));
        assertThat(gaps(all, "SHORT_SLEEVE_TEE", Fit.OVER, CHEST)).containsExactly(new BigDecimal("3.5"));
        assertThat(gaps(all, "HOODIE", Fit.SEMI_OVER, SHOULDER)).containsExactly(new BigDecimal("2.0"));
        assertThat(gaps(all, "TRAINING_PANTS", Fit.REGULAR, WAIST)).containsExactly(new BigDecimal("3.0"));
        assertThat(gaps(all, "DENIM", Fit.REGULAR, WAIST)).containsExactly(new BigDecimal("2.5"));
        assertThat(gaps(all, "DENIM", Fit.OVER, THIGH)).containsExactly(new BigDecimal("2.0"));
    }

    @Test
    void 간격_표는_모든_세부_유형과_핏에서_0_5의_배수다() {
        for (var subType : codes.subTypesOf(Category.TOP)) {
            for (Fit fit : Fit.values()) {
                assertThat(SeedGenerator.step(subType.code(), fit, CHEST) * 2 % 1).isZero();
            }
        }
        for (var subType : codes.subTypesOf(Category.OUTER)) {
            for (Fit fit : Fit.values()) {
                assertThat(SeedGenerator.step(subType.code(), fit, CHEST) * 2 % 1).isZero();
            }
        }
    }
}
