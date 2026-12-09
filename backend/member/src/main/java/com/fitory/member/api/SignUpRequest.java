package com.fitory.member.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SignUpRequest(
        @NotBlank(message = "이메일을 입력해 주세요.") @Email(message = "이메일 형식이 올바르지 않습니다.")
        @Size(max = 255, message = "이메일이 너무 깁니다.") String email,
        @NotBlank(message = "비밀번호를 입력해 주세요.") String password,
        @NotBlank(message = "이름을 입력해 주세요.") @Size(max = 50, message = "이름은 50자 이하여야 합니다.") String name,
        @NotBlank(message = "휴대폰 번호를 입력해 주세요.")
        @Pattern(regexp = "\\d{10,11}", message = "휴대폰 번호는 숫자 10~11자리여야 합니다.") String phone,
        boolean termsAgreed) {
}
