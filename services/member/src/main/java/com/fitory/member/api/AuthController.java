package com.fitory.member.api;

import com.fitory.member.application.MemberService;
import com.fitory.member.infra.security.TokenService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
    @PostMapping("/login")
    ResponseEntity<Void> login(@Valid @RequestBody LoginRequest req) {
        long memberId = memberService.authenticate(req.email(), req.password());
        String cookie = AuthCookie.issue(tokens.issue(memberId), tokens.ttl()).toString();
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie).build();
    }

    @PostMapping("/logout")
    ResponseEntity<Void> logout() {
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, AuthCookie.expire().toString()).build();
    }
}
