package com.fitory.ranking.support;

import com.fitory.ranking.infra.security.PublicKeySource;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/** 다른 서비스와 닿는 경계를 가짜로 바꾼다. 실제 빈보다 먼저 쓰이도록 @Primary로 둔다. */
@TestConfiguration(proxyBeanMethods = false)
public class FakeBeans {

    @Bean
    @Primary
    PublicKeySource fakePublicKeySource() {
        return new FakePublicKeySource();
    }

    @Bean
    @Primary
    FakeProductClient fakeProductClient() {
        return new FakeProductClient();
    }

    @Bean
    @Primary
    FakeReviewClient fakeReviewClient() {
        return new FakeReviewClient();
    }
}
