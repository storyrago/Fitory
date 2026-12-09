package com.fitory.size.api;

import com.fitory.size.application.PreferenceService;
import com.fitory.size.domain.Category;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "근소할 때의 선호", description = "두 사이즈 사이일 때 딱 맞게(SNUG) / 넉넉하게(ROOMY)")
@SecurityRequirement(name = "cookieAuth")
@RestController
@RequestMapping("/api/sizes/preferences")
public class PreferenceController {

    private final PreferenceService service;

    public PreferenceController(PreferenceService service) {
        this.service = service;
    }

    @Operation(summary = "카테고리별 선호 저장")
    @PutMapping("/{category}")
    ResponseEntity<Void> save(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId,
                              @PathVariable Category category, @Valid @RequestBody PreferenceRequest req) {
        service.save(memberId, category, req.preference());
        return ResponseEntity.noContent().build();
    }
}
