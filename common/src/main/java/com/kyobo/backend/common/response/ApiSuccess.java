package com.kyobo.backend.common.response;

public record ApiSuccess<T>(boolean success, T data) implements ApiResponse<T> {

	public ApiSuccess {
		if (!success) {
			throw new IllegalArgumentException("success must be true");
		}
	}

	public static <T> ApiSuccess<T> of(T data) {
		return new ApiSuccess<>(true, data);
	}

	public static ApiSuccess<Void> ok() {
		return of(null);
	}
}
