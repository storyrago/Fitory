package com.fitory.order.domain;

/** 주문에 복사해 둘 배송지. member에서 받아 온다. */
public record ShippingAddress(String recipient, String phone, String zipcode, String address1, String address2) {
}
