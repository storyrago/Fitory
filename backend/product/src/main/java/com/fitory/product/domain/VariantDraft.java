package com.fitory.product.domain;

import java.math.BigDecimal;
import java.util.Map;

public record VariantDraft(String sizeLabel, int sortOrder, Map<MeasurementItem, BigDecimal> measurements, int quantity) {
}
