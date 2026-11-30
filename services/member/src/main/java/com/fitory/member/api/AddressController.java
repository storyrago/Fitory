package com.fitory.member.api;

import com.fitory.member.application.AddressService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 주소에 회원 번호를 받지 않는다. 필터가 토큰에서 꺼내 등록한 회원 번호를 쓴다. */
@RestController
@RequestMapping("/api/members/me/addresses")
public class AddressController {

    private final AddressService addressService;

    public AddressController(AddressService addressService) {
        this.addressService = addressService;
    }

    @GetMapping
    List<AddressResponse> list(@AuthenticationPrincipal Long memberId) {
        return addressService.list(memberId).stream().map(AddressResponse::from).toList();
    }

    @PostMapping
    ResponseEntity<AddressResponse> add(@AuthenticationPrincipal Long memberId, @Valid @RequestBody AddressRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(AddressResponse.from(addressService.add(memberId, req.toInput())));
    }

    @PutMapping("/{id}")
    AddressResponse update(@AuthenticationPrincipal Long memberId, @PathVariable long id,
                           @Valid @RequestBody AddressRequest req) {
        return AddressResponse.from(addressService.update(memberId, id, req.toInput()));
    }

    @DeleteMapping("/{id}")
    ResponseEntity<Void> delete(@AuthenticationPrincipal Long memberId, @PathVariable long id) {
        addressService.delete(memberId, id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/default")
    ResponseEntity<Void> makeDefault(@AuthenticationPrincipal Long memberId, @PathVariable long id) {
        addressService.makeDefault(memberId, id);
        return ResponseEntity.noContent().build();
    }
}
