package com.fitory.member.infra.security;

import com.fitory.member.application.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;

/**
 * 보호 주소에 인증 정보 없이 들어온 요청에 응답한다.
 * 필터 단계에서 거부되므로 GlobalExceptionHandler를 거치지 않는다. 그래서 공통 오류 형식을 여기서 직접 쓴다.
 */
public class LoginRequiredEntryPoint implements AuthenticationEntryPoint {

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException e)
            throws IOException {
        ErrorCode code = ErrorCode.LOGIN_REQUIRED;
        response.setStatus(code.status());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(
                "{\"code\":\"%s\",\"message\":\"%s\",\"fieldErrors\":[]}".formatted(code.name(), code.message()));
    }
}
