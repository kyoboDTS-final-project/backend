package com.kyobo.backend.auth.verification;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/email-verifications")
@RequiredArgsConstructor
public class EmailVerificationController {

	private final EmailVerificationService emailVerificationService;

	@PostMapping
	public ResponseEntity<Void> send(@Valid @RequestBody SendEmailVerificationRequest request) {
		emailVerificationService.sendCode(request.email());
		return ResponseEntity.noContent().build();
	}
}
