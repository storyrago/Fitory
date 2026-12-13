package com.fitory.ranking.api;

import com.fitory.ranking.application.BestPageView;
import com.fitory.ranking.application.BestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "베스트와 이건 어때요?", description = "베스트와 이건 어때요?는 로그인 없이 호출한다. 조회 기록은 로그인이 필요하다")
@RestController
@RequestMapping("/api/rankings")
public class RankingController {

    private final BestService best;

    public RankingController(BestService best) {
        this.best = best;
    }

    @Operation(summary = "베스트 (최근 30일 판매량순, 한 페이지 20개, 최대 5페이지)")
    @GetMapping
    BestPageView best(@Parameter(description = "TOP, OUTER, BOTTOM. 없으면 전체") @RequestParam(required = false) String category,
                      @Parameter(description = "세부 유형 코드. category에 속하지 않으면 400") @RequestParam(required = false) String subType,
                      @Parameter(description = "1~5. 기본값 1") @RequestParam(required = false) String page) {
        return best.page(category, subType, page);
    }
}
