package com.kyobo.backend.auth.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.kyobo.backend.auth.account.AdminAccount;
import com.kyobo.backend.auth.account.AdminAccountRepository;
import com.kyobo.backend.auth.verification.EmailVerificationRepository;
import com.kyobo.backend.common.crypto.AesGcmCipher;
import com.kyobo.backend.auth.account.Admin;
import com.kyobo.backend.auth.account.AdminRepository;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.util.UriComponentsBuilder;

@SpringBootTest(properties = {"app.crypto.secret=test-secret", "spring.autoconfigure.exclude="
        + "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,"
        + "org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration,"
        + "org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration"})
class TokenFlowTest {

    private static final String EMAIL = "admin@test.com";
    private static final String PASSWORD = "test-password1!";
    private static final String REACT = "http://localhost:5173";
    private static final String CALLBACK = REACT + "/callback";

    private static final String VERIFIER = "dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk";
    private static final String CHALLENGE = "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM";
    private static final UUID ACCOUNT_ID = UUID.randomUUID();

    @Autowired
    WebApplicationContext context;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    AesGcmCipher cipher;

    @MockitoBean
    AdminAccountRepository repository;

    @MockitoBean
    AdminRepository adminRepository;

    @MockitoBean
    EmailVerificationRepository emailVerificationRepository;

    MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        // admin_accounts의 가짜 계정
        AdminAccount account = mock(AdminAccount.class);
        given(account.getAccountId()).willReturn(ACCOUNT_ID);
        given(account.getPassword()).willReturn(passwordEncoder.encode(PASSWORD));
        given(account.getEmailVerifiedAt()).willReturn(Instant.now());
        given(repository.findByEmail(cipher.encryptDeterministic(EMAIL))).willReturn(Optional.of(account));

        // [추가] admins의 가짜 관리자. 위 계정과 ACCOUNT_ID로 연결된다
        Admin admin = mock(Admin.class);
        given(admin.getAdminId()).willReturn(1L);
        given(adminRepository.findByAuthSubject(ACCOUNT_ID)).willReturn(Optional.of(admin));
    }

    @Test
    @DisplayName("로그인한 뒤 code로 Access Token과 ID Token을 받는다")
    void issueToken_success() throws Exception {
        MockHttpSession session = login();

        requestToken(requestCode(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.access_token").exists())
                .andExpect(jsonPath("$.id_token").exists());
    }

    @Test
    @DisplayName("Access Token에 admin_id와 역할이 들어 있고, sub는 account_id다")
    void accessToken_claims() throws Exception {

        String response = requestToken(requestCode(login())).andReturn().getResponse().getContentAsString();
        String accessToken = JsonPath.read(response, "$.access_token");

        JWTClaimsSet claims = SignedJWT.parse(accessToken).getJWTClaimsSet();
        assertThat(claims.getSubject()).isEqualTo(ACCOUNT_ID.toString());
        assertThat(claims.getLongClaim("admin_id")).isEqualTo(1L);
        assertThat(claims.getStringListClaim("roles")).containsExactly("ROLE_ADMIN");
    }

    @Test
    @DisplayName("이미 사용한 code로는 토큰을 받을 수 없다")
    void issueToken_usedCode() throws Exception {
        String code = requestCode(login());
        requestToken(code).andExpect(status().isOk());

        requestToken(code)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("invalid_grant"));
    }

    @Test
    @DisplayName("로그인 세션이 있으면 비밀번호 없이 토큰을 다시 받는다")
    void reissueToken_success() throws Exception {
        MockHttpSession session = login();
        requestToken(requestCode(session)).andExpect(status().isOk());

        requestToken(requestCode(session)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("React 주소에서 보낸 토큰 요청은 허용한다")
    void cors_allowed() throws Exception {
        mockMvc.perform(options("/oauth2/token")
                        .header("Origin", REACT)
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", REACT));
    }

    @Test
    @DisplayName("등록하지 않은 주소에서 보낸 토큰 요청은 막는다")
    void cors_denied() throws Exception {
        mockMvc.perform(options("/oauth2/token")
                        .header("Origin", "http://other.test")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("로그아웃하면 세션이 끝나고 React 주소로 돌아간다")
    void logout_success() throws Exception {
        MockHttpSession session = login();
        String response = requestToken(requestCode(session)).andReturn().getResponse().getContentAsString();
        String idToken = JsonPath.read(response, "$.id_token");

        mockMvc.perform(get("/connect/logout")
                        .session(session)
                        .queryParam("id_token_hint", idToken)
                        .queryParam("post_logout_redirect_uri", REACT))
                .andExpect(redirectedUrl(REACT));

        assertThat(session.isInvalid()).isTrue();
    }

    private MockHttpSession login() throws Exception {
        return (MockHttpSession) mockMvc.perform(formLogin().user(EMAIL).password(PASSWORD))
                .andReturn().getRequest().getSession();
    }

    private String requestCode(MockHttpSession session) throws Exception {
        String url = mockMvc.perform(get("/oauth2/authorize")
                        .session(session)
                        .queryParam("response_type", "code")
                        .queryParam("client_id", "web")
                        .queryParam("redirect_uri", CALLBACK)
                        .queryParam("scope", "openid")
                        .queryParam("code_challenge", CHALLENGE)
                        .queryParam("code_challenge_method", "S256"))
                .andReturn().getResponse().getRedirectedUrl();

        return UriComponentsBuilder.fromUriString(url).build().getQueryParams().getFirst("code");
    }

    private ResultActions requestToken(String code) throws Exception {
        return mockMvc.perform(post("/oauth2/token")
                .param("grant_type", "authorization_code")
                .param("client_id", "web")
                .param("redirect_uri", CALLBACK)
                .param("code_verifier", VERIFIER)
                .param("code", code));
    }
}