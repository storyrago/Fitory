package com.fitory.ranking.api;

import com.fitory.ranking.application.BestPageView;
import com.fitory.ranking.application.BestService;
import com.fitory.ranking.application.PicksService;
import com.fitory.ranking.application.PicksView;
import com.fitory.ranking.application.ViewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "베스트와 이건 어때요?", description = "베스트와 이건 어때요?는 로그인 없이 호출한다. 조회 기록은 로그인이 필요하다")
@RestController
@RequestMapping("/api/rankings")
public class RankingController {

    private final BestService best;
    private final ViewService views;
    private final PicksService picks;

    public RankingController(BestService best, ViewService views, PicksService picks) {
        this.best = best;
        this.views = views;
        this.picks = picks;
    }

    @Operation(summary = "베스트 (최근 30일 판매량순, 한 페이지 20개, 최대 5페이지)")
    @GetMapping
    BestPageView best(@Parameter(description = "TOP, OUTER, BOTTOM. 없으면 전체") @RequestParam(required = false) String category,
                      @Parameter(description = "세부 유형 코드. category에 속하지 않으면 400") @RequestParam(required = false) String subType,
                      @Parameter(description = "1~5. 기본값 1") @RequestParam(required = false) String page) {
        return best.page(category, subType, page);
    }

    /** 토큰이 없거나 맞지 않으면 memberId는 null이고 대체 구역을 준다. */
    @Operation(summary = "이건 어때요? (로그인하면 자주 본 세부 유형으로 개인화)")
    @GetMapping("/picks")
    PicksView picks(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId) {
        return picks.picks(memberId);
    }

    @Operation(summary = "상품 상세 조회 기록 (하루에 한 번만 센다)", security = @SecurityRequirement(name = "cookieAuth"))
    @PostMapping("/views")
    ResponseEntity<Void> view(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId,
                              @Valid @RequestBody ViewRequest request) {
        views.record(memberId, request.productId());
        return ResponseEntity.noContent().build();
    }
}
