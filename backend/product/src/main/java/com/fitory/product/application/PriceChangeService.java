package com.fitory.product.application;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 판매사의 가격 변경. products만 고치고 가격 이력은 DB 트리거(products_price_history)가 남긴다.
 * 판매가는 DB가 계산하는 칸이라 UPDATE ... RETURNING으로 바뀐 값을 바로 읽는다.
 */
@Service
public class PriceChangeService {

    static final int MAX_LIST_PRICE = 100_000_000;

    private final JdbcClient jdbc;

    public PriceChangeService(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public PriceView change(long productId, Integer listPrice, Integer discountRate) {
        if (listPrice == null || listPrice < 1 || listPrice > MAX_LIST_PRICE) {
            throw ApiException.field(ErrorCode.INVALID_INPUT, "listPrice", "정가는 1원 이상 1억 원 이하로 보내 주세요.");
        }
        if (discountRate == null || discountRate < 0 || discountRate > 99) {
            throw ApiException.field(ErrorCode.INVALID_INPUT, "discountRate", "할인율은 0 이상 99 이하로 보내 주세요.");
        }
        return jdbc.sql("""
                UPDATE products SET list_price = ?, discount_rate = ? WHERE id = ?
                RETURNING id, list_price, discount_rate, sale_price""")
                .params(listPrice, discountRate, productId)
                .query((rs, n) -> new PriceView(rs.getLong("id"), rs.getInt("list_price"),
                        rs.getInt("discount_rate"), rs.getInt("sale_price")))
                .optional()
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
    }
}
