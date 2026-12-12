package com.fitory.review.api;

import com.fitory.review.application.ReviewCommandService;
import com.fitory.review.application.ReviewView;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "후기", description = "확정된 주문 상품의 후기. 상품 후기 목록 외에는 로그인이 필요하다")
@SecurityRequirement(name = "cookieAuth")
@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewCommandService commands;

    public ReviewController(ReviewCommandService commands) {
        this.commands = commands;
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
