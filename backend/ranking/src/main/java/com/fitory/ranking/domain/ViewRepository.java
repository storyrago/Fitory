package com.fitory.ranking.domain;

import java.time.LocalDate;

/** 상품 상세 조회 기록. 회원·상품·날짜마다 한 줄이다. */
public interface ViewRepository {

    /** 같은 날 이미 있으면 아무것도 하지 않는다. */
    void record(long memberId, long productId, LocalDate date);

    /** date보다 앞선 날짜의 기록을 지우고 지운 수를 돌려준다. */
    int deleteBefore(LocalDate date);
}
