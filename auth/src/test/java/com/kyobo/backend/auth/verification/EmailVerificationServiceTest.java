package com.kyobo.backend.auth.verification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.kyobo.backend.common.crypto.AesGcmCipher;
import com.kyobo.backend.common.mail.SmtpMailService;

@ExtendWith(MockitoExtension.class)
class EmailVerificationServiceTest {

	@Mock
	private EmailVerificationRepository repository;
	@Mock
	private SmtpMailService mailService;

	private HmacCodeDigester digester;
	private AesGcmCipher cipher;
	private EmailVerificationService service;
	private String emailKey;

	@BeforeEach
	void setUp() {
		digester = new HmacCodeDigester("test-secret");
		cipher = new AesGcmCipher("test-secret");
		emailKey = cipher.encryptDeterministic("user@example.com");
		service = new EmailVerificationService(repository, mailService, digester, cipher);
	}

	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = {" ", "\t"})
	void sendCode_rejectsBlankEmail(String rawEmail) {
		assertThatThrownBy(() -> service.sendCode(rawEmail))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessage("email is required");
		verify(repository, never()).findById(any());
		verify(mailService, never()).sendAsync(any(), any(), any(), any());
	}

	@Test
	void sendCode_savesDigestAndSendsMail() {
		when(repository.findById(emailKey)).thenReturn(Optional.empty());

		service.sendCode("  User@Example.com ");

		ArgumentCaptor<EmailVerification> captor = ArgumentCaptor.forClass(EmailVerification.class);
		verify(repository).save(captor.capture());
		EmailVerification saved = captor.getValue();
		assertThat(saved.getEmail()).isEqualTo(emailKey);
		assertThat(saved.getEmail()).isNotEqualTo("user@example.com");
		assertThat(saved.getCodeDigest()).hasSize(32);
		assertThat(saved.getExpiresAt()).isAfter(Instant.now().plusSeconds(60));
		verify(mailService).sendAsync(eq("user@example.com"), eq("이메일 인증 코드"), any(), any());
	}

	@Test
	void sendCode_rejectsWhilePreviousCodeIsValid() {
		EmailVerification existing = new EmailVerification(
				emailKey,
				digester.digest("123456"),
				Instant.now().plusSeconds(120));
		when(repository.findById(emailKey)).thenReturn(Optional.of(existing));

		assertThatThrownBy(() -> service.sendCode("user@example.com"))
				.isInstanceOf(ResponseStatusException.class)
				.extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
				.isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
		verify(repository, never()).save(any());
		verify(mailService, never()).sendAsync(any(), any(), any(), any());
	}

	@Test
	void sendCode_overwritesExpiredCode() {
		EmailVerification expired = new EmailVerification(
				emailKey,
				digester.digest("000000"),
				Instant.now().minusSeconds(1));
		when(repository.findById(emailKey)).thenReturn(Optional.of(expired));

		service.sendCode("user@example.com");

		verify(repository).save(any(EmailVerification.class));
		verify(mailService).sendAsync(eq("user@example.com"), eq("이메일 인증 코드"), any(), any());
	}

	@Test
	void sendCode_deletesRowWhenMailFails() {
		when(repository.findById(emailKey)).thenReturn(Optional.empty());

		service.sendCode("user@example.com");

		ArgumentCaptor<Runnable> failureCaptor = ArgumentCaptor.forClass(Runnable.class);
		verify(mailService).sendAsync(eq("user@example.com"), eq("이메일 인증 코드"), any(), failureCaptor.capture());
		failureCaptor.getValue().run();
		verify(repository).deleteById(emailKey);
	}

	@Test
	void verifyCode_acceptsMatchingCodeAndDeletes() {
		EmailVerification stored = new EmailVerification(
				emailKey,
				digester.digest("123456"),
				Instant.now().plusSeconds(60));
		when(repository.findById(emailKey)).thenReturn(Optional.of(stored));

		service.verifyCode("user@example.com", "123456");

		verify(repository).delete(stored);
	}

	@Test
	void verifyCode_rejectsWrongCode() {
		EmailVerification stored = new EmailVerification(
				emailKey,
				digester.digest("123456"),
				Instant.now().plusSeconds(60));
		when(repository.findById(emailKey)).thenReturn(Optional.of(stored));

		assertThatThrownBy(() -> service.verifyCode("user@example.com", "000000"))
				.isInstanceOf(ResponseStatusException.class)
				.extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
				.isEqualTo(HttpStatus.BAD_REQUEST);
		verify(repository, never()).delete(any());
	}

	@Test
	void verifyCode_rejectsExpiredCode() {
		EmailVerification stored = new EmailVerification(
				emailKey,
				digester.digest("123456"),
				Instant.now().minusSeconds(1));
		when(repository.findById(emailKey)).thenReturn(Optional.of(stored));

		assertThatThrownBy(() -> service.verifyCode("user@example.com", "123456"))
				.isInstanceOf(ResponseStatusException.class);
		verify(repository).delete(stored);
	}
}
