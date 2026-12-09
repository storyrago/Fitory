package com.fitory.order.infra.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.order.support.FakePublicKeySource;
import com.fitory.order.support.TestKeys;
import java.security.interfaces.RSAPrivateKey;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class TokenVerifierTest {

    private final TokenVerifier verifier = new TokenVerifier(new FakePublicKeySource(), Clock.systemUTC());

    private static String inOneHour(long memberId) {
        return TestKeys.token(memberId, Instant.now().plus(Duration.ofHours(1)));
    }

    @Test
    void 서명과_만료가_맞으면_회원_번호와_역할을_돌려준다() {
        assertThat(verifier.verify(inOneHour(7))).hasValue(new VerifiedToken(7, "USER"));
        assertThat(verifier.verify(TestKeys.token(9, "ADMIN", Instant.now().plus(Duration.ofHours(1)))))
                .hasValue(new VerifiedToken(9, "ADMIN"));
    }

    @Test
    void 역할_클레임이_없는_토큰은_USER로_본다() {
        String noRole = TestKeys.token(7, null, Instant.now().plus(Duration.ofHours(1)));

        assertThat(verifier.verify(noRole)).hasValue(new VerifiedToken(7, "USER"));
    }

    @Test
    void 만료되었거나_다른_키로_서명했거나_형식이_틀리면_빈_값이다() {
        String expired = TestKeys.token(7, Instant.now().minus(Duration.ofMinutes(1)));
        String otherKey = TestKeys.sign(7, "USER", Instant.now().plus(Duration.ofHours(1)),
                (RSAPrivateKey) TestKeys.generate().getPrivate());

        assertThat(verifier.verify(expired)).isEmpty();
        assertThat(verifier.verify(otherKey)).isEmpty();
        assertThat(verifier.verify("not-a-token")).isEmpty();
    }

    @Test
    void 시계가_만료_시각을_지나면_빈_값이다() {
        Instant expiresAt = Instant.parse("2026-12-01T01:00:00Z");
        String token = TestKeys.token(7, expiresAt);
        Clock after = Clock.fixed(expiresAt.plusSeconds(1), ZoneOffset.UTC);

        assertThat(new TokenVerifier(new FakePublicKeySource(), after).verify(token)).isEmpty();
    }

    @Test
    void 공개_키를_받지_못했으면_빈_값이다() {
        TokenVerifier noKey = new TokenVerifier(Optional::empty, Clock.systemUTC());

        assertThat(noKey.verify(inOneHour(7))).isEmpty();
    }
}
