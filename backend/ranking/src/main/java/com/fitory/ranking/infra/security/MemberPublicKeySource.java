package com.fitory.ranking.infra.security;

import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * 처음 필요할 때 member의 /internal/auth/public-key에서 공개 키를 받아 기억한다.
 * member가 내려가 있어 받지 못하면 빈 값을 돌려주고, 다음 요청에서 다시 받는다.
 */
public class MemberPublicKeySource implements PublicKeySource {

    private static final Logger log = LoggerFactory.getLogger(MemberPublicKeySource.class);

    private final RestClient memberClient;
    private final AtomicReference<RSAPublicKey> cached = new AtomicReference<>();

    public MemberPublicKeySource(RestClient memberClient) {
        this.memberClient = memberClient;
    }

    @Override
    public Optional<RSAPublicKey> current() {
        RSAPublicKey key = cached.get();
        if (key != null) {
            return Optional.of(key);
        }
        try {
            String pem = memberClient.get().uri("/internal/auth/public-key").retrieve().body(String.class);
            cached.compareAndSet(null, parse(pem));
            return Optional.of(cached.get());
        } catch (RestClientException | IllegalArgumentException e) {
            log.warn("member에서 공개 키를 받지 못했습니다: {}", e.getMessage());
            return Optional.empty();
        }
    }

    static RSAPublicKey parse(String pem) {
        try {
            byte[] der = Base64.getMimeDecoder().decode(pem.replaceAll("-----[A-Z ]+-----", ""));
            return (RSAPublicKey) KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(der));
        } catch (GeneralSecurityException | NullPointerException e) {
            throw new IllegalArgumentException("공개 키 형식이 올바르지 않습니다", e);
        }
    }
}
