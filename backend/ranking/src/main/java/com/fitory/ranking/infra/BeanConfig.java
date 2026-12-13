package com.fitory.ranking.infra;

import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class BeanConfig {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(1);
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(2);

    /** 마이크로초 단위로 자른 UTC 시계. DB(timestamptz)에 넣었다 꺼내도 값이 같다. */
    @Bean
    Clock clock() {
        return Clock.tick(Clock.systemUTC(), Duration.ofNanos(1_000));
    }

    @Bean
    RestClient memberClient(@Value("${fitory.member-url}") String baseUrl) {
        return internalClient(baseUrl);
    }

    @Bean
    RestClient productClient(@Value("${fitory.product-url}") String baseUrl) {
        return internalClient(baseUrl);
    }

    @Bean
    RestClient reviewClient(@Value("${fitory.review-url}") String baseUrl) {
        return internalClient(baseUrl);
    }

    /** 다른 서비스의 /internal/ 주소를 부른다. 연결 1초, 응답 2초 안에 끝나지 않으면 실패로 본다. */
    private static RestClient internalClient(String baseUrl) {
        HttpClient http = HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(READ_TIMEOUT);
        return RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }
}
