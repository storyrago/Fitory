package com.fitory.product.infra;

import com.fitory.product.domain.DailySalesRepository;
import java.time.LocalDate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcDailySalesRepository implements DailySalesRepository {

    private final JdbcClient jdbc;

    public JdbcDailySalesRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void add(long variantId, LocalDate date, int quantity) {
        jdbc.sql("""
                INSERT INTO variant_daily_sales (variant_id, sale_date, quantity) VALUES (?, ?, ?)
                ON CONFLICT (variant_id, sale_date)
                DO UPDATE SET quantity = variant_daily_sales.quantity + EXCLUDED.quantity""")
                .params(variantId, date, quantity).update();
    }

    @Override
    public void subtract(long variantId, LocalDate date, int quantity) {
        jdbc.sql("""
                UPDATE variant_daily_sales SET quantity = GREATEST(quantity - ?, 0)
                WHERE variant_id = ? AND sale_date = ?""")
                .params(quantity, variantId, date).update();
    }
}
