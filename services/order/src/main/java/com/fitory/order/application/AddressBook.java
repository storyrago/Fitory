package com.fitory.order.application;

import com.fitory.order.domain.ShippingAddress;
import java.util.Optional;

/** member에 배송지를 묻는 경계. 탈퇴한 회원이면 member가 404를 주어 빈 값이 된다. */
public interface AddressBook {

    Optional<ShippingAddress> find(long memberId, long addressId);
}
