package com.fitory.size.api;

import com.fitory.size.application.GarmentService;
import com.fitory.size.domain.Category;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "기준 옷", description = "구매한 옷 중 추천 계산에 쓸 옷을 고르고 핏 표시를 붙인다")
@SecurityRequirement(name = "cookieAuth")
@RestController
@RequestMapping("/api/sizes/garments")
public class GarmentController {

    private final GarmentService service;

    public GarmentController(GarmentService service) {
        this.service = service;
    }

    @Operation(summary = "내 기준 옷 목록 (최근 구매 순)")
    @GetMapping
    List<GarmentResponse> list(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId,
                               @RequestParam Category category) {
        return service.list(memberId, category).stream().map(GarmentResponse::from).toList();
    }

    @Operation(summary = "계산에 넣기/빼기 (다른 회원의 옷이면 404)")
    @PatchMapping("/{garmentId}")
    GarmentResponse changeIncluded(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId,
                                   @PathVariable long garmentId, @Valid @RequestBody ChangeIncludedRequest req) {
        return GarmentResponse.from(service.changeIncluded(memberId, garmentId, req.included()));
    }

    @Operation(summary = "핏 표시 (큼 LOOSE / 잘 맞음 GOOD / 작음 TIGHT, null이면 지움. 다른 회원의 옷이면 404)")
    @PutMapping("/{garmentId}/fit-feedback")
    GarmentResponse changeFitFeedback(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId,
                                      @PathVariable long garmentId, @RequestBody FitFeedbackRequest req) {
        return GarmentResponse.from(service.changeFitFeedback(memberId, garmentId, req.fitFeedback()));
    }
}
