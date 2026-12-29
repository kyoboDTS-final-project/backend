package com.kyobo.backend.api.config;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kyobo.backend.common.config.CorsConfig;
import com.kyobo.backend.common.response.ApiSuccess;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;


@SpringBootTest(classes = {
        TokenSecurityConfig.class,
        TokenErrorHandler.class,
        CorsConfig.class,
        TokenSecurityTest.TestConfig.class,
        TokenSecurityTest.TestController.class
}, properties = "spring.autoconfigure.exclude="
        + "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,"
        + "org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration,"
        + "org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration,"
        + "org.mybatis.spring.boot.autoconfigure.MybatisAutoConfiguration")
class TokenSecurityTest {

    private static final String ISSUER = "http://localhost:9000";
    private static final String REACT = "http://localhost:5173";


    private static final RSAKey AUTH_KEY = createKey();

    private static final RSAKey OTHER_KEY = createKey();

    @Autowired
    WebApplicationContext context;

    MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    @DisplayName("올바른 토큰이면 통과하고 admin_id를 숫자로 꺼낼 수 있다")
    void validToken() throws Exception {
        String token = token(AUTH_KEY, ISSUER, List.of("ROLE_ADMIN"), Instant.now().plusSeconds(300));

        mockMvc.perform(get("/test/admin-id").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").value(1));
    }

    @Test
    @DisplayName("POST 요청도 CSRF 토큰 없이 통과한다")
    void validToken_post() throws Exception {
        String token = token(AUTH_KEY, ISSUER, List.of("ROLE_ADMIN"), Instant.now().plusSeconds(300));

        mockMvc.perform(post("/test/admin-id").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("토큰이 없으면 401을 공통 형식으로 응답한다")
    void noToken() throws Exception {
        mockMvc.perform(get("/test/admin-id"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists("WWW-Authenticate"))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.message").value("로그인이 필요합니다"));
    }

    @Test
    @DisplayName("만료된 토큰은 401이다")
    void expiredToken() throws Exception {

        String token = token(AUTH_KEY, ISSUER, List.of("ROLE_ADMIN"), Instant.now().minusSeconds(600));

        expectUnauthorized(token);
    }

    @Test
    @DisplayName("다른 키로 서명한 위조 토큰은 401이다")
    void forgedToken() throws Exception {
        String token = token(OTHER_KEY, ISSUER, List.of("ROLE_ADMIN"), Instant.now().plusSeconds(300));

        expectUnauthorized(token);
    }

    @Test
    @DisplayName("발급자가 다른 토큰은 401이다")
    void wrongIssuer() throws Exception {
        String token = token(AUTH_KEY, "http://other.test", List.of("ROLE_ADMIN"), Instant.now().plusSeconds(300));

        expectUnauthorized(token);
    }

    @Test
    @DisplayName("ROLE_ADMIN이 없으면 403을 공통 형식으로 응답한다")
    void noAdminRole() throws Exception {
        String token = token(AUTH_KEY, ISSUER, List.of(), Instant.now().plusSeconds(300));

        mockMvc.perform(get("/test/admin-id").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("FORBIDDEN"))
                .andExpect(jsonPath("$.message").value("접근 권한이 없습니다"));
    }

    @Test
    @DisplayName("React가 Authorization 헤더를 보낼 수 있도록 CORS 사전 요청을 허용한다")
    void corsPreflight() throws Exception {
        mockMvc.perform(options("/test/admin-id")
                        .header("Origin", REACT)
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", REACT));
    }

    private void expectUnauthorized(String token) throws Exception {
        mockMvc.perform(get("/test/admin-id").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    /** auth가 발급하는 것과 같은 모양의 토큰을 만든다. */
    private static String token(RSAKey key, String issuer, List<String> roles, Instant expiresAt) throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer(issuer)
                .subject(UUID.randomUUID().toString())
                .issueTime(Date.from(expiresAt.minusSeconds(300)))
                .expirationTime(Date.from(expiresAt))
                .claim("roles", roles)
                .claim("admin_id", 1L)
                .build();
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), claims);
        jwt.sign(new RSASSASigner(key));
        return jwt.serialize();
    }

    private static RSAKey createKey() {
        try {
            return new RSAKeyGenerator(2048).generate();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** auth 서버를 켜지 않아도 되도록, 테스트용 공개키로 검사하게 바꾼다. */
    @Configuration
    @EnableAutoConfiguration
    static class TestConfig {

        @Bean
        JwtDecoder jwtDecoder() throws Exception {
            NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(AUTH_KEY.toRSAPublicKey()).build();
            decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(ISSUER));
            return decoder;
        }
    }

    /** 테스트에서만 쓰는 API. 실제 서버에는 포함되지 않는다. */
    @RestController
    static class TestController {

        @GetMapping("/test/admin-id")
        ApiSuccess<Long> get(@AuthenticationPrincipal Jwt jwt) {
            return ApiSuccess.of(jwt.getClaim("admin_id"));
        }

        @PostMapping("/test/admin-id")
        ApiSuccess<Long> post(@AuthenticationPrincipal Jwt jwt) {
            return ApiSuccess.of(jwt.getClaim("admin_id"));
        }
    }
}