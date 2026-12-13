package com.fitory.ranking.support;

import com.fitory.ranking.application.review.ReviewStatsRow;
import com.fitory.ranking.application.review.ReviewUnavailableException;
import com.fitory.ranking.infra.client.ReviewClient;
import java.util.List;

/** review 대신 쓴다. */
public class FakeReviewClient implements ReviewClient {

    private volatile List<ReviewStatsRow> stats = List.of();
    private volatile boolean down;

    public void stats(ReviewStatsRow... rows) {
        this.stats = List.of(rows);
    }

    public void down(boolean down) {
        this.down = down;
    }

    public void reset() {
        stats = List.of();
        down = false;
    }

    @Override
    public List<ReviewStatsRow> stats() {
        if (down) {
            throw new ReviewUnavailableException("review가 응답하지 않습니다(테스트)", null);
        }
        return stats;
    }
}
