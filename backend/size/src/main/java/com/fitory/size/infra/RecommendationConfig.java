package com.fitory.size.infra;

import com.fitory.size.domain.recommend.RecommendationPolicy;
import com.fitory.size.domain.recommend.Recommender;
import com.fitory.size.domain.recommend.UsualSizeConverter;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 추천 계산은 순수 도메인 클래스라 스프링 표시를 붙이지 않고 여기서 빈으로 만든다. */
@Configuration
@EnableConfigurationProperties(RecommendationPolicy.class)
public class RecommendationConfig {

    @Bean
    Recommender recommender(RecommendationPolicy policy) {
        return new Recommender(policy);
    }

    @Bean
    UsualSizeConverter usualSizeConverter(SizeReferenceLookups lookups) {
        return new UsualSizeConverter(lookups, lookups);
    }
}
