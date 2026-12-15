package com.fitory.review.support;

import java.util.concurrent.atomic.AtomicLong;
import org.springframework.jdbc.core.simple.JdbcClient;

/** 이벤트를 거치지 않고 자격과 후기를 DB에 직접 넣는다. */
public final class ReviewTestData {

    /** 테스트끼리 주문 줄 번호가 겹치지 않게 한다. Kafka 토픽은 테스트 사이에 비우지 않는다. */
    private static final AtomicLong IDS = new AtomicLong(100_000);

    private ReviewTestData() {}

    public static long nextId() {
        return IDS.incrementAndGet();
    }

    /** 상품 5, variant 45, 브랜드A 반팔티 L. */
    public static void insertEligibility(JdbcClient jdbc, long memberId, long orderId, long orderLineId, int quantity) {
        jdbc.sql("""
                INSERT INTO review_eligibilities (order_line_id, member_id, order_id, product_id, variant_id,
                                                  brand_name, product_name, size_label, quantity, confirmed_at)
                VALUES (?, ?, ?, 5, 45, '브랜드A', '반팔티', 'L', ?, now())""")
                .params(orderLineId, memberId, orderId, quantity)
                .update();
    }

    public static void cancelAll(JdbcClient jdbc, long orderLineId) {
        jdbc.sql("UPDATE review_eligibilities SET cancelled_quantity = quantity WHERE order_line_id = ?")
                .param(orderLineId).update();
    }

    /** 자격이 이미 있어야 한다. fit은 null 가능. 별점 4, 이름 김*수. 숨기지 않은 후기면 상품 5의 합계에도 더한다. */
    public static long insertReview(JdbcClient jdbc, long memberId, long orderLineId, String fit, boolean hidden) {
        long id = jdbc.sql("""
                INSERT INTO reviews (order_line_id, member_id, product_id, size_label, author_name_masked, rating,
                                     content, fit, hidden, created_at, updated_at)
                VALUES (?, ?, 5, 'L', '김*수', 4, '열 글자가 넘는 후기입니다', ?, ?, now(), now())
                RETURNING id""")
                .params(orderLineId, memberId, fit, hidden)
                .query(Long.class).single();
        if (!hidden) {
            jdbc.sql("""
                    INSERT INTO product_review_stats AS s (product_id, review_count, rating_sum, version)
                    VALUES (5, 1, 4, 1)
                    ON CONFLICT (product_id) DO UPDATE
                    SET review_count = s.review_count + 1, rating_sum = s.rating_sum + 4, version = s.version + 1""")
                    .update();
        }
        return id;
    }
}
