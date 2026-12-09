package com.fitory.member.application;

public record AddressInput(String label, String recipient, String phone,
                           String zipcode, String address1, String address2) {
}
