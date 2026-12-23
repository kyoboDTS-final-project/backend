package com.kyobo.backend.auth.account;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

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
    EmailVerificationRepository emailVerificationRepository;

    MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    @DisplayName("이메일과 비밀번호가 맞으면 로그인, 이름은 account_id")
    void login_success() throws Exception {
        givenAccount(Instant.now());

        mockMvc.perform(formLogin().user(EMAIL).password(PASSWORD))
                .andExpect(authenticated().withUsername(ACCOUNT_ID.toString()));
    }

    @Test
    @DisplayName("비밀번호가 틀리면 로그인에 실패")
    void login_wrongPassword() throws Exception {
        givenAccount(Instant.now());

        mockMvc.perform(formLogin().user(EMAIL).password("wrong"))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    @DisplayName("이메일 인증 전이면 비밀번호가 맞아도 로그인에 실패")
    void login_emailNotVerified() throws Exception {
        givenAccount(null);

        mockMvc.perform(formLogin().user(EMAIL).password(PASSWORD))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    @DisplayName("없는 이메일이면 로그인에 실패")
    void login_unknownEmail() throws Exception {
        given(repository.findByEmail(cipher.encryptDeterministic("none@test.com"))).willReturn(Optional.empty());

        mockMvc.perform(formLogin().user("none@test.com").password(PASSWORD))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    @DisplayName("대문자와 공백이 섞여도 같은 이메일로 로그인")
    void login_normalizesEmail() throws Exception {
        givenAccount(Instant.now());

        mockMvc.perform(formLogin().user(" Admin@Test.com ").password(PASSWORD))
                .andExpect(authenticated().withUsername(ACCOUNT_ID.toString()));
    }

    private void givenAccount(Instant emailVerifiedAt) {
        AdminAccount account = mock(AdminAccount.class);
        given(account.getAccountId()).willReturn(ACCOUNT_ID);
        given(account.getPassword()).willReturn(passwordEncoder.encode(PASSWORD));
        given(account.getEmailVerifiedAt()).willReturn(emailVerifiedAt);
        given(repository.findByEmail(cipher.encryptDeterministic(EMAIL))).willReturn(Optional.of(account));
    }
}