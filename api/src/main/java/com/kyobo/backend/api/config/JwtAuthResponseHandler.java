package com.kyobo.backend.api.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Component;

import com.kyobo.backend.common.response.ApiFailure;
import com.kyobo.backend.common.response.ApiResponse;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class JwtAuthResponseHandler {

	private final JsonMapper jsonMapper;

	public void onUnauthenticated(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException exception) throws IOException {
		write(response, HttpStatus.UNAUTHORIZED, ApiFailure.of(HttpStatus.UNAUTHORIZED.name(), "로그인이 필요합니다"));
	}

	public void onDenied(HttpServletRequest request, HttpServletResponse response, AccessDeniedException exception)
			throws IOException {
		write(response, HttpStatus.FORBIDDEN, ApiFailure.of(HttpStatus.FORBIDDEN.name(), "관리자만 요청할 수 있습니다"));
	}

	private void write(HttpServletResponse response, HttpStatus status, ApiResponse<?> body) throws IOException {
		response.setStatus(status.value());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		response.getWriter().write(jsonMapper.writeValueAsString(body));
	}
}
