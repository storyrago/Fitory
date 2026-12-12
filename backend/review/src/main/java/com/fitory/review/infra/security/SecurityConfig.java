package com.fitory.review.infra.security;

import java.time.Clock;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.client.RestClient;

@Configuration
public class SecurityConfig {

    @Bean
    PublicKeySource publicKeySource(@Qualifier("memberClient") RestClient memberClient) {
        return new MemberPublicKeySource(memberClient);
    }

    @Bean
    TokenVerifier tokenVerifier(PublicKeySource keys, Clock clock) {
        return new TokenVerifier(keys, clock);
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, TokenVerifier verifier) throws Exception {
        return http
                // CSRF는 SameSite=Lax 쿠키와 "상태를 바꾸는 API는 GET으로 받지 않는다"는 규칙으로 막는다(1-A와 같음)
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .logout(logout -> logout.disable())
                // 어느 주소가 로그인이 필요한지는 여기 한 곳에만 적는다.
                // 상품 후기 목록(GET /api/reviews)과 후기 요약(GET /api/reviews/summary)만 로그인 없이 연다.
                // /api/reviews/me 등은 로그인이 필요하다
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/reviews", "/api/reviews/summary").permitAll()
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().permitAll())
                .addFilterBefore(new JwtCookieFilter(verifier), UsernamePasswordAuthenticationFilter.class)
                .exceptionHandling(handling -> handling.authenticationEntryPoint(new LoginRequiredEntryPoint()))
                .build();
    }
}
