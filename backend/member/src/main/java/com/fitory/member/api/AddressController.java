package com.fitory.member.api;

import com.fitory.member.application.AddressService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "배송지", description = "로그인한 회원의 배송지. 남의 배송지 번호에는 404로 응답한다")
@SecurityRequirement(name = "cookieAuth")
@RestController
@RequestMapping("/api/members/me/addresses")
public class AddressController {

    private final AddressService addressService;

    public AddressController(AddressService addressService) {
        this.addressService = addressService;
    }

    @Operation(summary = "배송지 목록 (기본 배송지 먼저)")
    @GetMapping
    List<AddressResponse> list(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId) {
        return addressService.list(memberId).stream().map(AddressResponse::from).toList();
    }

    @Operation(summary = "배송지 추가 (첫 배송지는 자동으로 기본)")
    @PostMapping
    ResponseEntity<AddressResponse> add(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId, @Valid @RequestBody AddressRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(AddressResponse.from(addressService.add(memberId, req.toInput())));
    }

    @Operation(summary = "배송지 수정")
    @PutMapping("/{id}")
    AddressResponse update(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId, @PathVariable long id,
                           @Valid @RequestBody AddressRequest req) {
        return AddressResponse.from(addressService.update(memberId, id, req.toInput()));
    }

    @Operation(summary = "배송지 삭제 (기본 배송지를 지우면 가장 최근 것이 기본이 된다)")
    @DeleteMapping("/{id}")
    ResponseEntity<Void> delete(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId, @PathVariable long id) {
        addressService.delete(memberId, id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "기본 배송지로 지정")
    @PutMapping("/{id}/default")
    ResponseEntity<Void> makeDefault(@Parameter(hidden = true) @AuthenticationPrincipal Long memberId, @PathVariable long id) {
        addressService.makeDefault(memberId, id);
        return ResponseEntity.noContent().build();
    }
}
