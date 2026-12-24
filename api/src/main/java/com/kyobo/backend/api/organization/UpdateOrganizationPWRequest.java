package com.kyobo.backend.api.organization;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateOrganizationPWRequest(
		@NotNull(message = "조직 아이디를 입력해주세요") Integer organizationId,
		@NotBlank(message = "비밀번호를 입력해주세요")
		@Size(min = 8, message = "비밀번호는 8자 이상이어야 합니다")
		@Pattern(
				regexp = "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?]).*$",
				message = "비밀번호는 영문, 숫자, 특수문자를 포함해야 합니다")
		String password) {
}
