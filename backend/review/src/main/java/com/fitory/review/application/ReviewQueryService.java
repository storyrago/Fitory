package com.fitory.review.application;

import com.fitory.review.domain.Review;
import com.fitory.review.domain.ReviewEligibility;
import com.fitory.review.domain.ReviewEligibilityRepository;
import com.fitory.review.domain.ReviewRepository;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ReviewQueryService {

    private final ReviewRepository reviews;
    private final ReviewEligibilityRepository eligibilities;
    private final ReviewViews views;
    private final ReviewProperties props;

    public ReviewQueryService(ReviewRepository reviews, ReviewEligibilityRepository eligibilities, ReviewViews views,
                              ReviewProperties props) {
        this.reviews = reviews;
        this.eligibilities = eligibilities;
        this.views = views;
        this.props = props;
    }

    /** 숨기지 않은 후기, 최신순. 로그인하지 않아도 본다. */
    public ReviewPageView byProduct(long productId, int page) {
        return pageView(reviews.findVisibleByProduct(productId, pageable(page)), page);
    }

    /** 숨기지 않은 후기의 요약. 로그인하지 않아도 본다. */
    public ReviewSummaryView summary(long productId) {
        return ReviewSummaryView.of(reviews.summarize(productId));
    }

    /** 내 후기, 최신순. 숨긴 후기도 나온다. */
    public ReviewPageView mine(long memberId, int page) {
        return pageView(reviews.findByMember(memberId, pageable(page)), page);
    }

    public ReviewView mineOne(long memberId, long reviewId) {
        return views.of(reviews.findByIdAndMemberId(reviewId, memberId)
                .orElseThrow(() -> new ApiException(ErrorCode.REVIEW_NOT_FOUND)));
    }

    /** 그 주문에서 자격이 있는 내 줄마다 상태. 자격이 아직 없는 줄(이벤트 처리 전)은 나오지 않는다. */
    public List<LineStatusView> orderLines(long memberId, long orderId) {
        List<ReviewEligibility> lines = eligibilities.findByOrderIdAndMemberIdOrderByOrderLineId(orderId, memberId);
        Map<Long, Long> reviewIds = reviews.findByOrderLineIdIn(
                        lines.stream().map(ReviewEligibility::getOrderLineId).toList()).stream()
                .collect(Collectors.toMap(Review::getOrderLineId, Review::getId));
        return lines.stream()
                .map(l -> new LineStatusView(l.getOrderLineId(), l.status(reviewIds.containsKey(l.getOrderLineId())),
                        reviewIds.get(l.getOrderLineId())))
                .toList();
    }

    private Pageable pageable(int page) {
        if (page < 1) {
            throw ApiException.field(ErrorCode.INVALID_INPUT, "page", "페이지는 1 이상이어야 합니다.");
        }
        return PageRequest.of(page - 1, props.pageSize());
    }

    private ReviewPageView pageView(Page<Review> result, int page) {
        return new ReviewPageView(views.list(result.getContent()), result.getTotalElements(), result.getTotalPages(),
                page);
    }
}
