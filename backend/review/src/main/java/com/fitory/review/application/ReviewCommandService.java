package com.fitory.review.application;

import com.fitory.review.application.member.MemberNotFoundException;
import com.fitory.review.application.member.MemberUnavailableException;
import com.fitory.review.application.photo.PhotoAttacher;
import com.fitory.review.application.photo.PhotoRules;
import com.fitory.review.domain.Fit;
import com.fitory.review.domain.FitMarkPolicy;
import com.fitory.review.domain.NameMasker;
import com.fitory.review.domain.Review;
import com.fitory.review.domain.ReviewEligibility;
import com.fitory.review.domain.ReviewEligibilityRepository;
import com.fitory.review.domain.ReviewPhotoRepository;
import com.fitory.review.domain.ReviewRepository;
import com.fitory.review.infra.client.MemberClient;
import java.time.Clock;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 후기 쓰기·고치기·지우기. 후기, 사진 붙이기, 핏 이벤트 기록이 한 트랜잭션이다. */
@Service
public class ReviewCommandService {

    private final ReviewEligibilityRepository eligibilities;
    private final ReviewRepository reviews;
    private final ReviewPhotoRepository photos;
    private final ReviewRules reviewRules;
    private final PhotoRules photoRules;
    private final PhotoAttacher photoAttacher;
    private final MemberClient members;
    private final ReviewEventOutbox outbox;
    private final ReviewViews views;
    private final Clock clock;
    private final ReviewStatsWriter stats;

    public ReviewCommandService(ReviewEligibilityRepository eligibilities, ReviewRepository reviews,
                                ReviewPhotoRepository photos, ReviewRules reviewRules, PhotoRules photoRules,
                                PhotoAttacher photoAttacher, MemberClient members, ReviewEventOutbox outbox,
                                ReviewViews views, Clock clock, ReviewStatsWriter stats) {
        this.eligibilities = eligibilities;
        this.reviews = reviews;
        this.photos = photos;
        this.reviewRules = reviewRules;
        this.photoRules = photoRules;
        this.photoAttacher = photoAttacher;
        this.members = members;
        this.outbox = outbox;
        this.views = views;
        this.clock = clock;
        this.stats = stats;
    }

    /**
     * 이름은 자격 행을 잠그기 전에 member에서 받는다. member가 늦어도 잠금을 오래 쥐지 않게 하기 위해서다.
     * 자격 행을 잠근 뒤 남은 수량과 기존 후기를 보므로, 같은 줄에 동시에 두 번 써도 뒤의 것은 409를 받는다.
     */
    @Transactional
    public ReviewView create(long memberId, long orderLineId, ReviewInput input) {
        String content = reviewRules.checkContent(input.content());
        List<String> keys = photoRules.checkKeys(input.photoKeys());
        String authorName = NameMasker.mask(authorName(memberId));
        ReviewEligibility line = eligibilities.findForUpdate(orderLineId)
                .filter(e -> e.getMemberId() == memberId)
                .orElseThrow(() -> new ApiException(ErrorCode.ORDER_LINE_NOT_FOUND));
        if (line.remainingQuantity() == 0) {
            throw new ApiException(ErrorCode.REVIEW_LINE_CANCELLED);
        }
        if (reviews.existsByOrderLineId(orderLineId)) {
            throw new ApiException(ErrorCode.REVIEW_ALREADY_EXISTS);
        }
        Review review = reviews.save(new Review(line, authorName, input.rating(), content, input.fit(), clock.instant()));
        stats.apply(review.getProductId(), 1, review.getRating());
        photoAttacher.attach(memberId, review.getId(), keys);
        if (FitMarkPolicy.shouldPublish(null, review.getFit())) {
            outbox.fitMarked(review);
        }
        return views.of(review);
    }

    /** 별점, 글, 핏, 사진 목록 전체를 바꾼다. 빠진 사진은 떨어진 사진이 되고 정리 작업이 하루 뒤 지운다. */
    @Transactional
    public ReviewView update(long memberId, long reviewId, ReviewInput input) {
        String content = reviewRules.checkContent(input.content());
        List<String> keys = photoRules.checkKeys(input.photoKeys());
        Review review = reviews.findMineForUpdate(reviewId, memberId)
                .orElseThrow(() -> new ApiException(ErrorCode.REVIEW_NOT_FOUND));
        if (review.isHidden()) {
            throw new ApiException(ErrorCode.REVIEW_HIDDEN);
        }
        Fit before = review.getFit();
        int ratingBefore = review.getRating();
        review.edit(input.rating(), content, input.fit(), clock.instant());
        stats.apply(review.getProductId(), 0, review.getRating() - ratingBefore);
        // 후기 변경을 먼저 DB에 쓰고 사진을 모두 뗀다. 이후 review는 영속성 컨텍스트 밖이지만 값은 그대로 읽을 수 있다
        photos.detachAll(reviewId);
        photoAttacher.attach(memberId, reviewId, keys);
        if (FitMarkPolicy.shouldPublish(before, review.getFit())) {
            outbox.fitMarked(review);
        }
        return views.of(reviews.findById(reviewId).orElseThrow());
    }

    /**
     * 행을 지운다. 사진 행은 DB가 review_id를 NULL로 바꾸고(ON DELETE SET NULL), R2 파일은 정리 작업이 지운다.
     * 후기 행을 잠가 숨기기와 겹쳐도 합계에서 두 번 빼지 않는다. 숨긴 후기는 이미 빠져 있다.
     */
    @Transactional
    public void delete(long memberId, long reviewId) {
        Review review = reviews.findMineForUpdate(reviewId, memberId)
                .orElseThrow(() -> new ApiException(ErrorCode.REVIEW_NOT_FOUND));
        if (!review.isHidden()) {
            stats.apply(review.getProductId(), -1, -review.getRating());
        }
        reviews.delete(review);
    }

    private String authorName(long memberId) {
        try {
            return members.name(memberId);
        } catch (MemberNotFoundException e) {
            // 토큰은 유효하지만 탈퇴한 회원이다
            throw new ApiException(ErrorCode.LOGIN_REQUIRED);
        } catch (MemberUnavailableException e) {
            throw new ApiException(ErrorCode.DEPENDENCY_UNAVAILABLE);
        }
    }
}
