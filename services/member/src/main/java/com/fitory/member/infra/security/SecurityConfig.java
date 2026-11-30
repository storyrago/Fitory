package com.fitory.member.infra.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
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
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .build();
    }
}
