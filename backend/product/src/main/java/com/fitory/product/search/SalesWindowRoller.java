package com.fitory.product.search;

import com.fitory.product.domain.BusinessTime;
import com.fitory.product.domain.SalesWindow;
import java.time.Clock;
import java.time.LocalDate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 날이 바뀌면 최근 30일 판매량이 줄어드는 상품을 아웃박스에 적는다. 아무도 사지 않아도 줄어들지만 DB의 값은 그대로라
 * 트리거가 알 수 없다. 서버가 며칠 꺼져 있었으면 밀린 날까지 한 번에 처리한다.
 */
@Component
class SalesWindowRoller {

    private static final Logger log = LoggerFactory.getLogger(SalesWindowRoller.class);

    private final JdbcClient jdbc;
    private final TransactionTemplate tx;
    private final SearchProperties properties;
    private final Clock clock;

    SalesWindowRoller(JdbcClient jdbc, TransactionTemplate tx, SearchProperties properties, Clock clock) {
        this.jdbc = jdbc;
        this.tx = tx;
        this.properties = properties;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${fitory.search.check-interval}", initialDelay = 0)
    void run() {
        if (properties.jobsEnabled()) {
            int products = roll();
            if (products > 0) {
                log.info("30일 판매량에서 빠지는 날이 있는 상품 {}개를 다시 색인합니다", products);
            }
        }
    }

    /** 아웃박스에 적은 상품 수를 돌려준다. 적기와 날짜 바꾸기는 한 트랜잭션이다. */
    int roll() {
        return tx.execute(status -> {
            LocalDate processed = jdbc.sql("SELECT processed_date FROM product_search_sales_window FOR UPDATE")
                    .query(LocalDate.class).single();
            LocalDate today = BusinessTime.today(clock);
            if (!processed.isBefore(today)) {
                return 0;
            }
            // 처리한 날의 기간에는 있었고 오늘의 기간에는 없는 날
            int products = jdbc.sql("""
                            INSERT INTO product_search_outbox (product_id)
                            SELECT DISTINCT v.product_id
                            FROM variant_daily_sales d JOIN product_variants v ON v.id = d.variant_id
                            WHERE d.sale_date >= :from AND d.sale_date < :until""")
                    .param("from", SalesWindow.from(processed))
                    .param("until", SalesWindow.from(today))
                    .update();
            jdbc.sql("UPDATE product_search_sales_window SET processed_date = ?").param(today).update();
            return products;
        });
    }
}
