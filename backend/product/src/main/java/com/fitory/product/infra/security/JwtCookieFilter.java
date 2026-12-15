package com.fitory.product.infra.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 쿠키의 토큰이 맞으면 회원 번호를 이 요청의 인증 정보로 등록한다. 회원 상태는 확인하지 않는다(order와 같다).
 * 로그인 없이 허용한 주소(상품 목록과 상세)에서도 토큰이 있으면 회원 번호를 등록한다. 찜 여부를 채우는 데 쓴다.
 * 빈으로 등록하지 않는다. 빈이면 Spring Boot가 일반 서블릿 필터로도 한 번 더 등록한다.
 */
public class JwtCookieFilter extends OncePerRequestFilter {

    public static final String COOKIE_NAME = "access_token";

    private final TokenVerifier verifier;

    public JwtCookieFilter(TokenVerifier verifier) {
        this.verifier = verifier;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String token = cookieValue(request);
        if (token != null) {
            verifier.verify(token).ifPresent(verified -> {
                SecurityContext context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(verified.memberId(), null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + verified.role()))));
                SecurityContextHolder.setContext(context);
            });
        }
        chain.doFilter(request, response);
    }

    private static String cookieValue(HttpServletRequest request) {
        if (request.getCookies() == null) {
            return null;
        }
        for (Cookie cookie : request.getCookies()) {
            if (COOKIE_NAME.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }
}
