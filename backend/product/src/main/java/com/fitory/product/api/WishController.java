package com.fitory.product.api;

import com.fitory.product.application.ProductListResult;
import com.fitory.product.application.ProductQueryService;
import com.fitory.product.application.WishService;
import com.fitory.product.application.WishView;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "찜", description = "로그인 필요. 두 번 눌러도 결과가 같다")
@RestController
public class WishController {

    private final WishService wishes;
    private final ProductQueryService queryService;

    public WishController(WishService wishes, ProductQueryService queryService) {
        this.wishes = wishes;
        this.queryService = queryService;
    }

    @Operation(summary = "찜하기. 이미 찜했어도 성공. 판매 정지 상품은 400")
    @PutMapping("/api/products/{id}/wish")
    WishView wish(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId, @PathVariable long id) {
        return wishes.wish(memberId, id);
    }

    @Operation(summary = "찜 풀기. 찜하지 않았어도 성공. 판매 정지 상품도 풀 수 있다")
    @DeleteMapping("/api/products/{id}/wish")
    WishView unwish(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId, @PathVariable long id) {
        return wishes.unwish(memberId, id);
    }

    @Operation(summary = "내 찜 목록 (최근 찜한 순, 한 페이지 20개). 판매가 멈춘 상품도 status STOPPED로 넣는다")
    @GetMapping("/api/me/wishes")
    ProductListResult myWishes(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId,
                               @Parameter(description = "1 이상의 정수. 기본값 1") @RequestParam(required = false) String page) {
        return queryService.myWishes(memberId, page);
    }
}
