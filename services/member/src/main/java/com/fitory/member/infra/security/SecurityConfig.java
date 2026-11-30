package com.fitory.member.infra.security;

import com.fitory.member.domain.MemberRepository;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    JwtKeyStore jwtKeyStore(@Value("${fitory.jwt.key-dir}") Path keyDir) {
        return new JwtKeyStore(keyDir);
    }

    @Bean
    TokenService tokenService(JwtKeyStore keys, Clock clock, @Value("${fitory.jwt.ttl}") Duration ttl) {
        return new TokenService(keys.privateKey(), keys.publicKey(), clock, ttl);
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, TokenService tokens, MemberRepository members) throws Exception {
        return http
                // CSRF는 SameSite=Lax 쿠키와 "상태를 바꾸는 API는 GET으로 받지 않는다"는 규칙으로 막는다.
                // 방어가 겹치므로 Spring Security의 CSRF 토큰 기능은 끈다.
                .csrf(csrf -> csrf.disable())
                // 서버는 로그인 상태를 저장하지 않는다. 요청마다 쿠키의 토큰으로 확인한다
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Spring Security의 기본 로그인 화면과 로그아웃 주소는 쓰지 않는다
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .logout(logout -> logout.disable())
                // 어느 주소가 로그인이 필요한지는 여기 한 곳에만 적는다
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/members/me", "/api/members/me/**", "/api/auth/logout").authenticated()
                        .anyRequest().permitAll())
                .addFilterBefore(new JwtCookieFilter(tokens, members), UsernamePasswordAuthenticationFilter.class)
                .exceptionHandling(handling -> handling.authenticationEntryPoint(new LoginRequiredEntryPoint()))
                .build();
    }
}
