package com.fitory.member.infra.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JwtKeyStoreTest {

    @Test
    void 처음에는_키를_만들어_저장하고_다음부터는_저장된_키를_쓴다(@TempDir Path dir) {
        JwtKeyStore first = new JwtKeyStore(dir);
        JwtKeyStore second = new JwtKeyStore(dir);

        assertThat(dir.resolve("private.pem")).exists();
        assertThat(dir.resolve("public.pem")).exists();
        assertThat(second.publicKey()).isEqualTo(first.publicKey());
        assertThat(second.privateKey()).isEqualTo(first.privateKey());
        assertThat(first.publicKeyPem()).startsWith("-----BEGIN PUBLIC KEY-----");
    }
}
