package com.kyobo.backend.common.mail;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

class SmtpMailServiceTest {

	private JavaMailSender mailSender;
	private SmtpMailService smtpMailService;

	@BeforeEach
	void setUp() {
		mailSender = mock(JavaMailSender.class);
		smtpMailService = new SmtpMailService(mailSender, "sender@gmail.com");
	}

	@Test
	void send_fillsFromToSubjectAndBody() {
		smtpMailService.send("user@example.com", "인증 코드", "123456");

		ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
		verify(mailSender).send(captor.capture());
		SimpleMailMessage sent = captor.getValue();
		assertThat(sent.getFrom()).isEqualTo("sender@gmail.com");
		assertThat(sent.getTo()).containsExactly("user@example.com");
		assertThat(sent.getSubject()).isEqualTo("인증 코드");
		assertThat(sent.getText()).isEqualTo("123456");
	}

	@Test
	void send_rejectsBlankTo() {
		assertThatThrownBy(() -> smtpMailService.send(" ", "제목", "본문"))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("to");
	}

	@Test
	void send_requiresMailUsername() {
		SmtpMailService unconfigured = new SmtpMailService(mailSender, "");
		assertThatThrownBy(() -> unconfigured.send("user@example.com", "제목", "본문"))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("spring.mail.username");
	}
}
