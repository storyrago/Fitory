package com.fitory.review.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** 주문 줄 하나의 후기. 사진은 ReviewPhoto가 review_id로 가리킨다(여기서 연관을 두지 않는다). */
@Entity
@Table(name = "reviews")
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long orderLineId;
    private Long memberId;
    private Long productId;
    private String sizeLabel;
    private String authorNameMasked;
    private short rating;
    private String content;

    @Enumerated(EnumType.STRING)
    private Fit fit;

    private boolean hidden;
    private Instant createdAt;
    private Instant updatedAt;

    protected Review() {}

    public Review(ReviewEligibility line, String authorNameMasked, int rating, String content, Fit fit, Instant now) {
        this.orderLineId = line.getOrderLineId();
        this.memberId = line.getMemberId();
        this.productId = line.getProductId();
        this.sizeLabel = line.getSizeLabel();
        this.authorNameMasked = authorNameMasked;
        this.rating = (short) rating;
        this.content = content;
        this.fit = fit;
        this.createdAt = now;
        this.updatedAt = now;
    }

    /** 별점, 글, 핏을 바꾼다. 숨긴 후기인지는 부르는 쪽이 먼저 확인한다. */
    public void edit(int rating, String content, Fit fit, Instant now) {
        this.rating = (short) rating;
        this.content = content;
        this.fit = fit;
        this.updatedAt = now;
    }

    /** 그 줄이 전부 취소되면 숨긴다. 수정 시각은 바꾸지 않는다("수정됨"이 붙지 않게). */
    public void hide() {
        this.hidden = true;
    }

    public boolean isEdited() {
        return updatedAt.isAfter(createdAt);
    }

    public Long getId() { return id; }
    public Long getOrderLineId() { return orderLineId; }
    public Long getMemberId() { return memberId; }
    public Long getProductId() { return productId; }
    public String getSizeLabel() { return sizeLabel; }
    public String getAuthorNameMasked() { return authorNameMasked; }
    public int getRating() { return rating; }
    public String getContent() { return content; }
    public Fit getFit() { return fit; }
    public boolean isHidden() { return hidden; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
