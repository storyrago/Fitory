package com.fitory.product.api;

import com.fitory.product.application.ApiException;
import com.fitory.product.application.ErrorCode;
import com.fitory.product.application.ProductStatView;
import com.fitory.product.application.ProductStatsService;
import com.fitory.product.domain.ProductSummary;
import io.swagger.v3.oas.annotations.Hidden;
import java.util.Arrays;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** ranking이 통계 동기화와 카드 표시에 쓴다. nginx가 /internal/ 주소를 외부에 전달하지 않는다. */
@Hidden
@RestController
public class InternalProductController {

    private final ProductStatsService service;

    public InternalProductController(ProductStatsService service) {
        this.service = service;
    }

    @GetMapping("/internal/products/stats")
    List<ProductStatView> stats() {
        return service.stats();
    }

    /** 숫자가 아닌 번호는 400이다. List<Long>으로 받으면 전역 처리기가 다른 오류로 바꾸므로 직접 읽는다. */
    @GetMapping("/internal/products/cards")
    List<ProductSummary> cards(@RequestParam(required = false) String ids) {
        return service.cards(parse(ids));
    }

    private static List<Long> parse(String ids) {
        if (ids == null || ids.isBlank()) {
            return List.of();
        }
        try {
            return Arrays.stream(ids.split(",", -1)).map(String::trim).map(Long::valueOf).toList();
        } catch (NumberFormatException e) {
            throw ApiException.field(ErrorCode.INVALID_INPUT, "ids", "상품 번호는 숫자로 보내 주세요.");
        }
    }
}
