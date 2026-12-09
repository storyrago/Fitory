package com.fitory.size.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.size.domain.recommend.RecommendationPolicy;
import com.fitory.size.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class RecommendationPolicyBindingTest extends IntegrationTest {

    @Autowired
    private RecommendationPolicy policy;

    @Test
    void application_yml의_값이_README_계산_방식의_기본값과_같다() {
        assertThat(policy).isEqualTo(RecommendationPolicy.defaults());
        assertThat(policy.itemPositionClampSteps()).isEqualTo(1.0);
    }
}
