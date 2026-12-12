package com.fitory.review.domain;

/** 상품 후기 집계 한 줄. 이름은 네이티브 쿼리의 열 별칭과 맞춘다. */
public interface ReviewSummaryRow {

    Long getCount();

    /** 후기가 없으면 null. */
    Double getAverage();

    Long getLoose();

    Long getGood();

    Long getTight();
}
