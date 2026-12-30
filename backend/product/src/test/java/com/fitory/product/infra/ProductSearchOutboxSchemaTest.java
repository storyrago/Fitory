package com.fitory.product.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitory.product.support.IntegrationTest;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.support.TransactionTemplate;

class ProductSearchOutboxSchemaTest extends IntegrationTest {

    private static final String AT = "2026-01-01T00:00:00Z";

    @Autowired
    TransactionTemplate tx;

    private long brandId;
    private long productId;

    @BeforeEach
    void setUp() {
        brandId = brand("브랜드");
        productId = product(brandId, "TOP", "SHIRT", "셔츠", 50000, 0, "ON_SALE", AT);
    }

    /** 아웃박스를 비우고 SQL 하나를 실행한 뒤 남은 상품 번호를 준다. */
    private List<Long> recordedBy(String sql, Object... params) {
        clear();
        jdbc.sql(sql).params(params).update();
        return recorded();
    }

    private void clear() {
        jdbc.sql("DELETE FROM product_search_outbox").update();
    }

    private List<Long> recorded() {
        return jdbc.sql("SELECT product_id FROM product_search_outbox ORDER BY product_id").query(Long.class).list();
    }

    @Test
    void 상품을_더하면_처리할_줄이_남는다() {
        clear();
        long id = product(brandId, "TOP", "SHIRT", "셔츠2", 50000, 0, "ON_SALE", AT);

        Map<String, Object> row = jdbc.sql("SELECT * FROM product_search_outbox").query().singleRow();
        assertThat(row.get("product_id")).isEqualTo(id);
        assertThat(row.get("id")).isNotNull();
        assertThat(row.get("created_at")).isNotNull();
        assertThat(row.get("failed_at")).isNull();
        assertThat(row.get("error")).isNull();
    }

    @Test
    void 검색에_쓰는_열이_바뀌면_상품_번호가_남는다() {
        long other = brand("다른 브랜드");
        for (String change : List.of("name = '새 이름'", "status = 'STOPPED'", "list_price = 60000",
                "discount_rate = 10", "wish_count = 1", "thickness = 'THIN'", "fit = 'SLIM'", "sub_type = 'KNIT'",
                "category = 'OUTER', sub_type = 'COAT'", "brand_id = " + other,
                "created_at = '2026-02-01T00:00:00Z'")) {
            assertThat(recordedBy("UPDATE products SET " + change + " WHERE id = ?", productId))
                    .as(change).containsExactly(productId);
        }
    }

    @Test
    void 값이_그대로이거나_검색에_안_쓰는_열이면_남지_않는다() {
        assertThat(recordedBy("UPDATE products SET wish_count = wish_count")).isEmpty();
        assertThat(recordedBy("UPDATE products SET description = '다른 설명'")).isEmpty();
        assertThat(recordedBy("UPDATE brands SET name = name")).isEmpty();
        assertThat(recordedBy("UPDATE brands SET description = '다른 설명'")).isEmpty();
    }

    @Test
    void 같은_상품이_또_바뀌면_줄을_또_남긴다() {
        clear();
        jdbc.sql("UPDATE products SET wish_count = 1").update();
        jdbc.sql("UPDATE products SET wish_count = 2").update();

        assertThat(recorded()).containsExactly(productId, productId);
    }

    @Test
    void 소재_계절_판매량_별점의_추가_수정_삭제가_남는다() {
        // 사이즈 번호가 상품 번호와 달라야 판매량 줄에 상품 번호가 남는지 알 수 있다
        variant(productId, "M", 1, 10, Map.of());
        long second = variant(productId, "L", 2, 10, Map.of());
        assertThat(second).isNotEqualTo(productId);

        for (String sql : List.of(
                "INSERT INTO product_materials (product_id, fiber, percent) VALUES (" + productId + ", 'LINEN', 100)",
                "UPDATE product_materials SET fiber = 'COTTON'",
                "DELETE FROM product_materials",
                "INSERT INTO product_seasons (product_id, season) VALUES (" + productId + ", 'SUMMER')",
                "UPDATE product_seasons SET season = 'WINTER'",
                "DELETE FROM product_seasons",
                "INSERT INTO variant_daily_sales (variant_id, sale_date, quantity) VALUES (" + second + ", '2026-12-01', 1)",
                "UPDATE variant_daily_sales SET quantity = 2",
                "DELETE FROM variant_daily_sales",
                "INSERT INTO product_review_stats (product_id, review_count, rating_sum, version) VALUES (" + productId + ", 1, 5, 1)",
                "UPDATE product_review_stats SET rating_sum = 4, version = 2",
                "DELETE FROM product_review_stats")) {
            assertThat(recordedBy(sql)).as(sql).containsExactly(productId);
        }
    }

    @Test
    void 줄을_다른_상품으로_옮기면_두_상품이_모두_남는다() {
        long other = product(brandId, "TOP", "SHIRT", "셔츠2", 50000, 0, "ON_SALE", AT);
        season(productId, "SUMMER");

        assertThat(recordedBy("UPDATE product_seasons SET product_id = ?", other)).containsExactly(productId, other);
    }

    @Test
    void 브랜드_이름을_바꾸면_그_브랜드의_모든_상품이_남는다() {
        long second = product(brandId, "TOP", "SHIRT", "셔츠2", 50000, 0, "ON_SALE", AT);
        product(brand("다른 브랜드"), "TOP", "SHIRT", "셔츠3", 50000, 0, "ON_SALE", AT);

        assertThat(recordedBy("UPDATE brands SET name = '새 브랜드' WHERE id = ?", brandId))
                .containsExactly(productId, second);
    }

    @Test
    void 상품을_지우면_번호가_남는다() {
        jdbc.sql("DELETE FROM product_search").update();

        assertThat(recordedBy("DELETE FROM products WHERE id = ?", productId)).containsExactly(productId);
    }

    @Test
    void 트랜잭션이_취소되면_남지_않는다() {
        clear();
        tx.executeWithoutResult(status -> {
            jdbc.sql("UPDATE products SET wish_count = 1").update();
            assertThat(recorded()).containsExactly(productId);
            status.setRollbackOnly();
        });

        assertThat(recorded()).isEmpty();
    }

    @Test
    void 판매량_날짜는_한_줄만_있다() {
        assertThat(jdbc.sql("SELECT id FROM product_search_sales_window").query(Integer.class).list())
                .containsExactly(1);
        assertThatThrownBy(() -> jdbc.sql("""
                INSERT INTO product_search_sales_window (id, processed_date) VALUES (2, '2026-12-01')""").update())
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
