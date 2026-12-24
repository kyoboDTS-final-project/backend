package com.kyobo.backend.auth.config;

import com.kyobo.backend.auth.account.Admin;
import com.kyobo.backend.auth.account.AdminRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.core.OAuth2Token;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.server.authorization.token.JwtEncodingContext;
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenCustomizer;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AccessTokenCustomizer implements
        OAuth2TokenCustomizer<JwtEncodingContext> {

    private final AdminRepository adminRepository;

    @Override
    public void customize(JwtEncodingContext context) {

        if (!OAuth2TokenType.ACCESS_TOKEN.equals(context.getTokenType())) return;

        Authentication principal = context.getPrincipal();

        List<String> roles = principal.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority != null &&
                        authority.startsWith("ROLE_"))
                .toList();

        UUID accountId = UUID.fromString(principal.getName());
        Admin admin = adminRepository.findByAuthSubject(accountId)
                .orElseThrow(() -> new IllegalArgumentException("admins에 연결된 관리자가 없습니다."));

        context.getClaims()
                .claim("roles", roles)
                .claim("admin_id", admin.getAdminId());
    }
}

