package com.kyobo.backend.auth.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import com.kyobo.backend.common.crypto.AesGcmCipher;
public class SignupServiceTest {

    private static final String EMAIL = "user@example.com";
    private static final SignupRequest REQUEST = new SignupRequest(
            " User@Example.com ", "password1!", "박형준");
    private final AdminAccountRepository accountRepository = mock(AdminAccountRepository.class);
    private final AdminRepository adminRepository = mock(AdminRepository.class);
    private final AesGcmCipher cipher = new AesGcmCipher("test-secret");
    private final PasswordEncoder passwordEncoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();
    private final SignupService service =
            new SignupService(accountRepository, adminRepository, cipher, passwordEncoder);


    @Test
    void signup_savesAccountAndAdmin() {
        UUID accountId = UUID.randomUUID();

        given(accountRepository.saveAndFlush(any())).willAnswer(call -> {
            AdminAccount account = call.getArgument(0);
            ReflectionTestUtils.setField(account, "accountId", accountId);
            return account;
        });

        service.signup(REQUEST, EMAIL);

        ArgumentCaptor<AdminAccount> accountCaptor = ArgumentCaptor.forClass(AdminAccount.class);
        ArgumentCaptor<Admin> adminCaptor = ArgumentCaptor.forClass(Admin.class);
        verify(accountRepository).saveAndFlush(accountCaptor.capture());
        verify(adminRepository).saveAndFlush(adminCaptor.capture());
        AdminAccount account = accountCaptor.getValue();
        Admin admin = adminCaptor.getValue();

        assertThat(cipher.decrypt(account.getEmail())).isEqualTo(EMAIL);
        assertThat(passwordEncoder.matches("password1!", account.getPassword())).isTrue();
        assertThat(account.getEmailVerifiedAt()).isNotNull();
        assertThat(admin.getAuthSubject()).isEqualTo(accountId);
        assertThat(admin.getEmail()).isEqualTo(account.getEmail());
        assertThat(cipher.decrypt(new String(admin.getName(),
                StandardCharsets.UTF_8))).isEqualTo("박형준");
    }
    @Test
    void signup_rejectsUnverifiedEmail() {
        assertStatus(null, HttpStatus.BAD_REQUEST);
        assertStatus("other@example.com", HttpStatus.BAD_REQUEST);
        verify(accountRepository, never()).saveAndFlush(any());
    }
    @Test
    void signup_rejectsDuplicateEmail() {
        given(accountRepository.findByEmail(cipher.encryptDeterministic(EMAIL)))
                .willReturn(Optional.of(mock(AdminAccount.class)));

        assertStatus(EMAIL, HttpStatus.CONFLICT);
        verify(accountRepository, never()).saveAndFlush(any());
    }

    @Test
    void signup_returnsConflictWhenSavedAtTheSameTime() {
        given(accountRepository.saveAndFlush(any())).willThrow(new DataIntegrityViolationException("duplicate"));

        assertStatus(EMAIL, HttpStatus.CONFLICT);
    }
    private void assertStatus(String verifiedEmail, HttpStatus expected) {
        assertThatThrownBy(() -> service.signup(REQUEST, verifiedEmail))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(expected));
    }
}