package com.fitory.review.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** R2에 올린(또는 올릴) 사진 한 장. reviewId가 null이면 아직 안 붙었거나 떨어진 사진이다. */
@Entity
@Table(name = "review_photos")
public class ReviewPhoto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long reviewId;
    private Long memberId;
    private String objectKey;
    private Short position;
    private Instant createdAt;

    protected ReviewPhoto() {}

    public ReviewPhoto(long memberId, String objectKey, Instant now) {
        this.memberId = memberId;
        this.objectKey = objectKey;
        this.createdAt = now;
    }

    /** 내가 올렸고 아직 어느 후기에도 붙지 않았다. */
    public boolean isAttachableBy(long memberId) {
        return this.memberId == memberId && reviewId == null;
    }

    public void attach(long reviewId, int position) {
        this.reviewId = reviewId;
        this.position = (short) position;
    }

    public Long getId() { return id; }
    public Long getReviewId() { return reviewId; }
    public Long getMemberId() { return memberId; }
    public String getObjectKey() { return objectKey; }
    public Short getPosition() { return position; }
    public Instant getCreatedAt() { return createdAt; }
}
