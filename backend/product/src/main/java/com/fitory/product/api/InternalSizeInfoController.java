package com.fitory.product.api;

import com.fitory.product.application.ProductSizeInfo;
import com.fitory.product.application.SizeInfoQueryService;
import com.fitory.product.application.VariantSizeInfo;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * size가 기준 옷 저장과 사이즈 추천에 쓴다. nginx가 /internal/ 주소를 외부에 전달하지 않는다.
 * 숫자가 아닌 번호는 전역 처리기가 404로 바꾼다.
 */
@Hidden
@RestController
public class InternalSizeInfoController {

    private final SizeInfoQueryService service;

    public InternalSizeInfoController(SizeInfoQueryService service) {
        this.service = service;
    }

    @GetMapping("/internal/variants/{variantId}/size-info")
    VariantSizeInfo variant(@PathVariable long variantId) {
        return service.variant(variantId);
    }

    @GetMapping("/internal/products/{productId}/size-info")
    ProductSizeInfo product(@PathVariable long productId) {
        return service.product(productId);
    }
}
