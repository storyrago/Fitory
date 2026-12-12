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

class InsightSchemaTest extends IntegrationTest {

    private static final String AT = "2026-01-01T00:00:00Z";

    @Autowired
    TransactionTemplate tx;

    private long productId;

    @BeforeEach
    void setUp() {
        productId = product(brand("브랜드"), "TOP", "SHIRT", "셔츠", 50000, 0, "ON_SALE", AT);
        priceHistory(productId, 50000, 0, AT, null);
    }

    private List<Map<String, Object>> history() {
        return jdbc.sql("""
                SELECT list_price, discount_rate, lower(valid_period) AS from_at, upper(valid_period) AS to_at
                FROM price_histories WHERE product_id = ? ORDER BY lower(valid_period)""")
                .param(productId).query().listOfRows();
    }

    private void changePrice(int listPrice, int discountRate) {
        jdbc.sql("UPDATE products SET list_price = ?, discount_rate = ? WHERE id = ?")
                .params(listPrice, discountRate, productId).update();
    }

    @Test
    void 할인율이_바뀌면_열린_줄을_닫고_새_줄을_연다() {
        changePrice(50000, 30);

        List<Map<String, Object>> rows = history();
        assertThat(rows).hasSize(2);
        assertThat(rows.get(0).get("discount_rate")).isEqualTo(0);
        assertThat(rows.get(0).get("to_at")).isNotNull();
        assertThat(rows.get(1).get("discount_rate")).isEqualTo(30);
        assertThat(rows.get(1).get("from_at")).isEqualTo(rows.get(0).get("to_at"));
        assertThat(rows.get(1).get("to_at")).isNull();
    }

    @Test
    void 같은_값으로_고치면_이력이_늘지_않는다() {
        changePrice(50000, 0);
        jdbc.sql("UPDATE products SET name = '새 이름' WHERE id = ?").param(productId).update();

        assertThat(history()).hasSize(1);
    }

    @Test
    void 열린_줄이_없으면_새_줄만_연다() {
        jdbc.sql("DELETE FROM price_histories").update();

        changePrice(60000, 10);

        List<Map<String, Object>> rows = history();
        assertThat(rows).hasSize(1);
        assertThat(rows.get(0).get("list_price")).isEqualTo(60000);
        assertThat(rows.get(0).get("to_at")).isNull();
    }

    @Test
    void 한_트랜잭션에서_두_번_바꾸면_마지막_값만_열린_줄로_남는다() {
        tx.executeWithoutResult(status -> {
            changePrice(50000, 10);
            changePrice(50000, 20);
        });

        List<Map<String, Object>> rows = history();
        assertThat(rows).hasSize(2);
        assertThat(rows.get(1).get("discount_rate")).isEqualTo(20);
        assertThat(rows.get(1).get("to_at")).isNull();
    }

    @Test
    void 기간이_겹치는_줄은_DB가_거부한다() {
        assertThatThrownBy(() -> priceHistory(productId, 50000, 10, "2026-02-01T00:00:00Z", "2026-03-01T00:00:00Z"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void 아우터가_아니면_안감_값을_넣을_수_없다() {
        assertThatThrownBy(() -> jdbc.sql("UPDATE products SET has_lining = true WHERE id = ?").param(productId).update())
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void 혼용률은_1에서_100_사이이고_판매량은_음수가_될_수_없다() {
        assertThatThrownBy(() -> jdbc.sql("INSERT INTO product_materials (product_id, fiber, percent) VALUES (?, 'COTTON', 0)")
                .param(productId).update()).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.sql("INSERT INTO product_materials (product_id, fiber, percent) VALUES (?, 'SILK', 50)")
                .param(productId).update()).isInstanceOf(DataIntegrityViolationException.class);
        long variantId = variant(productId, "M", 1, 5, Map.of());
        assertThatThrownBy(() -> sales(variantId, "2026-12-01", -1)).isInstanceOf(DataIntegrityViolationException.class);
    }
}
