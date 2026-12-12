package com.fitory.review.application;

import com.fitory.review.domain.Fit;
import com.fitory.review.domain.Review;
import com.fitory.review.domain.ReviewEligibility;
import java.time.Instant;
import java.util.List;

/** 후기 항목(공통 계약 D). 상품 이름과 주문 번호는 자격에 복사해 둔 값이다. */
public record ReviewView(long id, long orderId, long orderLineId, long productId, String brandName, String productName,
                         String sizeLabel, int rating, String content, Fit fit, List<PhotoView> photos,
                         String authorName, Instant createdAt, boolean edited, boolean hidden) {

    static ReviewView of(Review r, ReviewEligibility line, List<PhotoView> photos) {
        return new ReviewView(r.getId(), line.getOrderId(), r.getOrderLineId(), r.getProductId(), line.getBrandName(),
                line.getProductName(), r.getSizeLabel(), r.getRating(), r.getContent(), r.getFit(), photos,
                r.getAuthorNameMasked(), r.getCreatedAt(), r.isEdited(), r.isHidden());
    }
}
