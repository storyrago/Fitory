package com.fitory.member.api;

import com.fitory.member.infra.security.JwtCookieFilter;
import java.time.Duration;
import org.springframework.http.ResponseCookie;

final class AuthCookie {

    private AuthCookie() {}

    static ResponseCookie issue(String token, Duration ttl) {
        return ResponseCookie.from(JwtCookieFilter.COOKIE_NAME, token)
                .httpOnly(true).sameSite("Lax").path("/").maxAge(ttl).build();
    }

    static ResponseCookie expire() {
        return ResponseCookie.from(JwtCookieFilter.COOKIE_NAME, "")
                .httpOnly(true).sameSite("Lax").path("/").maxAge(0).build();
    }
}
