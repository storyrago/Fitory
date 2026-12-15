package com.fitory.product.infra.security;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.security.interfaces.RSAPublicKey;
import java.text.ParseException;
import java.time.Clock;
import java.util.Date;
import java.util.Optional;

/** member가 발급한 RS256 토큰의 서명과 만료를 확인하고 회원 번호와 역할을 읽는다. 회원 상태는 확인하지 않는다. */
public class TokenVerifier {

    private final PublicKeySource keys;
    private final Clock clock;

    public TokenVerifier(PublicKeySource keys, Clock clock) {
        this.keys = keys;
        this.clock = clock;
    }

    /** 서명과 만료가 맞으면 회원 번호와 역할. 역할 클레임이 없는 토큰(1-B1에 발급된 것)은 USER로 본다. */
    public Optional<VerifiedToken> verify(String token) {
        Optional<RSAPublicKey> key = keys.current();
        if (key.isEmpty()) {
            return Optional.empty();
        }
        try {
            SignedJWT jwt = SignedJWT.parse(token);
            if (!JWSAlgorithm.RS256.equals(jwt.getHeader().getAlgorithm())
                    || !jwt.verify(new RSASSAVerifier(key.get()))) {
                return Optional.empty();
            }
            JWTClaimsSet claims = jwt.getJWTClaimsSet();
            Date expiresAt = claims.getExpirationTime();
            if (expiresAt == null || !expiresAt.toInstant().isAfter(clock.instant())) {
                return Optional.empty();
            }
            String role = claims.getStringClaim("role");
            return Optional.of(new VerifiedToken(Long.parseLong(claims.getSubject()), role == null ? "USER" : role));
        } catch (ParseException | JOSEException | NumberFormatException e) {
            return Optional.empty();
        }
    }
}
