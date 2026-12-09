package com.fitory.member.infra.security;

import com.fitory.member.domain.Member;
import com.fitory.member.domain.MemberRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.OptionalLong;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 쿠키의 토큰을 검증하고, 회원 상태가 ACTIVE이면 회원 번호를 이 요청의 인증 정보로 등록한다.
 * 토큰이 없거나 틀리면 아무것도 등록하지 않고 넘긴다. 막을지 말지는 보안 설정의 주소별 규칙이 정한다.
 * 빈으로 등록하지 않는다. 빈이면 Spring Boot가 일반 서블릿 필터로도 한 번 더 등록한다.
 */
public class JwtCookieFilter extends OncePerRequestFilter {

    public static final String COOKIE_NAME = "access_token";

    private final TokenService tokens;
    private final MemberRepository members;

    public JwtCookieFilter(TokenService tokens, MemberRepository members) {
        this.tokens = tokens;
        this.members = members;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String token = cookieValue(request);
        if (token != null) {
            OptionalLong memberId = tokens.verify(token);
            // 탈퇴한 회원의 토큰은 만료 전이어도 거부한다
            if (memberId.isPresent() && members.findById(memberId.getAsLong()).filter(Member::isActive).isPresent()) {
                SecurityContext context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(
                        UsernamePasswordAuthenticationToken.authenticated(memberId.getAsLong(), null, List.of()));
                SecurityContextHolder.setContext(context);
            }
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
