package com.fitory.member.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @NotBlank(message = "현재 비밀번호를 입력해 주세요.") String currentPassword,
        @NotBlank(message = "이름을 입력해 주세요.") @Size(max = 50, message = "이름은 50자 이하여야 합니다.") String name,
        @NotBlank(message = "휴대폰 번호를 입력해 주세요.")
        @Pattern(regexp = "\\d{10,11}", message = "휴대폰 번호는 숫자 10~11자리여야 합니다.") String phone,
        String newPassword) {
}
