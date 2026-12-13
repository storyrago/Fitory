package com.fitory.ranking.infra.client;

import com.fitory.ranking.application.review.ReviewStatsRow;
import java.util.List;

/** review의 내부 API. 받지 못하면 ReviewUnavailableException. */
public interface ReviewClient {

    /** 후기가 있는 상품 전체의 숨기지 않은 후기 수와 별점 합. */
    List<ReviewStatsRow> stats();
}
