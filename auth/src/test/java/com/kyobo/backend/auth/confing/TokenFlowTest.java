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

// DB 없이 서버 설정을 불러온다
@SpringBootTest(properties = "spring.autoconfigure.exclude="
        + "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,"
        + "org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration,"
        + "org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration")
class TokenFlowTest {

    private static final String EMAIL = "admin@test.com";
    private static final String PASSWORD = "test-password";
    private static final String REACT = "http://localhost:5173";
    private static final String CALLBACK = REACT + "/callback";

    // PKCE 연습용 값. 두 값은 서로 짝이 맞는다
    private static final String VERIFIER = "dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk";
    private static final String CHALLENGE = "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM";

    @Autowired
    WebApplicationContext context;

    @Autowired
    PasswordEncoder passwordEncoder;

    @MockitoBean
    AdminAccountRepository repository; // DB 대신 쓸 가짜 레포지토리

    MockMvc mockMvc; // 브라우저 대신 요청을 보내는 도구

    @BeforeEach // 각 테스트 전에 도구와 가짜 계정을 준비한다
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        AdminAccount account = mock(AdminAccount.class);
        given(account.getAccountId()).willReturn(UUID.randomUUID());
        given(account.getPassword()).willReturn(passwordEncoder.encode(PASSWORD));
        given(account.getEmailVerifiedAt()).willReturn(Instant.now());
        given(repository.findByEmail(EMAIL)).willReturn(Optional.of(account));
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
    @DisplayName("이미 사용한 code로는 토큰을 받을 수 없다")
    void issueToken_usedCode() throws Exception {
        String code = requestCode(login());
        requestToken(code).andExpect(status().isOk()); // 첫 번째는 성공한다

        requestToken(code)                             // 같은 code를 다시 쓴다
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("invalid_grant"));
    }

    @Test
    @DisplayName("로그인 세션이 있으면 비밀번호 없이 토큰을 다시 받는다")
    void reissueToken_success() throws Exception {
        MockHttpSession session = login();
        requestToken(requestCode(session)).andExpect(status().isOk()); // 처음 받는다

        requestToken(requestCode(session)).andExpect(status().isOk()); // 같은 세션으로 다시 받는다
    }

    @Test
    @DisplayName("React 주소에서 보낸 토큰 요청은 허용한다")
    void cors_allowed() throws Exception {
        // 브라우저가 실제 요청 전에 "보내도 돼?"라고 물어보는 요청이다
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
        String idToken = JsonPath.read(response, "$.id_token"); // 응답에서 ID Token만 꺼낸다

        mockMvc.perform(get("/connect/logout")
                        .session(session)
                        .queryParam("id_token_hint", idToken)             // 누가 로그아웃하는지 알려 준다
                        .queryParam("post_logout_redirect_uri", REACT))   // 돌아갈 주소
                .andExpect(redirectedUrl(REACT));

        assertThat(session.isInvalid()).isTrue(); // 로그인 세션이 사라졌는지 확인한다
    }

    // 로그인하고, 로그인 기록이 담긴 세션을 돌려준다
    private MockHttpSession login() throws Exception {
        return (MockHttpSession) mockMvc.perform(formLogin().user(EMAIL).password(PASSWORD))
                .andReturn().getRequest().getSession();
    }

    // 로그인된 세션으로 code를 받는다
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

        // http://localhost:5173/callback?code=... 에서 code 값만 꺼낸다
        return UriComponentsBuilder.fromUriString(url).build().getQueryParams().getFirst("code");
    }

    // code를 보내 토큰을 요청한다
    private ResultActions requestToken(String code) throws Exception {
        return mockMvc.perform(post("/oauth2/token")
                .param("grant_type", "authorization_code")
                .param("client_id", "web")
                .param("redirect_uri", CALLBACK)
                .param("code_verifier", VERIFIER)
                .param("code", code));
    }
}