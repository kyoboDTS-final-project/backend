package com.kyobo.backend.auth.account;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PasswordChangeRequest(
        @NotBlank(message = "현재 비밀번호를 입력해 주세요")
        String currentPassword,
        @NotBlank(message = "새 비밀번호를 입력해 주세요")
        @Size(min = 8, max = 16, message = "비밀번호는 8자리 이상 16자리 이하여야 합니다")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[^A-Za-z\\d])[\\x21-\\x7E]+$",
                message = "비밀번호는 영문, 숫자, 특수문자를 포함해야 합니다")
        String newPassword) {

}
