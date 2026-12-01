package com.fitory.order.infra.security;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jwt.SignedJWT;
import java.security.interfaces.RSAPublicKey;
import java.text.ParseException;
import java.time.Clock;
import java.util.Date;
import java.util.Optional;
import java.util.OptionalLong;

/** member가 발급한 RS256 토큰의 서명과 만료만 확인한다. 회원 상태는 확인하지 않는다. */
public class TokenVerifier {

    private final PublicKeySource keys;
    private final Clock clock;

    public TokenVerifier(PublicKeySource keys, Clock clock) {
        this.keys = keys;
        this.clock = clock;
    }

    public OptionalLong verify(String token) {
        Optional<RSAPublicKey> key = keys.current();
        if (key.isEmpty()) {
            return OptionalLong.empty();
        }
        try {
            SignedJWT jwt = SignedJWT.parse(token);
            if (!JWSAlgorithm.RS256.equals(jwt.getHeader().getAlgorithm())
                    || !jwt.verify(new RSASSAVerifier(key.get()))) {
                return OptionalLong.empty();
            }
            Date expiresAt = jwt.getJWTClaimsSet().getExpirationTime();
            if (expiresAt == null || !expiresAt.toInstant().isAfter(clock.instant())) {
                return OptionalLong.empty();
            }
            return OptionalLong.of(Long.parseLong(jwt.getJWTClaimsSet().getSubject()));
        } catch (ParseException | JOSEException | NumberFormatException e) {
            return OptionalLong.empty();
        }
    }
}
