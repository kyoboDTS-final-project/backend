package com.kyobo.backend.common.crypto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AesGcmCipherTest {

	private AesGcmCipher cipher;

	@BeforeEach
	void setUp() {
		cipher = new AesGcmCipher("test-secret");
	}

	@Test
	void encrypt_thenDecrypt_returnsOriginal() {
		String token = cipher.encrypt("user@example.com");
		assertThat(token).isNotEqualTo("user@example.com");
		assertThat(cipher.decrypt(token)).isEqualTo("user@example.com");
	}

	@Test
	void encrypt_usesFreshNonce() {
		assertThat(cipher.encrypt("same")).isNotEqualTo(cipher.encrypt("same"));
	}

	@Test
	void encryptDeterministic_isStableForLookup() {
		String first = cipher.encryptDeterministic("user@example.com");
		assertThat(cipher.encryptDeterministic("user@example.com")).isEqualTo(first);
		assertThat(cipher.decrypt(first)).isEqualTo("user@example.com");
		assertThat(cipher.encryptDeterministic("other@example.com")).isNotEqualTo(first);
	}
}
