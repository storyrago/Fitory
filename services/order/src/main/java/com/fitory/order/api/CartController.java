package com.fitory.order.api;

import com.fitory.order.application.CartService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 주소에 회원 번호를 받지 않는다. 필터가 토큰에서 꺼내 등록한 회원 번호를 쓴다. */
@Tag(name = "장바구니", description = "로그인한 회원의 장바구니. 상품 정보는 조회할 때마다 product에서 받아 붙인다")
@SecurityRequirement(name = "cookieAuth")
@RestController
@RequestMapping("/api/carts/me")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @Operation(summary = "장바구니 조회 (최근 담은 순)")
    @GetMapping
    CartResponse list(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId) {
        return new CartResponse(cartService.list(memberId).stream().map(CartLineResponse::from).toList());
    }

    @Operation(summary = "담기 (같은 옵션이 있으면 수량을 더한다)")
    @PostMapping("/items")
    ResponseEntity<CartItemResponse> add(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId,
                                         @Valid @RequestBody AddCartItemRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(CartItemResponse.from(cartService.add(memberId, req.variantId(), req.quantity())));
    }

    @Operation(summary = "수량 변경")
    @PatchMapping("/items/{id}")
    CartItemResponse changeQuantity(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId,
                                    @PathVariable long id, @Valid @RequestBody ChangeQuantityRequest req) {
        return CartItemResponse.from(cartService.changeQuantity(memberId, id, req.quantity()));
    }

    @Operation(summary = "삭제")
    @DeleteMapping("/items/{id}")
    ResponseEntity<Void> remove(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId,
                                @PathVariable long id) {
        cartService.remove(memberId, id);
        return ResponseEntity.noContent().build();
    }
}
