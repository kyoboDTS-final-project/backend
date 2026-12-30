package com.kyobo.backend.common.response;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class ApiExceptionHandler {

	@ExceptionHandler(ResponseStatusException.class)
	ResponseEntity<ApiFailure> handleResponseStatus(ResponseStatusException ex) {
		HttpStatus status = HttpStatus.valueOf(ex.getStatusCode().value());
		String message = ex.getReason() == null ? status.getReasonPhrase() : ex.getReason();
		return ResponseEntity.status(status).body(ApiFailure.of(status.name(), message));
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	ResponseEntity<ApiFailure> handleUnreadable(HttpMessageNotReadableException ex) {
		return ResponseEntity.badRequest().body(ApiFailure.of(HttpStatus.BAD_REQUEST.name(), "요청 본문이 올바르지 않습니다"));
	}

	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	ResponseEntity<ApiFailure> handleMediaType(HttpMediaTypeNotSupportedException ex) {
		return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
				.body(ApiFailure.of(HttpStatus.UNSUPPORTED_MEDIA_TYPE.name(), "지원하지 않는 Content-Type입니다"));
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<ApiFailure> handleValidation(MethodArgumentNotValidException ex) {
		String message = ex.getBindingResult().getFieldErrors().stream()
				.findFirst()
				.map(error -> error.getDefaultMessage())
				.orElse("요청 값이 올바르지 않습니다");
		return ResponseEntity.badRequest().body(ApiFailure.of(HttpStatus.BAD_REQUEST.name(), message));
	}

	@ExceptionHandler(IllegalArgumentException.class)
	ResponseEntity<ApiFailure> handleIllegalArgument(IllegalArgumentException ex) {
		return ResponseEntity.badRequest().body(ApiFailure.of(HttpStatus.BAD_REQUEST.name(), ex.getMessage()));
	}

	@ExceptionHandler(MissingServletRequestParameterException.class)
	ResponseEntity<ApiFailure> handleMissingParameter(MissingServletRequestParameterException ex) {
		return ResponseEntity.badRequest()
				.body(ApiFailure.of(HttpStatus.BAD_REQUEST.name(), "요청 값이 올바르지 않습니다"));
	}

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	ResponseEntity<ApiFailure> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
		return ResponseEntity.badRequest()
				.body(ApiFailure.of(HttpStatus.BAD_REQUEST.name(), "요청 값이 올바르지 않습니다"));
	}
}
