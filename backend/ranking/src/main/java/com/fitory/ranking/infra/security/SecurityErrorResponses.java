package com.fitory.ranking.infra.security;

import com.fitory.ranking.application.ErrorCode;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.http.MediaType;

/** 필터 단계에서 거부되면 GlobalExceptionHandler를 거치지 않는다. 공통 오류 형식을 여기서 직접 쓴다. */
final class SecurityErrorResponses {

    private SecurityErrorResponses() {}

    static void write(HttpServletResponse response, ErrorCode code) throws IOException {
        response.setStatus(code.status());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(
                "{\"code\":\"%s\",\"message\":\"%s\",\"fieldErrors\":[]}".formatted(code.name(), code.message()));
    }
}
