package com.kyobo.backend.api.config;

import com.kyobo.backend.common.response.ApiFailure;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
@RequiredArgsConstructor
public class TokenErrorHandler {

    private final JsonMapper jsonMapper;

    private final BearerTokenAuthenticationEntryPoint defaultUnauthorized =
            new BearerTokenAuthenticationEntryPoint();

    private final BearerTokenAccessDeniedHandler defaultForbidden =
            new BearerTokenAccessDeniedHandler();

    public void onUnauthenticated(HttpServletRequest request, HttpServletResponse response,
                                  AuthenticationException exception) throws IOException {
        defaultUnauthorized.commence(request, response, exception);
        writeBody(response, HttpStatus.UNAUTHORIZED, "로그인이 필요합니다");
    }
    public void onDenied(HttpServletRequest request, HttpServletResponse response, AccessDeniedException exception) throws
            IOException{
        defaultForbidden.handle(request, response, exception);
        writeBody(response, HttpStatus.FORBIDDEN, "접근 권한이 없습니다");
    }
    private void writeBody(HttpServletResponse response, HttpStatus status, String message) throws IOException {
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name()); // 한글 깨짐 방지
        response.getWriter().write(jsonMapper.writeValueAsString(ApiFailure.of(status.name(), message)));
    }
}
