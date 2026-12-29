package com.kyobo.backend.auth.verification;

import jakarta.servlet.http.HttpSession;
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

    public static final String VERIFIED_EMAIL = "VERIFIED_EMAIL";

    private final EmailVerificationService emailVerificationService;

	@PostMapping("/send")
	public ApiSuccess<Void> send(@Valid @RequestBody SendEmailVerificationRequest request) {
		emailVerificationService.sendCode(request.email());
		return ApiSuccess.ok();
	}

	@PostMapping("/verify")
	public ApiSuccess<Void> verify(@Valid @RequestBody EmailVerificationRequest
                                               request, HttpSession session) {

        String email = emailVerificationService.verifyCode(request.email(), request.code());
        session.setAttribute(VERIFIED_EMAIL, email);
		return ApiSuccess.ok();
	}
}
