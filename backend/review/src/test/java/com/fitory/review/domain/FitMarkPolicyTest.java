package com.fitory.review.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class FitMarkPolicyTest {

    @Test
    void 없던_핏이_생기면_보낸다() {
        assertThat(FitMarkPolicy.shouldPublish(null, Fit.GOOD)).isTrue();
    }

    @Test
    void 같은_핏이면_보내지_않는다() {
        assertThat(FitMarkPolicy.shouldPublish(Fit.GOOD, Fit.GOOD)).isFalse();
    }

    @Test
    void 다른_핏으로_바뀌면_보낸다() {
        assertThat(FitMarkPolicy.shouldPublish(Fit.GOOD, Fit.TIGHT)).isTrue();
    }

    @Test
    void 핏을_비우면_보내지_않는다() {
        assertThat(FitMarkPolicy.shouldPublish(Fit.GOOD, null)).isFalse();
        assertThat(FitMarkPolicy.shouldPublish(null, null)).isFalse();
    }
}
