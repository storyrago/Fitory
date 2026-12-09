package com.fitory.size.api;

import com.fitory.size.application.RecommendationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "사이즈 추천", description = "구매한 옷의 실측과 평소 사이즈로 상품의 사이즈를 추천한다")
@RestController
@RequestMapping("/api/sizes/recommendations")
public class RecommendationController {

    private final RecommendationService service;

    public RecommendationController(RecommendationService service) {
        this.service = service;
    }

    /** 로그인하지 않아도 부를 수 있다. 그때 memberId는 null이고 LOGIN_REQUIRED 상태만 준다. */
    @Operation(summary = "상품 사이즈 추천 (비로그인이면 LOGIN_REQUIRED)")
    @GetMapping
    RecommendationResponse recommend(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId,
                                     @RequestParam long productId) {
        return RecommendationResponse.from(service.recommend(memberId, productId));
    }
}
