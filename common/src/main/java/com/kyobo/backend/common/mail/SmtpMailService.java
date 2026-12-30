package com.kyobo.backend.common.mail;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class SmtpMailService {

	private final JavaMailSender mailSender;
	private final String from;

	public SmtpMailService(JavaMailSender mailSender, @Value("${spring.mail.username:}") String from) {
		this.mailSender = mailSender;
		this.from = from;
	}

	public void send(String to, String subject, String body) {
		send(new MailMessage(to, subject, body));
	}

	public void sendAsync(String to, String subject, String body, Runnable onFailure) {
		Thread.startVirtualThread(() -> {
			try {
				send(to, subject, body);
			} catch (RuntimeException e) {
				log.error("mail send failed to={}", to, e);
				if (onFailure != null) {
					onFailure.run();
				}
			}
		});
	}

	public void send(MailMessage mail) {
		if (mail == null) {
			throw new IllegalArgumentException("mail is required");
		}
		requireText(mail.to(), "to");
		requireText(mail.subject(), "subject");
		requireText(mail.body(), "body");
		if (!StringUtils.hasText(from)) {
			throw new IllegalStateException("spring.mail.username is required");
		}

		SimpleMailMessage message = new SimpleMailMessage();
		message.setFrom(from);
		message.setTo(mail.to());
		message.setSubject(mail.subject());
		message.setText(mail.body());
		mailSender.send(message);
		log.info("mail sent to={}", mail.to());
	}

	private static void requireText(String value, String field) {
		if (!StringUtils.hasText(value)) {
			throw new IllegalArgumentException(field + " is required");
		}
	}
}
