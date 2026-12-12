package com.fitory.review.api;

import com.fitory.review.application.LineStatusView;
import com.fitory.review.application.ReviewCommandService;
import com.fitory.review.application.ReviewPageView;
import com.fitory.review.application.ReviewQueryService;
import com.fitory.review.application.ReviewSummaryView;
import com.fitory.review.application.ReviewView;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "후기", description = "확정된 주문 상품의 후기. 상품 후기 목록 외에는 로그인이 필요하다")
@SecurityRequirement(name = "cookieAuth")
@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewCommandService commands;
    private final ReviewQueryService queries;

    public ReviewController(ReviewCommandService commands, ReviewQueryService queries) {
        this.commands = commands;
        this.queries = queries;
    }

    @Operation(summary = "상품 후기 목록 (로그인 불필요. 숨기지 않은 후기, 최신순, 10개씩. page는 1부터)")
    @SecurityRequirements
    @GetMapping
    ReviewPageView byProduct(@RequestParam long productId, @RequestParam(defaultValue = "1") int page) {
        return queries.byProduct(productId, page);
    }

    @Operation(summary = "상품 후기 요약 (로그인 불필요. 숨긴 후기 제외. 별점 평균과 개수, 핏별 개수)")
    @SecurityRequirements
    @GetMapping("/summary")
    ReviewSummaryView summary(@RequestParam long productId) {
        return queries.summary(productId);
    }

    @Operation(summary = "내 후기 (최신순, 숨긴 후기 포함)")
    @GetMapping("/me")
    ReviewPageView mine(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId,
                        @RequestParam(defaultValue = "1") int page) {
        return queries.mine(memberId, page);
    }

    @Operation(summary = "내 후기 하나 (수정 화면용. 남의 후기는 404)")
    @GetMapping("/{reviewId}")
    ReviewView mineOne(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId, @PathVariable long reviewId) {
        return queries.mineOne(memberId, reviewId);
    }

    @Operation(summary = "주문의 줄마다 후기 상태 (WRITABLE, WRITTEN, CANCELLED. 자격이 아직 없는 줄은 빠진다)")
    @GetMapping("/orders/{orderId}")
    List<LineStatusView> orderLines(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId,
                                    @PathVariable long orderId) {
        return queries.orderLines(memberId, orderId);
    }

    @Operation(summary = "후기 쓰기 (주문 줄 하나에 하나. 전부 취소된 줄은 409, 이미 썼으면 409)")
    @PostMapping
    ResponseEntity<ReviewView> create(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId,
                                      @Valid @RequestBody CreateReviewRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(commands.create(memberId, req.orderLineId(), req.toInput()));
    }

    @Operation(summary = "후기 고치기 (별점·글·핏·사진 목록 전체. 숨긴 후기는 409)")
    @PutMapping("/{reviewId}")
    ReviewView update(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId, @PathVariable long reviewId,
                      @Valid @RequestBody UpdateReviewRequest req) {
        return commands.update(memberId, reviewId, req.toInput());
    }

    @Operation(summary = "후기 지우기 (숨긴 후기도 지울 수 있다)")
    @DeleteMapping("/{reviewId}")
    ResponseEntity<Void> delete(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId,
                                @PathVariable long reviewId) {
        commands.delete(memberId, reviewId);
        return ResponseEntity.noContent().build();
    }
}
