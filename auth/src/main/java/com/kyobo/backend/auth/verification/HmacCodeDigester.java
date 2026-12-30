package com.kyobo.backend.auth.verification;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class HmacCodeDigester {

	private static final String HMAC_SHA256 = "HmacSHA256";

	private final String secret;

	public HmacCodeDigester(@Value("${app.email-verification.hmac-secret:}") String secret) {
		this.secret = secret == null ? "" : secret;
	}

	public byte[] digest(String code) {
		if (!StringUtils.hasText(secret)) {
			throw new IllegalStateException("app.email-verification.hmac-secret is required");
		}
		try {
			Mac mac = Mac.getInstance(HMAC_SHA256);
			mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_SHA256));
			return mac.doFinal(code.getBytes(StandardCharsets.UTF_8));
		} catch (NoSuchAlgorithmException | InvalidKeyException e) {
			throw new IllegalStateException("HMAC-SHA256 digest failed", e);
		}
	}

	public boolean matches(String code, byte[] expected) {
		if (expected == null) {
			return false;
		}
		return MessageDigest.isEqual(digest(code), expected);
	}
}
