package com.fitory.member.api;

import com.fitory.member.application.MemberService;
import com.fitory.member.domain.Member;
import com.fitory.member.infra.security.TokenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "인증", description = "로그인과 로그아웃. 로그인하면 access_token 쿠키(httpOnly, SameSite=Lax, 2시간)가 내려온다")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final MemberService memberService;
    private final TokenService tokens;

    public AuthController(MemberService memberService, TokenService tokens) {
        this.memberService = memberService;
        this.tokens = tokens;
    }

    /** 이메일과 비밀번호 확인은 서비스가 하고, 여기서는 토큰을 쿠키에 담아 내려 준다. */
    @Operation(summary = "로그인 (쿠키 발급)")
    @PostMapping("/login")
    ResponseEntity<Void> login(@Valid @RequestBody LoginRequest req) {
        Member member = memberService.authenticate(req.email(), req.password());
        String cookie = AuthCookie.issue(tokens.issue(member.getId(), member.getRole()), tokens.ttl()).toString();
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie).build();
    }

    @Operation(summary = "로그아웃 (쿠키 삭제, 로그인 필요)")
    @SecurityRequirement(name = "cookieAuth")
    @PostMapping("/logout")
    ResponseEntity<Void> logout() {
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, AuthCookie.expire().toString()).build();
    }
}
