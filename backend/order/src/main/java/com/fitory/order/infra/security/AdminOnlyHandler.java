package com.fitory.order.infra.security;

import com.fitory.order.application.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;

/** 로그인은 했지만 관리자가 아닌 요청. */
public class AdminOnlyHandler implements AccessDeniedHandler {

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException e)
            throws IOException {
        SecurityErrorResponses.write(response, ErrorCode.FORBIDDEN);
    }
}
