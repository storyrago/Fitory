package com.fitory.member.api;

import com.fitory.member.domain.Address;

/** 엔티티를 그대로 내보내지 않고 응답 형식으로 옮겨 담는다. */
public record AddressResponse(long id, String label, String recipient, String phone, String zipcode,
                              String address1, String address2, boolean defaultAddress) {

    static AddressResponse from(Address a) {
        return new AddressResponse(a.getId(), a.getLabel(), a.getRecipient(), a.getPhone(), a.getZipcode(),
                a.getAddress1(), a.getAddress2(), a.isDefaultAddress());
    }
}
