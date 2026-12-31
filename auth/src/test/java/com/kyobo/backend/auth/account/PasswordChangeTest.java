package com.kyobo.backend.auth.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.web.context.WebApplicationContext;

import com.kyobo.backend.auth.verification.EmailVerificationRepository;

@SpringBootTest(properties = {"app.crypto.secret=test-secret", "spring.autoconfigure.exclude="
        + "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,"
        + "org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration,"
        + "org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration"})
class PasswordChangeTest {

    private static final UUID ACCOUNT_ID = UUID.randomUUID();
    private static final String CURRENT = "current-pass1!";
    private static final String NEW = "new-pass1!";
    private static final Instant BEFORE = Instant.parse("2026-01-01T00:00:00Z");

    @Autowired
    WebApplicationContext context;

    @Autowired
    PasswordEncoder passwordEncoder;

    @MockitoBean
    AdminAccountRepository accountRepository;

    @MockitoBean
    AdminRepository adminRepository;

    @MockitoBean
    EmailVerificationRepository emailVerificationRepository;

    @MockitoBean
    PlatformTransactionManager transactionManager;

    MockMvc mockMvc;
    AdminAccount account;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        account = new AdminAccount("encrypted-email", passwordEncoder.encode(CURRENT), BEFORE);
        given(accountRepository.findById(ACCOUNT_ID)).willReturn(Optional.of(account));
    }

    @Test
    @DisplayName("현재 비밀번호가 맞으면 새 비밀번호와 변경 시각을 저장한다")
    void change_success() throws Exception {
        mockMvc.perform(request(CURRENT, NEW).with(loginUser()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        assertThat(passwordEncoder.matches(NEW, account.getPassword())).isTrue();
        assertThat(account.getPasswordChangedAt()).isAfter(BEFORE);
    }

    @Test
    @DisplayName("현재 비밀번호가 틀리면 400")
    void change_wrongCurrentPassword() throws Exception {
        mockMvc.perform(request("wrong-pass1!", NEW).with(loginUser()).with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("현재 비밀번호가 일치하지 않습니다"));

        assertNotChanged();
    }

    @Test
    @DisplayName("새 비밀번호가 기존과 같으면 400")
    void change_samePassword() throws Exception {
        mockMvc.perform(request(CURRENT, CURRENT).with(loginUser()).with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("기존 비밀번호와 다른 비밀번호를 입력해 주세요"));

        assertNotChanged();
    }

    @Test
    @DisplayName("새 비밀번호가 규칙에 맞지 않으면 400")
    void change_weakPassword() throws Exception {
        mockMvc.perform(request(CURRENT, "password").with(loginUser()).with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("비밀번호는 영문, 숫자, 특수문자를 포함해야 합니다"));

        assertNotChanged();
    }

    @Test
    @DisplayName("로그인하지 않으면 401")
    void change_withoutLogin() throws Exception {
        mockMvc.perform(request(CURRENT, NEW).with(csrf()))
                .andExpect(status().isUnauthorized());

        assertNotChanged();
    }

    @Test
    @DisplayName("CSRF 토큰이 없으면 403")
    void change_withoutCsrf() throws Exception {
        mockMvc.perform(request(CURRENT, NEW).with(loginUser()))
                .andExpect(status().isForbidden());

        assertNotChanged();
    }

    private static RequestPostProcessor loginUser() {
        return user(ACCOUNT_ID.toString()).roles("ADMIN");
    }

    private static MockHttpServletRequestBuilder request(String currentPassword, String newPassword) {
        return patch("/password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"currentPassword":"%s","newPassword":"%s"}
                        """.formatted(currentPassword, newPassword));
    }

    private void assertNotChanged() {
        assertThat(passwordEncoder.matches(CURRENT, account.getPassword())).isTrue();
        assertThat(account.getPasswordChangedAt()).isEqualTo(BEFORE);
    }
}
