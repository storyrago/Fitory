package com.fitory.order.api;

import com.fitory.order.application.AdminCancellationItem;
import com.fitory.order.application.AdminCancellationPage;
import com.fitory.order.application.AdminCancellationQueryService;
import com.fitory.order.application.CancellationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "관리자 취소 관리", description = "ADMIN 역할만 쓸 수 있다. 승인하면 환불과 재고 복구 워크플로가 시작된다")
@SecurityRequirement(name = "cookieAuth")
@RestController
@RequestMapping("/api/admin/cancellations")
public class AdminCancellationController {

    private final CancellationService service;
    private final AdminCancellationQueryService queryService;

    public AdminCancellationController(CancellationService service, AdminCancellationQueryService queryService) {
        this.service = service;
        this.queryService = queryService;
    }

    @Operation(summary = "취소 목록 (상태로 거름, 신청 오래된 순, 한 페이지 20개)")
    @GetMapping
    AdminCancellationPage page(@RequestParam(required = false) String status,
                               @RequestParam(required = false) String page) {
        return queryService.page(status, page);
    }

    @Operation(summary = "승인. 환불과 재고 복구는 뒤에서 진행된다")
    @PostMapping("/{id}/approve")
    AdminCancellationItem approve(@PathVariable long id) {
        service.approve(id);
        return queryService.item(id);
    }

    @Operation(summary = "거절 (사유 1~200자)")
    @PostMapping("/{id}/reject")
    AdminCancellationItem reject(@PathVariable long id, @Valid @RequestBody RejectRequest req) {
        service.reject(id, req.reason());
        return queryService.item(id);
    }
}
