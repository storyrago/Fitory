package com.fitory.product.support;

import com.fitory.product.infra.security.PublicKeySource;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/** member에 묻지 않고 TestKeys의 공개 키로 토큰을 확인한다. */
@TestConfiguration(proxyBeanMethods = false)
public class FakeBeans {

    @Bean
    @Primary
    PublicKeySource fakePublicKeySource() {
        return new FakePublicKeySource();
    }
}
