package com.fitory.ranking.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** product_stats와 rating_baseline. category, subType이 null이면 조건에서 뺀다. */
public interface ProductStatRepository {

    /** 한 트랜잭션에서 product_stats를 모두 지우고 다시 넣고 기준값을 바꾼다. */
    void replaceAll(List<ProductStat> stats, RatingBaseline baseline, Instant syncedAt);

    /** 동기화가 한 번도 성공하지 못했으면 빈 값. */
    Optional<RatingBaseline> baseline();

    /** 번호순. */
    List<ProductStat> findAll();

    long count(Category category, String subType);

    /** 판매량 내림차순, 같으면 번호 오름차순. */
    List<ProductStat> findBySales(Category category, String subType, int limit, long offset);

    boolean exists(long productId);
}
