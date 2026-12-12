package com.fitory.product.insight;

import com.fitory.product.application.ApiException;
import com.fitory.product.application.ErrorCode;
import com.fitory.product.domain.BusinessTime;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 상품 상세를 열 때마다 할인 사유를 계산한다. 미리 계산해 두지 않는다.
 * 응답이 느려지거나 4단계 랭킹이 같은 데이터를 쓰게 되면 이 패키지를 떼어 낸다.
 */
@Service
@Transactional(readOnly = true)
public class PriceInsightService {

    private final InsightReader reader;
    private final DiscountReasonCalculator calculator;
    private final InsightProperties props;
    private final Clock clock;

    public PriceInsightService(InsightReader reader, DiscountReasonCalculator calculator, InsightProperties props,
                               Clock clock) {
        this.reader = reader;
        this.calculator = calculator;
        this.props = props;
        this.clock = clock;
    }

    public PriceInsight insight(long productId) {
        return insight(productId, BusinessTime.today(clock));
    }

    /** 오늘을 정해 계산한다. 시드의 시나리오 확인처럼 기준일이 정해진 경우에 쓴다. */
    public PriceInsight insight(long productId, LocalDate today) {
        InsightReader.ProductRow row = reader.product(productId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        int window = props.overstock().salesWindowDays();
        List<PricePeriod> history = reader.history(productId);
        ProductInsightSnapshot snapshot = new ProductInsightSnapshot(row.status(), row.discountRate(),
                BusinessTime.date(row.createdAt()), reader.seasons(productId), reader.sizes(productId),
                reader.sales(productId, today.minusDays(window - 1), today), history);
        return new PriceInsight(calculator.evaluable(snapshot), calculator.reasons(today, snapshot),
                PriceHistoryView.of(history));
    }
}
