package com.fitory.product.support;

import com.fitory.product.infra.security.PublicKeySource;
import java.security.interfaces.RSAPublicKey;
import java.util.Optional;

/** member에 묻지 않고 TestKeys의 공개 키를 돌려준다. */
public class FakePublicKeySource implements PublicKeySource {

    @Override
    public Optional<RSAPublicKey> current() {
        return Optional.of(TestKeys.publicKey());
    }
}
