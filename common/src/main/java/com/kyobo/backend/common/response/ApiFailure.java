package com.kyobo.backend.common.response;

public record ApiFailure(boolean success, String code, String message) implements ApiResponse<Void> {

	public ApiFailure {
		if (success) {
			throw new IllegalArgumentException("success must be false");
		}
	}

	public static ApiFailure of(String code, String message) {
		return new ApiFailure(false, code, message);
	}
}
