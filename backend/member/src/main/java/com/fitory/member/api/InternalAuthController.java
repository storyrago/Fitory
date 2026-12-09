package com.fitory.member.api;

import com.fitory.member.infra.security.JwtKeyStore;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** 다른 서비스가 토큰을 검증할 때 쓰는 공개 키. nginx가 /internal/ 주소를 외부에 전달하지 않는다. */
@Hidden
@RestController
public class InternalAuthController {

    private final JwtKeyStore keys;

    public InternalAuthController(JwtKeyStore keys) {
        this.keys = keys;
    }

    @GetMapping(value = "/internal/auth/public-key", produces = MediaType.TEXT_PLAIN_VALUE)
    String publicKey() {
        return keys.publicKeyPem();
    }
}
