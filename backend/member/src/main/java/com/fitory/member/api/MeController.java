package com.fitory.member.api;

import com.fitory.member.application.MemberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "내 정보", description = "로그인한 회원 자신의 정보. 주소에 회원 번호를 받지 않고 쿠키의 토큰에 든 번호를 쓴다")
@SecurityRequirement(name = "cookieAuth")
@RestController
@RequestMapping("/api/members/me")
public class MeController {

    private final MemberService memberService;

    public MeController(MemberService memberService) {
        this.memberService = memberService;
    }

    @Operation(summary = "내 정보 조회")
    @GetMapping
    MemberResponse me(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId) {
        return MemberResponse.from(memberService.get(memberId));
    }

    @Operation(summary = "내 정보 수정 (현재 비밀번호 확인)")
    @PatchMapping
    MemberResponse update(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId, @Valid @RequestBody UpdateProfileRequest req) {
        return MemberResponse.from(memberService.updateProfile(
                memberId, req.currentPassword(), req.name(), req.phone(), req.newPassword()));
    }

    @Operation(summary = "탈퇴 (현재 비밀번호 확인, 쿠키 삭제)")
    @DeleteMapping
    ResponseEntity<Void> withdraw(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId, @Valid @RequestBody WithdrawRequest req) {
        memberService.withdraw(memberId, req.currentPassword());
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, AuthCookie.expire().toString()).build();
    }
}
