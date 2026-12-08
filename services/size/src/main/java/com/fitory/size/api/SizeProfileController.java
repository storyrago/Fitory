package com.fitory.size.api;

import com.fitory.size.application.SizeProfileService;
import com.fitory.size.domain.SizeSystem;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "평소 사이즈", description = "가입 직후와 마이페이지에서 입력하는 한국 표기 평소 사이즈")
@RestController
@RequestMapping("/api/sizes/profile")
public class SizeProfileController {

    private final SizeProfileService service;

    public SizeProfileController(SizeProfileService service) {
        this.service = service;
    }

    @Operation(summary = "내 평소 사이즈 (없으면 모두 null)")
    @SecurityRequirement(name = "cookieAuth")
    @GetMapping
    SizeProfileResponse get(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId) {
        return service.find(memberId).map(SizeProfileResponse::from).orElse(SizeProfileResponse.EMPTY);
    }

    @Operation(summary = "평소 사이즈 저장 (통째로 바꾼다. 라벨은 사이즈표에 있는 값만)")
    @SecurityRequirement(name = "cookieAuth")
    @PutMapping
    SizeProfileResponse save(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId,
                             @RequestBody SizeProfileRequest req) {
        return SizeProfileResponse.from(service.save(memberId, req.toInput()));
    }

    @Operation(summary = "고를 수 있는 라벨 (로그인 불필요, 화면 드롭다운용)")
    @GetMapping("/options")
    Map<SizeSystem, List<String>> options() {
        return service.options();
    }
}
