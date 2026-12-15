package com.fitory.product.infra.security;

import java.security.interfaces.RSAPublicKey;
import java.util.Optional;

/** 토큰 서명을 확인할 공개 키. member가 가지고 있다. 받지 못하면 빈 값. */
public interface PublicKeySource {

    Optional<RSAPublicKey> current();
}
