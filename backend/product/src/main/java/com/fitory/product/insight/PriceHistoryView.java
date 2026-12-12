package com.fitory.product.insight;

import com.fitory.product.domain.BusinessTime;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** 가격 이력을 날짜 단위 구간 목록으로 바꾼다. 그래프는 출시부터 지금까지 전부 그린다. */
public final class PriceHistoryView {

    private PriceHistoryView() {}

    /** periods는 시작 시각 순서. 하루 안에 시작하고 끝난 가격은 날짜 단위 그래프에 나타나지 않으므로 뺀다. */
    public static List<PricePoint> of(List<PricePeriod> periods) {
        List<PricePoint> points = new ArrayList<>();
        for (PricePeriod period : periods) {
            LocalDate from = BusinessTime.date(period.from());
            LocalDate to = period.to() == null ? null : BusinessTime.date(period.to());
            if (from.equals(to)) {
                continue;
            }
            if (!points.isEmpty()) {
                PricePoint last = points.getLast();
                if (last.listPrice() == period.listPrice() && last.discountRate() == period.discountRate()) {
                    points.set(points.size() - 1, last.withTo(to));
                    continue;
                }
                // 사이에 뺀 구간이 있었어도 앞 구간이 이 구간 시작까지 이어지게 한다
                points.set(points.size() - 1, last.withTo(from));
            }
            points.add(new PricePoint(from, to, period.listPrice(), period.discountRate(),
                    salePrice(period.listPrice(), period.discountRate())));
        }
        return points;
    }

    /** DB의 sale_price와 같은 정수 계산이다. */
    static int salePrice(int listPrice, int discountRate) {
        return listPrice * (100 - discountRate) / 100;
    }
}
