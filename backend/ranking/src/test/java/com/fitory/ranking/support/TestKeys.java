package com.fitory.ranking.support;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

/** member 대신 토큰을 발급한다. size는 이 키 쌍의 공개 키로 서명을 확인한다(FakePublicKeySource). */
public final class TestKeys {

    private static final KeyPair KEYS = generate();

    private TestKeys() {}

    public static RSAPublicKey publicKey() {
        return (RSAPublicKey) KEYS.getPublic();
    }

    /** "access_token=토큰" 형태. 일반 회원(USER). 2시간 뒤 만료. */
    public static String cookieFor(long memberId) {
        return "access_token=" + token(memberId, "USER", Instant.now().plus(Duration.ofHours(2)));
    }

    /** 관리자(ADMIN) 토큰 쿠키. 2시간 뒤 만료. */
    public static String adminCookieFor(long memberId) {
        return "access_token=" + token(memberId, "ADMIN", Instant.now().plus(Duration.ofHours(2)));
    }

    public static String expiredCookieFor(long memberId) {
        return "access_token=" + token(memberId, Instant.now().minus(Duration.ofMinutes(1)));
    }

    public static String token(long memberId, Instant expiresAt) {
        return token(memberId, "USER", expiresAt);
    }

    /** role이 null이면 역할 클레임이 없는 토큰(1-B1에 발급된 것). */
    public static String token(long memberId, String role, Instant expiresAt) {
        return sign(memberId, role, expiresAt, (RSAPrivateKey) KEYS.getPrivate());
    }

    /** role이 null이면 역할 클레임을 넣지 않는다. */
    public static String sign(long memberId, String role, Instant expiresAt, RSAPrivateKey privateKey) {
        try {
            JWTClaimsSet.Builder builder = new JWTClaimsSet.Builder()
                    .subject(Long.toString(memberId))
                    .expirationTime(Date.from(expiresAt));
            if (role != null) {
                builder.claim("role", role);
            }
            JWTClaimsSet claims = builder.build();
            SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), claims);
            jwt.sign(new RSASSASigner(privateKey));
            return jwt.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException(e);
        }
    }

    public static KeyPair generate() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
