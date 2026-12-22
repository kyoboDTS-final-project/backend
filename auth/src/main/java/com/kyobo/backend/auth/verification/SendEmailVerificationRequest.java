package com.kyobo.backend.auth.verification;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record SendEmailVerificationRequest(
		@NotBlank @Email String email) {
}
