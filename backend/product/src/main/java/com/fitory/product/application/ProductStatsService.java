package com.fitory.product.application;

import com.fitory.product.domain.BusinessTime;
import com.fitory.product.domain.ProductQueryRepository;
import com.fitory.product.domain.ProductSummary;
import com.fitory.product.domain.SalesWindow;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** ranking이 쓰는 상품 통계와 카드. */
@Service
@Transactional(readOnly = true)
public class ProductStatsService {

    public static final int MAX_CARD_IDS = 100;

    private final ProductQueryRepository query;
    private final Clock clock;

    public ProductStatsService(ProductQueryRepository query, Clock clock) {
        this.query = query;
        this.clock = clock;
    }

    /** 판매 중인 상품 전체의 최근 30일(오늘 포함) 판매량. */
    public List<ProductStatView> stats() {
        LocalDate today = BusinessTime.today(clock);
        return query.findOnSaleStats(SalesWindow.from(today), today).stream()
                .map(s -> new ProductStatView(s.productId(), s.category(), s.subType(),
                        BusinessTime.date(s.createdAt()), s.sales()))
                .toList();
    }

    /** 판매 중인 상품의 카드. 없거나 판매 중이 아닌 번호는 빠진다. */
    public List<ProductSummary> cards(List<Long> ids) {
        if (ids.isEmpty() || ids.size() > MAX_CARD_IDS) {
            throw ApiException.field(ErrorCode.INVALID_INPUT, "ids", "상품 번호를 1개 이상 100개 이하로 보내 주세요.");
        }
        return query.findOnSaleByIds(ids.stream().distinct().toList());
    }
}
