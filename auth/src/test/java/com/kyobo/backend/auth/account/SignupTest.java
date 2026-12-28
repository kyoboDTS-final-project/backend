package com.kyobo.backend.auth.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.web.context.WebApplicationContext;

import com.kyobo.backend.auth.verification.EmailVerificationController;
import com.kyobo.backend.auth.verification.EmailVerificationRepository;
import com.kyobo.backend.common.crypto.AesGcmCipher;

@SpringBootTest(properties = {"app.crypto.secret=test-secret", "spring.autoconfigure.exclude="
        + "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,"
        + "org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration,"
        + "org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration"})
class SignupTest {

    private static final String EMAIL = "user@example.com";

    private static final String VALID_BODY = """
            {"email":"user@example.com","password":"password1!","name":"박형준"}
            """;
    private static final String WEAK_PASSWORD_BODY = """
            {"email":"user@example.com","password":"password","name":"박형준"}
            """;

    @Autowired
    WebApplicationContext context;

    @Autowired
    AesGcmCipher cipher;

    @MockitoBean
    AdminAccountRepository accountRepository;

    @MockitoBean
    AdminRepository adminRepository;

    @MockitoBean
    EmailVerificationRepository emailVerificationRepository;

    @MockitoBean
    PlatformTransactionManager transactionManager;

    MockMvc mockMvc;
    MockHttpSession session;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        session = new MockHttpSession();
        session.setAttribute(EmailVerificationController.VERIFIED_EMAIL, EMAIL);

        given(accountRepository.saveAndFlush(any())).willAnswer(call -> call.getArgument(0));
    }

    @Test
    @DisplayName("인증한 이메일이면 로그인하지 않아도 가입하고, 세션의 인증 이메일을 지운다")
    void signup_success() throws Exception {
        mockMvc.perform(post("/signup").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        verify(accountRepository).saveAndFlush(any());
        verify(adminRepository).saveAndFlush(any());
        assertThat(verifiedEmail()).isNull();
    }

    @Test
    @DisplayName("이메일 인증을 하지 않으면 400")
    void signup_withoutVerification() throws Exception {
        mockMvc.perform(post("/signup").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        verify(accountRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("비밀번호 규칙에 맞지 않으면 400, 이메일 인증은 유지")
    void signup_weakPassword() throws Exception {
        mockMvc.perform(post("/signup").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(WEAK_PASSWORD_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("비밀번호는 영문, 숫자, 특수문자를 포함해야 합니다"));

        verify(accountRepository, never()).saveAndFlush(any());
        assertThat(verifiedEmail()).isEqualTo(EMAIL);
    }

    @Test
    @DisplayName("이미 가입된 이메일이면 409")
    void signup_duplicateEmail() throws Exception {
        AdminAccount existing = mock(AdminAccount.class);
        given(accountRepository.findByEmail(cipher.encryptDeterministic(EMAIL))).willReturn(Optional.of(existing));

        mockMvc.perform(post("/signup").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));

        verify(accountRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("CSRF 토큰이 없으면 403")
    void signup_withoutCsrf() throws Exception {
        mockMvc.perform(post("/signup").session(session)
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isForbidden());

        verify(accountRepository, never()).saveAndFlush(any());
    }

    private Object verifiedEmail() {
        return session.getAttribute(EmailVerificationController.VERIFIED_EMAIL);
    }
}