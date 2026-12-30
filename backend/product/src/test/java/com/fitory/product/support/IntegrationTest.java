package com.fitory.product.support;

import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

// Temporal 서버 없이 테스트용 서버를 프로세스 안에 띄운다
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.temporal.test-server.enabled=true",
                "fitory.events.retry.initial-interval=50ms",
                "fitory.events.retry.max-interval=200ms",
                // OpenSearch 없이 돈다. 필요한 테스트는 OpenSearchIntegrationTest를 쓴다
                "fitory.search.url=http://localhost:1",
                "fitory.search.jobs-enabled=false"})
@Import({TestcontainersConfiguration.class, FakeBeans.class})
public abstract class IntegrationTest {

    @Autowired
    protected JdbcClient jdbc;

    @Value("${local.server.port}")
    private int port;

    protected TestClient client;

    @BeforeEach
    void setUpBase() {
        // 코드 테이블(sub_types, sub_type_measurement_items)은 지우지 않는다
        jdbc.sql("""
                TRUNCATE wishes, product_outbox, product_search_outbox, product_rating_baseline, product_review_stats, product_search, variant_daily_sales, price_histories, product_seasons,
                         product_materials, stock_restoration_items, stock_restorations, stock_reservation_items,
                         stock_reservations, stocks, variant_measurements, product_variants, product_images,
                         products, brands
                RESTART IDENTITY""").update();
        client = new TestClient(port);
    }

    protected int port() {
        return port;
    }

    /** 이 회원으로 로그인한 상태의 클라이언트. */
    protected TestClient clientFor(long memberId) {
        TestClient c = new TestClient(port);
        c.cookie(TestKeys.cookieFor(memberId));
        return c;
    }

    protected long brand(String name) {
        return jdbc.sql("INSERT INTO brands (name, description, logo_image) VALUES (?, '브랜드 설명', '/images/brands/1.svg') RETURNING id")
                .param(name).query(Long.class).single();
    }

    /** createdAt은 "2026-01-01T00:00:00Z" 형식. fit은 REGULAR, 어깨 구조와 실루엣은 카테고리의 기본값으로 넣는다. */
    protected long product(long brandId, String category, String subType, String name,
                           int listPrice, int discountRate, String status, String createdAt) {
        boolean bottom = "BOTTOM".equals(category);
        return product(brandId, category, subType, "REGULAR", bottom ? null : "NORMAL", bottom ? "STRAIGHT" : null,
                name, listPrice, discountRate, status, createdAt);
    }

    /** 핏, 어깨 구조, 실루엣을 직접 정한다. 대상이 아닌 항목은 null로 넘긴다. */
    protected long product(long brandId, String category, String subType, String fit, String shoulderType,
                           String silhouette, String name, int listPrice, int discountRate, String status,
                           String createdAt) {
        return jdbc.sql("""
                INSERT INTO products (brand_id, category, sub_type, fit, shoulder_type, silhouette, name, description,
                                      list_price, discount_rate, status, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, '상세 설명', ?, ?, ?, ?::timestamptz) RETURNING id""")
                .params(brandId, category, subType, fit, shoulderType, silhouette, name, listPrice, discountRate,
                        status, createdAt)
                .query(Long.class).single();
    }

    protected long variant(long productId, String label, int sortOrder, int quantity, Map<String, Double> measurements) {
        long variantId = jdbc.sql("INSERT INTO product_variants (product_id, size_label, sort_order) VALUES (?, ?, ?) RETURNING id")
                .params(productId, label, sortOrder).query(Long.class).single();
        measurements.forEach((item, value) ->
                jdbc.sql("INSERT INTO variant_measurements (variant_id, item, value_cm) VALUES (?, ?, ?)")
                        .params(variantId, item, value).update());
        jdbc.sql("INSERT INTO stocks (variant_id, quantity) VALUES (?, ?)").params(variantId, quantity).update();
        return variantId;
    }

    protected void image(long productId, String type, String path, int sortOrder) {
        jdbc.sql("INSERT INTO product_images (product_id, type, path, sort_order) VALUES (?, ?, ?, ?)")
                .params(productId, type, path, sortOrder).update();
    }

    /** 가격 이력 한 줄을 직접 넣는다. from, to는 "2026-01-01T00:00:00Z" 형식이고 to가 null이면 열린 구간이다. */
    protected void priceHistory(long productId, int listPrice, int discountRate, String from, String to) {
        jdbc.sql("""
                INSERT INTO price_histories (product_id, list_price, discount_rate, valid_period)
                VALUES (?, ?, ?, tstzrange(?::timestamptz, ?::timestamptz, '[)'))""")
                .params(productId, listPrice, discountRate, from, to).update();
    }

    /** 날짜 하나의 판매량을 넣는다. date는 "2026-12-01" 형식. */
    protected void sales(long variantId, String date, int quantity) {
        jdbc.sql("INSERT INTO variant_daily_sales (variant_id, sale_date, quantity) VALUES (?, ?::date, ?)")
                .params(variantId, date, quantity).update();
    }

    protected void season(long productId, String season) {
        jdbc.sql("INSERT INTO product_seasons (product_id, season) VALUES (?, ?)").params(productId, season).update();
    }

    protected void material(long productId, String fiber, int percent) {
        jdbc.sql("INSERT INTO product_materials (product_id, fiber, percent) VALUES (?, ?, ?)")
                .params(productId, fiber, percent).update();
    }

    /** 별점 사본 한 줄을 직접 넣는다(버전 1). */
    protected void reviewStats(long productId, int count, int ratingSum) {
        jdbc.sql("INSERT INTO product_review_stats (product_id, review_count, rating_sum, version) VALUES (?, ?, ?, 1)")
                .params(productId, count, ratingSum).update();
    }
}
