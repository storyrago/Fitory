package com.fitory.order.api;

import com.fitory.order.application.CancellationService;
import com.fitory.order.domain.RefundQuote;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "주문 취소", description = "확정된 주문을 수량 단위로 취소 신청한다. 관리자가 승인하면 환불과 재고 복구가 뒤에서 진행된다")
@SecurityRequirement(name = "cookieAuth")
@RestController
@RequestMapping("/api/orders/{orderId}/cancellations")
public class CancellationController {

    private final CancellationService service;

    public CancellationController(CancellationService service) {
        this.service = service;
    }

    @Operation(summary = "환불 예정액 계산 (저장하지 않는다)")
    @PostMapping("/preview")
    RefundQuote preview(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId,
                        @PathVariable long orderId, @Valid @RequestBody CancelPreviewRequest req) {
        return service.preview(memberId, orderId, req.lines().stream().map(CancelLineRequest::toInput).toList());
    }

    @Operation(summary = "취소 신청")
    @PostMapping
    ResponseEntity<CancellationResponse> request(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId,
                                                 @PathVariable long orderId, @Valid @RequestBody CancelRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(CancellationResponse.from(service.request(memberId, orderId, req.toCommand())));
    }

    @Operation(summary = "신청 철회 (승인이나 거절 전에만)")
    @PostMapping("/{cancellationId}/withdraw")
    CancellationResponse withdraw(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId,
                                  @PathVariable long orderId, @PathVariable long cancellationId) {
        return CancellationResponse.from(service.withdraw(memberId, orderId, cancellationId));
    }
}
