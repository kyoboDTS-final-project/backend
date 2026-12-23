package com.kyobo.backend.common.response;

public sealed interface ApiResponse<T> permits ApiSuccess, ApiFailure {

	boolean success();
}
