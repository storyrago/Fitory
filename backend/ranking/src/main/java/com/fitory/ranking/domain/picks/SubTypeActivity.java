package com.fitory.ranking.domain.picks;

import java.time.LocalDate;

/**
 * 한 회원의 세부 유형 하나에 대한 최근 기록.
 *
 * @param views      조회 기록 행 수(상품·날짜마다 한 줄)
 * @param purchases  구매 줄 수(다 취소된 줄은 빼고)
 * @param wishes     지금 찜해 둔 상품 수(찜한 지 30일 안인 것만)
 * @param lastViewed 가장 최근 조회 날짜. 조회가 없으면 null
 */
public record SubTypeActivity(String subType, int views, int purchases, int wishes, LocalDate lastViewed) {

    /** 찜이 없는 기록. */
    public SubTypeActivity(String subType, int views, int purchases, LocalDate lastViewed) {
        this(subType, views, purchases, 0, lastViewed);
    }
}
