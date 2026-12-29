package com.kyobo.backend.auth.config;

import com.kyobo.backend.common.response.ApiSuccess;
import com.kyobo.backend.common.response.ApiResponse;
import com.kyobo.backend.common.response.ApiFailure;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;


@Slf4j
@Component
@RequiredArgsConstructor
public class LoginResponseHandler {
    private final JsonMapper jsonMapper;

    public void onSuccess(HttpServletRequest request, HttpServletResponse response,
                          Authentication authentication) throws IOException {
        write(response,HttpStatus.OK, ApiSuccess.ok());
    }

    public void onFailure(HttpServletRequest request, HttpServletResponse response,
                          AuthenticationException exception) throws IOException {
        if (exception instanceof AuthenticationServiceException) {
            log.error("로그인 처리 중 서버 오류", exception);
            fail(response, HttpStatus.INTERNAL_SERVER_ERROR, "잠시 후 다시 시도해 주세요");
            return;
        }
        fail(response, HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 일치하지 않습니다");
    }

    public void onUnauthenticated(HttpServletRequest request, HttpServletResponse response,
                                  AuthenticationException exception) throws IOException {
        fail(response, HttpStatus.UNAUTHORIZED, "로그인이 필요합니다");
    }
    public void onDenied(HttpServletRequest request, HttpServletResponse response,
                         AccessDeniedException exception) throws IOException {
        fail(response, HttpStatus.FORBIDDEN, "허용되지 않은 요청입니다");
    }

    private void fail(HttpServletResponse response, HttpStatus status, String message) throws IOException {
        write(response, status, ApiFailure.of(status.name(), message));
    }


    private void write(HttpServletResponse response, HttpStatus status, ApiResponse<?> body) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());

        response.getWriter().write(jsonMapper.writeValueAsString(body));
    }
}
