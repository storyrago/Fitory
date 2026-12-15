package com.fitory.ranking.domain;

import com.fitory.ranking.domain.picks.SubTypeActivity;
import java.time.LocalDate;
import java.util.List;

public interface ActivityRepository {

    /**
     * since부터 오늘까지 회원의 세부 유형별 조회 행 수, 최근 조회일, 구매 줄 수(다 취소된 줄은 빼고),
     * 지금 찜해 둔 상품 수(since 0시 이후에 찜한 것만).
     * 세부 유형은 product_stats에서 찾으므로 판매가 멈춘 상품의 기록은 빠진다.
     */
    List<SubTypeActivity> activity(long memberId, LocalDate since);
}
