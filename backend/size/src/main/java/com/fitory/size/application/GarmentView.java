package com.fitory.size.application;

import com.fitory.size.domain.Fit;
import com.fitory.size.domain.FitFeedback;
import com.fitory.size.domain.ReferenceGarment;
import com.fitory.size.domain.SubType;
import java.time.Instant;

/** [바꾸기]와 마이페이지에 보여 주는 기준 옷 한 벌. 실측은 보여 주지 않는다. */
public record GarmentView(long id, String brandName, String productName, String sizeLabel, SubType subType,
                          Fit fit, Instant purchasedAt, int remainingQuantity, boolean included,
                          FitFeedback fitFeedback) {

    static GarmentView from(ReferenceGarment g) {
        return new GarmentView(g.getId(), g.getBrandName(), g.getProductName(), g.getSizeLabel(), g.getSubType(),
                g.getFit(), g.getPurchasedAt(), g.remainingQuantity(), g.isIncluded(), g.getFitFeedback());
    }
}
