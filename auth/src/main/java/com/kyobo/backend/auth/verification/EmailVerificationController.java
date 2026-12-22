package com.kyobo.backend.auth.verification;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kyobo.backend.common.response.ApiSuccess;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/email-verifications")
@RequiredArgsConstructor
public class EmailVerificationController {

	private final EmailVerificationService emailVerificationService;

	@PostMapping("/send")
	public ApiSuccess<Void> send(@Valid @RequestBody SendEmailVerificationRequest request) {
		emailVerificationService.sendCode(request.email());
		return ApiSuccess.ok();
	}

	@PostMapping("/verify")
	public ApiSuccess<Void> verify(@Valid @RequestBody EmailVerificationRequest request) {
		emailVerificationService.verifyCode(request.email(), request.code());
		return ApiSuccess.ok();
	}
}
