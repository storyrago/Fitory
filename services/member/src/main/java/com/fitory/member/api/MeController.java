package com.fitory.member.api;

import com.fitory.member.application.MemberService;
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

@RestController
@RequestMapping("/api/members/me")
public class MeController {

    private final MemberService memberService;

    public MeController(MemberService memberService) {
        this.memberService = memberService;
    }

    @GetMapping
    MemberResponse me(@AuthenticationPrincipal Long memberId) {
        return MemberResponse.from(memberService.get(memberId));
    }

    @PatchMapping
    MemberResponse update(@AuthenticationPrincipal Long memberId, @Valid @RequestBody UpdateProfileRequest req) {
        return MemberResponse.from(memberService.updateProfile(
                memberId, req.currentPassword(), req.name(), req.phone(), req.newPassword()));
    }

    @DeleteMapping
    ResponseEntity<Void> withdraw(@AuthenticationPrincipal Long memberId, @Valid @RequestBody WithdrawRequest req) {
        memberService.withdraw(memberId, req.currentPassword());
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, AuthCookie.expire().toString()).build();
    }
}
