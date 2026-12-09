package com.fitory.size.api;

import com.fitory.size.application.GarmentView;
import com.fitory.size.domain.Fit;
import com.fitory.size.domain.FitFeedback;
import com.fitory.size.domain.SubType;
import java.time.Instant;

public record GarmentResponse(long id, String brandName, String productName, String sizeLabel, SubType subType,
                              Fit fit, Instant purchasedAt, int remainingQuantity, boolean included,
                              FitFeedback fitFeedback) {

    static GarmentResponse from(GarmentView v) {
        return new GarmentResponse(v.id(), v.brandName(), v.productName(), v.sizeLabel(), v.subType(), v.fit(),
                v.purchasedAt(), v.remainingQuantity(), v.included(), v.fitFeedback());
    }
}
