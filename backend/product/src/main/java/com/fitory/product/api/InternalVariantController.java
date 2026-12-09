package com.fitory.product.api;

import com.fitory.product.application.ApiException;
import com.fitory.product.application.ErrorCode;
import com.fitory.product.application.VariantInfo;
import com.fitory.product.application.VariantQueryService;
import io.swagger.v3.oas.annotations.Hidden;
import java.util.Arrays;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** order가 장바구니와 주문 금액 계산에 쓴다. nginx가 /internal/ 주소를 외부에 전달하지 않는다. */
@Hidden
@RestController
public class InternalVariantController {

    private final VariantQueryService service;

    public InternalVariantController(VariantQueryService service) {
        this.service = service;
    }

    /** 숫자가 아닌 번호는 400이다. List<Long>으로 받으면 전역 처리기가 상품 번호 자리처럼 404로 바꾸므로 직접 읽는다. */
    @GetMapping("/internal/variants")
    List<VariantInfo> find(@RequestParam(required = false) String ids) {
        return service.find(parse(ids));
    }

    private static List<Long> parse(String ids) {
        if (ids == null || ids.isBlank()) {
            return List.of();
        }
        try {
            return Arrays.stream(ids.split(",", -1)).map(String::trim).map(Long::valueOf).toList();
        } catch (NumberFormatException e) {
            throw ApiException.field(ErrorCode.INVALID_INPUT, "ids", "사이즈 옵션 번호는 숫자로 보내 주세요.");
        }
    }
}
