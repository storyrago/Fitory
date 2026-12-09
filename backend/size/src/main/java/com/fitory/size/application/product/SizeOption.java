package com.fitory.size.application.product;

import com.fitory.size.domain.MeasurementItem;
import java.math.BigDecimal;
import java.util.Map;

public record SizeOption(long variantId, String sizeLabel, Map<MeasurementItem, BigDecimal> measurements) {

    public SizeOption {
        measurements = Map.copyOf(measurements);
    }
}
