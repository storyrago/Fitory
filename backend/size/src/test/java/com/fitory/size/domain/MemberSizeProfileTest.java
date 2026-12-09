package com.fitory.size.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class MemberSizeProfileTest {

    @Test
    void 주로_입는_핏이_없으면_레귤러로_본다() {
        MemberSizeProfile p = new MemberSizeProfile(3);
        p.change(SizeSystem.KR_TOP_LETTER, "L", null, null, null, Instant.now());

        assertThat(p.getUsualFit()).isNull();
        assertThat(p.effectiveUsualFit()).isEqualTo(Fit.REGULAR);

        p.change(SizeSystem.KR_TOP_LETTER, "L", null, null, Fit.SLIM, Instant.now());
        assertThat(p.effectiveUsualFit()).isEqualTo(Fit.SLIM);
    }
}
