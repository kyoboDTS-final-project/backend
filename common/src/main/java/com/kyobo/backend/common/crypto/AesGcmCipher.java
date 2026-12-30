package com.kyobo.backend.common.crypto;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class AesGcmCipher {

	private static final String AES_GCM = "AES/GCM/NoPadding";
	private static final int GCM_TAG_BITS = 128;
	private static final int NONCE_BYTES = 12;

	private final String secret;
	private final byte[] aesKey;
	private final SecureRandom random = new SecureRandom();

	public AesGcmCipher(@Value("${app.crypto.secret:}") String secret) {
		this.secret = secret == null ? "" : secret;
		this.aesKey = sha256(this.secret);
	}

	public String encrypt(String plaintext) {
		requireSecret();
		requireText(plaintext, "plaintext");
		byte[] nonce = new byte[NONCE_BYTES];
		random.nextBytes(nonce);
		return pack(nonce, doFinal(Cipher.ENCRYPT_MODE, nonce, plaintext.getBytes(StandardCharsets.UTF_8)));
	}

	public String encryptDeterministic(String plaintext) {
		requireSecret();
		requireText(plaintext, "plaintext");
		byte[] nonce = Arrays.copyOf(hmac(plaintext), NONCE_BYTES);
		return pack(nonce, doFinal(Cipher.ENCRYPT_MODE, nonce, plaintext.getBytes(StandardCharsets.UTF_8)));
	}

	public String decrypt(String token) {
		requireSecret();
		requireText(token, "token");
		byte[] packed = Base64.getUrlDecoder().decode(token);
		if (packed.length <= NONCE_BYTES) {
			throw new IllegalArgumentException("token is invalid");
		}
		byte[] nonce = Arrays.copyOfRange(packed, 0, NONCE_BYTES);
		byte[] cipherText = Arrays.copyOfRange(packed, NONCE_BYTES, packed.length);
		return new String(doFinal(Cipher.DECRYPT_MODE, nonce, cipherText), StandardCharsets.UTF_8);
	}

	private byte[] doFinal(int mode, byte[] nonce, byte[] input) {
		try {
			Cipher cipher = Cipher.getInstance(AES_GCM);
			cipher.init(mode, new SecretKeySpec(aesKey, "AES"), new GCMParameterSpec(GCM_TAG_BITS, nonce));
			return cipher.doFinal(input);
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("AES-GCM failed", e);
		}
	}

	private static String pack(byte[] nonce, byte[] cipherText) {
		byte[] packed = new byte[nonce.length + cipherText.length];
		System.arraycopy(nonce, 0, packed, 0, nonce.length);
		System.arraycopy(cipherText, 0, packed, nonce.length, cipherText.length);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(packed);
	}

	private byte[] hmac(String plaintext) {
		try {
			Mac mac = Mac.getInstance("HmacSHA256");
			mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
			return mac.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("HMAC-SHA256 failed", e);
		}
	}

	private static byte[] sha256(String secret) {
		try {
			return MessageDigest.getInstance("SHA-256").digest(secret.getBytes(StandardCharsets.UTF_8));
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("SHA-256 not available", e);
		}
	}

	private void requireSecret() {
		if (!StringUtils.hasText(secret)) {
			throw new IllegalStateException("app.crypto.secret is required");
		}
	}

	private static void requireText(String value, String field) {
		if (!StringUtils.hasText(value)) {
			throw new IllegalArgumentException(field + " is required");
		}
	}
}
