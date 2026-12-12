package com.fitory.product.api;

import com.fitory.product.insight.PriceInsight;
import com.fitory.product.insight.PriceInsightService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "상품", description = "상품 목록과 상세. 로그인 없이 호출한다")
@RestController
@RequestMapping("/api/products")
public class PriceInsightController {

    private final PriceInsightService service;

    public PriceInsightController(PriceInsightService service) {
        this.service = service;
    }

    @Operation(summary = "할인 사유로 보이는 점과 가격 이력 (가격·재고·판매 기록으로 추정한 값)")
    @GetMapping("/{id}/price-insight")
    PriceInsight priceInsight(@PathVariable long id) {
        return service.insight(id);
    }
}
