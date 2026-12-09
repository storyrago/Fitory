package com.fitory.payment.infra;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class PaymentPropertiesTest {

    private static final Duration ZERO = Duration.ZERO;
    private static final Duration ONE_SECOND = Duration.ofSeconds(1);

    @Test
    void 실패_확률은_0에서_1_사이여야_한다() {
        assertThatThrownBy(() -> new PaymentProperties(ZERO, ONE_SECOND, -0.1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PaymentProperties(ZERO, ONE_SECOND, 1.1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 최소_지연이_최대_지연보다_크면_안_된다() {
        assertThatThrownBy(() -> new PaymentProperties(Duration.ofSeconds(2), ONE_SECOND, 0.1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 지연은_음수일_수_없다() {
        assertThatThrownBy(() -> new PaymentProperties(Duration.ofSeconds(-1), ONE_SECOND, 0.1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PaymentProperties(Duration.ofSeconds(-2), Duration.ofSeconds(-1), 0.1))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
