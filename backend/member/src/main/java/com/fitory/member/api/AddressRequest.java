package com.fitory.member.api;

import com.fitory.member.application.AddressInput;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AddressRequest(
        @NotBlank(message = "배송지명을 입력해 주세요.") @Size(max = 50, message = "배송지명은 50자 이하여야 합니다.") String label,
        @NotBlank(message = "수령인을 입력해 주세요.") @Size(max = 50, message = "수령인은 50자 이하여야 합니다.") String recipient,
        @NotBlank(message = "연락처를 입력해 주세요.")
        @Pattern(regexp = "\\d{10,11}", message = "연락처는 숫자 10~11자리여야 합니다.") String phone,
        @NotBlank(message = "우편번호를 입력해 주세요.") @Size(max = 10, message = "우편번호는 10자 이하여야 합니다.") String zipcode,
        @NotBlank(message = "주소를 입력해 주세요.") @Size(max = 200, message = "주소는 200자 이하여야 합니다.") String address1,
        @Size(max = 200, message = "상세주소는 200자 이하여야 합니다.") String address2) {

    AddressInput toInput() {
        String detail = address2 == null || address2.isBlank() ? null : address2;
        return new AddressInput(label, recipient, phone, zipcode, address1, detail);
    }
}
