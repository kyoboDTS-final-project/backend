package com.kyobo.backend.auth.account;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kyobo.backend.auth.verification.EmailVerificationRepository;
import com.kyobo.backend.common.crypto.AesGcmCipher;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest(properties = {"app.crypto.secret=test-secret", "spring.autoconfigure.exclude="
        + "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,"
        + "org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration,"
        + "org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration"})
class LoginTest {

    private static final String EMAIL = "admin@test.com";
    private static final String PASSWORD = "test-password1!";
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
                .apply(springSecurity())   // 보안 설정 테스트에 적용
                .build();
    }

    @Test
    @DisplayName("이메일과 비밀번호가 맞으면 로그인, 이름은 account_id")
    void login_success() throws Exception {
        givenAccount(Instant.now());

        mockMvc.perform(formLogin().user("email",EMAIL).password(PASSWORD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    @DisplayName("비밀번호가 틀리면 로그인에 실패")
    void login_wrongPassword() throws Exception {
        givenAccount(Instant.now());

        mockMvc.perform(formLogin().user("email",EMAIL).password("wrong"))
                .andExpect(unauthenticated())
                .andExpect(status().isUnauthorized());   // 401
    }

    @Test
    @DisplayName("이메일 인증 전이면 비밀번호가 맞아도 로그인에 실패")
    void login_emailNotVerified() throws Exception {
        givenAccount(null);   // 인증 시각이 없는 계정

        mockMvc.perform(formLogin().user("email",EMAIL).password(PASSWORD))
                .andExpect(unauthenticated())
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("없는 이메일이면 로그인에 실패")
    void login_unknownEmail() throws Exception {
        given(repository.findByEmail(cipher.encryptDeterministic("none@test.com"))).willReturn(Optional.empty());

        mockMvc.perform(formLogin().user("email","none@test.com").password(PASSWORD))
                .andExpect(unauthenticated())
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("대문자와 공백이 섞여도 같은 이메일로 로그인")
    void login_normalizesEmail() throws Exception {
        givenAccount(Instant.now());

        mockMvc.perform(formLogin().user("email"," Admin@Test.com ").password(PASSWORD))
                .andExpect(status().isOk())
                .andExpect(authenticated().withUsername(ACCOUNT_ID.toString()));
    }

    @Test
    @DisplayName("로그인하지 않아도 CSRF 토큰을 받을 수 있다")
    void csrf_withoutLogin() throws Exception {
        mockMvc.perform(get("/csrf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty());
    }

    @Test
    @DisplayName("CSRF 토큰 없이 로그인하면 비밀번호가 맞아도 실패")
    void login_withoutCsrf() throws Exception {
        givenAccount(Instant.now());


        mockMvc.perform(post("/login").param("email", EMAIL).param("password", PASSWORD))
                .andExpect(unauthenticated())
                .andExpect(status().isForbidden());
    }
    @Test
    @DisplayName("DB 오류로 로그인하지 못하면 비밀번호 오류가 아니라 서버 오류로 응답")
    void login_serverError() throws Exception {
        given(repository.findByEmail(cipher.encryptDeterministic(EMAIL)))
                .willThrow(new DataAccessResourceFailureException("db down"));

        mockMvc.perform(formLogin().user("email",EMAIL).password(PASSWORD))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.success").value(false));
    }


    private void givenAccount(Instant emailVerifiedAt) {
        AdminAccount account = mock(AdminAccount.class);
        given(account.getAccountId()).willReturn(ACCOUNT_ID);
        given(account.getPassword()).willReturn(passwordEncoder.encode(PASSWORD));
        given(account.getEmailVerifiedAt()).willReturn(emailVerifiedAt);
        given(repository.findByEmail(cipher.encryptDeterministic(EMAIL))).willReturn(Optional.of(account));
    }
}