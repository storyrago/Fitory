package com.fitory.size.domain.recommend;

import com.fitory.size.application.product.SizeOption;
import com.fitory.size.domain.MeasurementItem;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * 한 부위의 사이즈별 실측(6.6 ①). 모든 사이즈에 값이 있고 사이즈가 커질수록 값이 커지는 부위만 만든다.
 * 한 칸 길이가 0 이하인 곳이 하나라도 있으면 그 상품에서 이 부위를 쓰지 않는다.
 */
final class ItemScale {

    /** position은 0부터 매긴 사이즈 번호 위의 위치, step은 계산에 쓴 한 칸 길이(cm). */
    record Placement(double position, double step) {}

    private final double[] values;

    private ItemScale(double[] values) {
        this.values = values;
    }

    static Optional<ItemScale> of(MeasurementItem item, List<SizeOption> sizes) {
        if (sizes.size() < 2) {
            return Optional.empty();
        }
        double[] values = new double[sizes.size()];
        for (int i = 0; i < values.length; i++) {
            BigDecimal cm = sizes.get(i).measurements().get(item);
            if (cm == null) {
                return Optional.empty();
            }
            values[i] = cm.doubleValue();
        }
        for (int i = 1; i < values.length; i++) {
            if (values[i] - values[i - 1] <= 0) {
                return Optional.empty();
            }
        }
        return Optional.of(new ItemScale(values));
    }

    /**
     * 칸 위치 = 아래 사이즈 번호 + (옷 실측 − 아래 사이즈 실측) ÷ 한 칸 길이.
     * 아래 사이즈는 옷 실측보다 작은 사이즈 중 가장 큰 것이다. 맨 끝을 벗어나면 끝 칸의 길이로 이어서 잰다.
     * 여기서는 자르지 않는다. 끝에서 몇 칸까지 셀지는 Recommender가 설정값으로 자른다.
     */
    Placement place(double cm) {
        int last = values.length - 1;
        int lower = -1;
        for (int i = 0; i <= last; i++) {
            if (values[i] < cm) {
                lower = i;
            }
        }
        int base;
        double step;
        if (lower < 0) {
            base = 0;
            step = values[1] - values[0];
        } else if (lower == last) {
            base = last;
            step = values[last] - values[last - 1];
        } else {
            base = lower;
            step = values[lower + 1] - values[lower];
        }
        return new Placement(base + (cm - values[base]) / step, step);
    }
}
