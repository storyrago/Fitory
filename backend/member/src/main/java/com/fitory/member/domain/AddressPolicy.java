package com.fitory.member.domain;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class AddressPolicy {

    private AddressPolicy() {}

    /** 회원의 첫 배송지는 자동으로 기본 배송지가 된다. */
    public static boolean defaultForNew(long existingCount) {
        return existingCount == 0;
    }

    /** 기본 배송지를 삭제했으면 남은 것 중 가장 최근에 만든 것을 돌려준다. */
    public static Optional<Address> successorAfterDelete(Address deleted, List<Address> remaining) {
        if (!deleted.isDefaultAddress()) {
            return Optional.empty();
        }
        return remaining.stream().max(Comparator.comparing(Address::getCreatedAt));
    }
}
