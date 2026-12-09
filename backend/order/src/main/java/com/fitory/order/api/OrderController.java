package com.fitory.order.api;

import com.fitory.order.application.OrderPage;
import com.fitory.order.application.OrderQueryService;
import com.fitory.order.application.OrderService;
import com.fitory.order.application.Quote;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "주문", description = "주문서 계산, 주문 생성, 주문 조회. 주문 생성은 202를 돌려주고 사가는 뒤에서 진행된다")
@SecurityRequirement(name = "cookieAuth")
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;
    private final OrderQueryService queryService;

    public OrderController(OrderService orderService, OrderQueryService queryService) {
        this.orderService = orderService;
        this.queryService = queryService;
    }

    @Operation(summary = "주문서 계산 (저장하지 않는다)")
    @PostMapping("/preview")
    Quote preview(@Valid @RequestBody PreviewRequest req) {
        return orderService.quote(req.items().stream().map(OrderItemRequest::toInput).toList());
    }

    @Operation(summary = "주문 생성. 같은 requestId로 다시 보내면 처음 만든 주문 번호를 돌려준다")
    @PostMapping
    ResponseEntity<PlaceOrderResponse> place(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId,
                                             @Valid @RequestBody PlaceOrderRequest req) {
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(new PlaceOrderResponse(orderService.place(memberId, req.toCommand())));
    }

    @Operation(summary = "주문 상세. 처리 중 화면이 이 주소로 상태를 확인한다")
    @GetMapping("/{id}")
    OrderDetailResponse detail(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId,
                               @PathVariable long id) {
        return OrderDetailResponse.from(queryService.detail(memberId, id));
    }

    @Operation(summary = "내 주문내역 (최신순, 한 페이지 10개)")
    @GetMapping
    OrderPage page(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId,
                   @RequestParam(required = false) String page) {
        return queryService.page(memberId, page);
    }
}
