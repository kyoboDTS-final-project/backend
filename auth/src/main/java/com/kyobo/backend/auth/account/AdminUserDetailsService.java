package com.kyobo.backend.auth.account;

import com.kyobo.backend.common.crypto.AesGcmCipher;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Locale;
@Service
@RequiredArgsConstructor
public class AdminUserDetailsService implements UserDetailsService {

    private final AdminAccountRepository repository;
    private final AesGcmCipher cipher;

    @Override
    public UserDetails loadUserByUsername(String email){

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        if (normalizedEmail.isEmpty()) {
            throw new UsernameNotFoundException("계정을 찾을 수 없습니다.");
        }
        String encryptedEmail = cipher.encryptDeterministic(normalizedEmail);

        AdminAccount account = repository.findByEmail(encryptedEmail)
                .orElseThrow(() -> new UsernameNotFoundException("계정을 찾을 수 없습니다."));

        return User.withUsername(account.getAccountId().toString())
                .password(account.getPassword())
                .disabled(account.getEmailVerifiedAt() ==null)
                .roles("ADMIN")
                .build();
    }

}
