package com.fitory.size.domain.recommend;

import com.fitory.size.domain.Category;
import com.fitory.size.domain.Fit;
import com.fitory.size.domain.MeasurementItem;
import java.math.BigDecimal;
import java.util.Optional;

/** fit_eases 조회. 몸 둘레에 더해 옷 둘레를 만드는 여유분(cm). */
public interface EaseLookup {

    Optional<BigDecimal> find(Category category, Fit fit, MeasurementItem item);
}
