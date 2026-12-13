package com.fitory.review.api;

import com.fitory.review.application.ReviewStatView;
import com.fitory.review.application.ReviewStatsService;
import io.swagger.v3.oas.annotations.Hidden;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** ranking이 통계 동기화에 쓴다. nginx가 /internal/ 주소를 외부에 전달하지 않는다. */
@Hidden
@RestController
public class InternalReviewStatsController {

    private final ReviewStatsService service;

    public InternalReviewStatsController(ReviewStatsService service) {
        this.service = service;
    }

    @GetMapping("/internal/reviews/stats")
    List<ReviewStatView> stats() {
        return service.stats();
    }
}
