package com.fitory.review.application;

import com.fitory.review.application.photo.PhotoStorage;
import com.fitory.review.domain.Review;
import com.fitory.review.domain.ReviewEligibility;
import com.fitory.review.domain.ReviewEligibilityRepository;
import com.fitory.review.domain.ReviewPhoto;
import com.fitory.review.domain.ReviewPhotoRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** 후기 목록을 응답 모양으로 바꾼다. 자격과 사진은 후기 수와 상관없이 쿼리 한 번씩으로 가져온다. */
@Component
public class ReviewViews {

    private final ReviewEligibilityRepository eligibilities;
    private final ReviewPhotoRepository photos;
    private final PhotoStorage storage;

    public ReviewViews(ReviewEligibilityRepository eligibilities, ReviewPhotoRepository photos, PhotoStorage storage) {
        this.eligibilities = eligibilities;
        this.photos = photos;
        this.storage = storage;
    }

    public ReviewView of(Review review) {
        return list(List.of(review)).getFirst();
    }

    public List<ReviewView> list(List<Review> reviews) {
        if (reviews.isEmpty()) {
            return List.of();
        }
        Map<Long, ReviewEligibility> lines = eligibilities.findAllById(
                        reviews.stream().map(Review::getOrderLineId).toList()).stream()
                .collect(Collectors.toMap(ReviewEligibility::getOrderLineId, Function.identity()));
        Map<Long, List<PhotoView>> photosByReview = photos.findAttached(reviews.stream().map(Review::getId).toList())
                .stream()
                .collect(Collectors.groupingBy(ReviewPhoto::getReviewId, LinkedHashMap::new,
                        Collectors.mapping(p -> new PhotoView(p.getObjectKey(), storage.publicUrl(p.getObjectKey())),
                                Collectors.toList())));
        return reviews.stream()
                .map(r -> ReviewView.of(r, lines.get(r.getOrderLineId()), photosByReview.getOrDefault(r.getId(), List.of())))
                .toList();
    }
}
