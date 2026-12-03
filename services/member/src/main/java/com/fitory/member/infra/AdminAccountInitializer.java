package com.fitory.member.infra;

import com.fitory.member.application.MemberService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** 시작할 때 설정된 관리자 계정이 없으면 만든다. 비밀번호는 .env로만 넘기고 git에 넣지 않는다. */
@Component
public class AdminAccountInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminAccountInitializer.class);

    private final MemberService service;
    private final String email;
    private final String password;

    public AdminAccountInitializer(MemberService service,
                                   @Value("${fitory.admin.email}") String email,
                                   @Value("${fitory.admin.password}") String password) {
        this.service = service;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            return;
        }
        if (service.createAdminIfAbsent(email, password)) {
            log.info("관리자 계정을 만들었습니다: {}", email.trim());
        }
    }
}
