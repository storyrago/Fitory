package com.fitory.member.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PasswordPolicyTest {

    @Test
    void 영문_숫자_특수문자를_포함한_8자_이상은_통과한다() {
        assertThat(PasswordPolicy.isValid("Test1234!")).isTrue();
        assertThat(PasswordPolicy.isValid("abcde1!x")).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Ab1!xyz", "abcdefgh!", "12345678!", "abcd1234", "        "})
    void 조건을_하나라도_어기면_통과하지_못한다(String raw) {
        assertThat(PasswordPolicy.isValid(raw)).isFalse();
    }

    @Test
    void 길이가_64자를_넘으면_통과하지_못한다() {
        assertThat(PasswordPolicy.isValid("a1!" + "x".repeat(61))).isTrue();
        assertThat(PasswordPolicy.isValid("a1!" + "x".repeat(62))).isFalse();
    }

    @Test
    void null은_통과하지_못한다() {
        assertThat(PasswordPolicy.isValid(null)).isFalse();
    }
}
