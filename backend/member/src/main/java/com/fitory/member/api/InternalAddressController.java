package com.fitory.member.api;

import com.fitory.member.application.AddressService;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** order가 주문을 만들 때 배송지를 복사하려고 부른다. nginx가 /internal/ 주소를 외부에 전달하지 않는다. */
@Hidden
@RestController
public class InternalAddressController {

    private final AddressService addressService;

    public InternalAddressController(AddressService addressService) {
        this.addressService = addressService;
    }

    @GetMapping("/internal/members/{memberId}/addresses/{addressId}")
    AddressResponse find(@PathVariable long memberId, @PathVariable long addressId) {
        return AddressResponse.from(addressService.findForOrder(memberId, addressId));
    }
}
