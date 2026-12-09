package com.fitory.member.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class AddressPolicyTest {

    private Address address(String label, boolean isDefault, String createdAt) {
        return new Address(1L, label, "수령인", "01012345678", "04524", "서울시", null,
                isDefault, Instant.parse(createdAt));
    }

    @Test
    void 첫_배송지는_기본_배송지가_된다() {
        assertThat(AddressPolicy.defaultForNew(0)).isTrue();
        assertThat(AddressPolicy.defaultForNew(1)).isFalse();
    }

    @Test
    void 기본_배송지를_삭제하면_남은_것_중_가장_최근_것이_기본이_된다() {
        Address deleted = address("집", true, "2026-01-01T00:00:00Z");
        List<Address> remaining = List.of(
                address("회사", false, "2026-01-02T00:00:00Z"),
                address("본가", false, "2026-01-03T00:00:00Z"));
        assertThat(AddressPolicy.successorAfterDelete(deleted, remaining)).map(Address::getLabel).contains("본가");
    }

    @Test
    void 기본이_아닌_배송지를_삭제하면_승격이_없다() {
        Address deleted = address("회사", false, "2026-01-02T00:00:00Z");
        List<Address> remaining = List.of(address("집", true, "2026-01-01T00:00:00Z"));
        assertThat(AddressPolicy.successorAfterDelete(deleted, remaining)).isEmpty();
    }

    @Test
    void 마지막_배송지를_삭제하면_승격이_없다() {
        assertThat(AddressPolicy.successorAfterDelete(address("집", true, "2026-01-01T00:00:00Z"), List.of())).isEmpty();
    }

    @Test
    void 배송지_내용을_바꿔도_기본_지정은_그대로다() {
        Address a = address("집", true, "2026-01-01T00:00:00Z");
        a.change("우리집", "김영희", "01099998888", "12345", "부산시", "202호");
        assertThat(a.getLabel()).isEqualTo("우리집");
        assertThat(a.getRecipient()).isEqualTo("김영희");
        assertThat(a.getAddress2()).isEqualTo("202호");
        assertThat(a.isDefaultAddress()).isTrue();
    }
}
