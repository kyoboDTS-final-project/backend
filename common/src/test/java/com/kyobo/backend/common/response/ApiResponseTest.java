package com.kyobo.backend.common.response;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class ApiResponseTest {

	@Test
	void success_setsFlagAndData() {
		ApiSuccess<String> response = ApiSuccess.of("ok");
		assertThat(response.success()).isTrue();
		assertThat(response.data()).isEqualTo("ok");
	}

	@Test
	void failure_setsFlagCodeAndMessage() {
		ApiFailure response = ApiFailure.of("TOO_MANY_REQUESTS", "잠시 후 다시 요청해주세요.");
		assertThat(response.success()).isFalse();
		assertThat(response.code()).isEqualTo("TOO_MANY_REQUESTS");
		assertThat(response.message()).isEqualTo("잠시 후 다시 요청해주세요.");
	}

	@Test
	void success_rejectsFalseFlag() {
		assertThatThrownBy(() -> new ApiSuccess<>(false, "x"))
				.isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void failure_rejectsTrueFlag() {
		assertThatThrownBy(() -> new ApiFailure(true, "X", "x"))
				.isInstanceOf(IllegalArgumentException.class);
	}
}
