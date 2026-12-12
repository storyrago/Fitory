package com.fitory.product.api;

import com.fitory.product.application.PriceChangeService;
import com.fitory.product.application.PriceView;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 판매사의 가격 변경. 관리자 화면(5단계)이 생기기 전까지 시연과 테스트에서 직접 부른다.
 * nginx가 /internal/ 주소를 외부에 전달하지 않는다.
 */
@Hidden
@RestController
public class InternalPriceController {

    private final PriceChangeService service;

    public InternalPriceController(PriceChangeService service) {
        this.service = service;
    }

    @PutMapping("/internal/products/{id}/price")
    PriceView change(@PathVariable long id, @RequestBody PriceChangeRequest req) {
        return service.change(id, req.listPrice(), req.discountRate());
    }
}
