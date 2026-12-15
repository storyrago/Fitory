package com.fitory.product.api;

import com.fitory.product.application.BrandQueryService;
import com.fitory.product.application.BrandView;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "브랜드", description = "브랜드 페이지 머리말. 상품은 GET /api/products?brandId=로 받는다")
@RestController
@RequestMapping("/api/brands")
public class BrandController {

    private final BrandQueryService brands;

    public BrandController(BrandQueryService brands) {
        this.brands = brands;
    }

    @Operation(summary = "브랜드 번호와 이름")
    @GetMapping("/{id}")
    BrandView brand(@PathVariable long id) {
        return brands.brand(id);
    }
}
