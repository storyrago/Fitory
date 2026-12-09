package com.fitory.member.infra.security;

import com.fitory.member.domain.MemberRole;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.text.ParseException;
import java.time.Clock;
import java.time.Duration;
import java.util.Date;
import java.util.OptionalLong;

/** RS256 JWT를 발급하고 검증한다. 토큰에는 회원 번호, 역할, 만료 시각만 담는다. */
public class TokenService {

    private final RSAPrivateKey privateKey;
    private final RSAPublicKey publicKey;
    private final Clock clock;
    private final Duration ttl;

    public TokenService(RSAPrivateKey privateKey, RSAPublicKey publicKey, Clock clock, Duration ttl) {
        this.privateKey = privateKey;
        this.publicKey = publicKey;
        this.clock = clock;
        this.ttl = ttl;
    }

    public Duration ttl() { return ttl; }

    public String issue(long memberId, MemberRole role) {
        try {
            JWTClaimsSet claims = new JWTClaimsSet.Builder()
                    .subject(Long.toString(memberId))
                    .claim("role", role.name())
                    .expirationTime(Date.from(clock.instant().plus(ttl)))
                    .build();
            SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), claims);
            jwt.sign(new RSASSASigner(privateKey));
            return jwt.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException(e);
        }
    }

    /** 서명이 맞고 만료되지 않았으면 회원 번호를 돌려준다. */
    public OptionalLong verify(String token) {
        try {
            SignedJWT jwt = SignedJWT.parse(token);
            if (!JWSAlgorithm.RS256.equals(jwt.getHeader().getAlgorithm())
                    || !jwt.verify(new RSASSAVerifier(publicKey))) {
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
