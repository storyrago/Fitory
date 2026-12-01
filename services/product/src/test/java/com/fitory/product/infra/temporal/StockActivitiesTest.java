package com.fitory.product.infra.temporal;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.product.support.IntegrationTest;
import io.temporal.common.metadata.POJOActivityInterfaceMetadata;
import io.temporal.common.metadata.POJOActivityMethodMetadata;
import io.temporal.testing.TestActivityEnvironment;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class StockActivitiesTest extends IntegrationTest {

    private static final String AT = "2026-01-01T00:00:00Z";

    @Autowired
    StockActivitiesImpl impl;

    private TestActivityEnvironment env;
    private StockActivities activities;
    private long productId;

    @BeforeEach
    void setUp() {
        env = TestActivityEnvironment.newInstance();
        env.registerActivitiesImplementations(impl);
        activities = env.newActivityStub(StockActivities.class);
        productId = product(brand("브랜드"), "TOP", "SHIRT", "셔츠", 39900, 0, "ON_SALE", AT);
    }

    @AfterEach
    void tearDown() {
        env.close();
    }

    private int stock(long variantId) {
        return jdbc.sql("SELECT quantity FROM stocks WHERE variant_id = ?").param(variantId).query(Integer.class).single();
    }

    private String status(long orderId) {
        return jdbc.sql("SELECT status FROM stock_reservations WHERE order_id = ?").param(orderId).query(String.class).single();
    }

    @Test
    void 재고를_차감한다() {
        long v = variant(productId, "M", 1, 10, Map.of());

        ReserveStockResult result = activities.reserveStock(
                new ReserveStockCommand(1, List.of(new ReserveStockCommand.Line(v, 2))));

        assertThat(result.reserved()).isTrue();
        assertThat(result.shortVariantIds()).isEmpty();
        assertThat(stock(v)).isEqualTo(8);
    }

    @Test
    void 재고가_부족하면_예외가_아니라_결과로_알려_준다() {
        long v = variant(productId, "M", 1, 1, Map.of());

        ReserveStockResult result = activities.reserveStock(
                new ReserveStockCommand(1, List.of(new ReserveStockCommand.Line(v, 2))));

        assertThat(result.reserved()).isFalse();
        assertThat(result.shortVariantIds()).containsExactly(v);
        assertThat(stock(v)).isEqualTo(1);
    }

    @Test
    void 차감한_재고를_되돌린다() {
        long v = variant(productId, "M", 1, 10, Map.of());
        activities.reserveStock(new ReserveStockCommand(1, List.of(new ReserveStockCommand.Line(v, 2))));

        activities.restoreStock(1);

        assertThat(stock(v)).isEqualTo(10);
        assertThat(status(1)).isEqualTo("RESTORED");
    }

    @Test
    void 액티비티_이름은_order와_맞춘_약속이다() {
        assertThat(POJOActivityInterfaceMetadata.newInstance(StockActivities.class).getMethodsMetadata())
                .extracting(POJOActivityMethodMetadata::getActivityTypeName)
                .containsExactlyInAnyOrder("ReserveStock", "RestoreStock");
    }
}
