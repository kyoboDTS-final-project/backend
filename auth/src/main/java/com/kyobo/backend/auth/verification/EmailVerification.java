package com.kyobo.backend.auth.verification;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "email_verifications")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EmailVerification {

	@Id
	@Column(name = "email", nullable = false, length = 255)
	private String email;

	@Column(name = "code_digest", nullable = false, columnDefinition = "bytea")
	private byte[] codeDigest;

	@Column(name = "expires_at", nullable = false)
	private Instant expiresAt;

	public EmailVerification(String email, byte[] codeDigest, Instant expiresAt) {
		this.email = email;
		this.codeDigest = codeDigest;
		this.expiresAt = expiresAt;
	}
}
