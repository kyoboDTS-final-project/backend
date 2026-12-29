package com.kyobo.backend.auth.verification;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import com.kyobo.backend.common.crypto.AesGcmCipher;
import com.kyobo.backend.common.mail.SmtpMailService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EmailVerificationService {

	private static final Duration CODE_TTL = Duration.ofMinutes(5);
	private static final SecureRandom RANDOM = new SecureRandom();

	private final EmailVerificationRepository repository;
	private final SmtpMailService mailService;
	private final HmacCodeDigester digester;
	private final AesGcmCipher cipher;

	public void sendCode(String rawEmail) {
		String email = normalize(rawEmail);
		String emailKey = cipher.encryptDeterministic(email);
		repository.findById(emailKey).ifPresent(existing -> {
			if (existing.getExpiresAt().isAfter(Instant.now())) {
				throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "잠시 후 다시 요청해주세요.");
			}
		});

		String code = generateRandomCode();
		repository.save(new EmailVerification(emailKey, digester.digest(code), Instant.now().plus(CODE_TTL)));

		// TODO: CloudWatch Logging
		mailService.sendAsync(
				email,
				"이메일 인증 코드",
				"인증 코드: " + code + "\n5분 안에 입력해주세요.",
				() -> repository.deleteById(emailKey));
	}

	public String verifyCode(String rawEmail, String code) {
        String email = normalize(rawEmail);
		String emailKey = cipher.encryptDeterministic(email);

		EmailVerification stored =
                repository.findById(emailKey).orElseThrow(this::invalidCode);
		if (!stored.getExpiresAt().isAfter(Instant.now())) {
			repository.delete(stored);
			throw invalidCode();
		}
		if (!digester.matches(code, stored.getCodeDigest())) {
			throw invalidCode();
		}
		repository.delete(stored);
        return email;
	}

	private static String generateRandomCode() {
		return String.format("%06d", RANDOM.nextInt(1_000_000));
	}

	private static String normalize(String rawEmail) {
		if (!StringUtils.hasText(rawEmail)) {
			throw new IllegalArgumentException("email is required");
		}
		return rawEmail.trim().toLowerCase(Locale.ROOT);
	}

	private ResponseStatusException invalidCode() {
		return new ResponseStatusException(HttpStatus.BAD_REQUEST, "인증 코드가 유효하지 않습니다");
	}
}
