package com.fitory.member.infra.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.member.domain.MemberRole;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TokenServiceTest {

    @TempDir
    Path dir;

    private final Duration ttl = Duration.ofHours(2);
    private JwtKeyStore keys;

    @BeforeEach
    void setUp() {
        keys = new JwtKeyStore(dir.resolve("a"));
    }

    private TokenService service(JwtKeyStore k, Clock clock) {
        return new TokenService(k.privateKey(), k.publicKey(), clock, ttl);
    }

    @Test
    void 발급한_토큰을_검증하면_회원_번호가_나온다() {
        TokenService tokens = service(keys, Clock.systemUTC());
        assertThat(tokens.verify(tokens.issue(42, MemberRole.USER)).getAsLong()).isEqualTo(42);
    }

    @Test
    void 다른_키로_서명한_토큰은_거부한다() {
        TokenService other = service(new JwtKeyStore(dir.resolve("b")), Clock.systemUTC());
        assertThat(service(keys, Clock.systemUTC()).verify(other.issue(42, MemberRole.USER))).isEmpty();
    }

    @Test
    void 만료된_토큰은_거부한다() {
        Clock past = Clock.fixed(Instant.now().minus(Duration.ofHours(3)), ZoneOffset.UTC);
        String expired = service(keys, past).issue(42, MemberRole.USER);
        assertThat(service(keys, Clock.systemUTC()).verify(expired)).isEmpty();
    }

    @Test
    void 형식이_틀린_토큰은_거부한다() {
        assertThat(service(keys, Clock.systemUTC()).verify("not-a-token")).isEmpty();
    }
}
