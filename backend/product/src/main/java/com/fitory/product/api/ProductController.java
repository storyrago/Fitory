package com.fitory.product.api;

import com.fitory.product.application.ProductListResult;
import com.fitory.product.application.ProductQueryService;
import com.fitory.product.domain.CodeTable;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "상품", description = "상품 목록과 상세. 로그인 없이 호출한다")
@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductQueryService queryService;
    private final CodeTable codes;

    public ProductController(ProductQueryService queryService, CodeTable codes) {
        this.queryService = queryService;
        this.codes = codes;
    }

    /** 조건은 모두 문자열로 받아 서비스가 검사한다. 무엇이 틀렸는지 공통 오류 형식으로 안내하기 위해서다. */
    @Operation(summary = "상품 목록 (판매 중인 상품만, 한 페이지 20개)")
    @GetMapping
    ProductListResult list(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId,
                           @Parameter(description = "TOP, OUTER, BOTTOM 중 하나. q나 brandId가 없으면 필수") @RequestParam(required = false) String category,
                           @Parameter(description = "세부 유형 코드. category와 함께만 쓴다") @RequestParam(required = false) String subType,
                           @Parameter(description = "브랜드 번호") @RequestParam(required = false) String brandId,
                           @Parameter(description = "검색어. 50자, 단어 5개까지. 모든 단어가 상품명·브랜드명이나 속성에 맞아야 한다. 결과는 500페이지까지만 넘긴다") @RequestParam(required = false) String q,
                           @Parameter(description = "latest, price_asc, price_desc, discount_desc, sales_desc, rating_desc, wish_desc, relevance(q가 있을 때만). 기본값은 q가 있으면 relevance, 없으면 latest") @RequestParam(required = false) String sort,
                           @Parameter(description = "1 이상의 정수. 기본값 1") @RequestParam(required = false) String page) {
        return queryService.list(memberId, category, subType, brandId, q, sort, page);
    }

    @Operation(summary = "상품 상세 (사이즈별 실측표, 사이즈별 재고 상태, 찜 수와 내 찜 여부)")
    @GetMapping("/{id}")
    ProductDetailResponse detail(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId,
                                 @PathVariable long id) {
        return ProductDetailResponse.from(queryService.detail(id, memberId), codes);
    }
}
