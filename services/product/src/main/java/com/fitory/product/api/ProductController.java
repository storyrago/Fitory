package com.fitory.product.api;

import com.fitory.product.application.ProductListResult;
import com.fitory.product.application.ProductQueryService;
import com.fitory.product.domain.CodeTable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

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
    @GetMapping
    ProductListResult list(@RequestParam(required = false) String category,
                           @RequestParam(required = false) String subType,
                           @RequestParam(required = false) String sort,
                           @RequestParam(required = false) String page) {
        return queryService.list(category, subType, sort, page);
    }

    @GetMapping("/{id}")
    ProductDetailResponse detail(@PathVariable long id) {
        return ProductDetailResponse.from(queryService.detail(id), codes);
    }
}
