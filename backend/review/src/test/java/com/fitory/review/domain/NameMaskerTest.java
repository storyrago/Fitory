package com.fitory.review.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class NameMaskerTest {

    @Test
    void 두_글자는_뒤를_가린다() {
        assertThat(NameMasker.mask("김수")).isEqualTo("김*");
    }

    @Test
    void 세_글자는_가운데를_가린다() {
        assertThat(NameMasker.mask("김철수")).isEqualTo("김*수");
    }

    @Test
    void 네_글자_이상은_처음과_끝만_남긴다() {
        assertThat(NameMasker.mask("남궁민원")).isEqualTo("남**원");
        assertThat(NameMasker.mask("가나다라마")).isEqualTo("가***마");
    }

    @Test
    void 영문도_같은_규칙이다() {
        assertThat(NameMasker.mask("John")).isEqualTo("J**n");
        assertThat(NameMasker.mask("Al")).isEqualTo("A*");
    }

    @Test
    void 한_글자와_빈_이름은_별_하나다() {
        assertThat(NameMasker.mask("김")).isEqualTo("*");
        assertThat(NameMasker.mask("  ")).isEqualTo("*");
    }

    @Test
    void 앞뒤_공백은_빼고_센다() {
        assertThat(NameMasker.mask(" 김철수 ")).isEqualTo("김*수");
    }
}
