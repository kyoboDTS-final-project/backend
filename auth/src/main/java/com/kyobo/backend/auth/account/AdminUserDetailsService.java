package com.kyobo.backend.auth.account;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AdminUserDetailsService implements UserDetailsService {

    private final AdminAccountRepository repository;

    @Override
    public UserDetails loadUserByUsername(String email){
        AdminAccount account = repository.findByEmail(email)
                .orElseThrow(()->new UsernameNotFoundException("계정을 찾을 수 없습니다."));
        return User.withUsername(account.getAccountId().toString())
                .password(account.getPassword())
                .disabled(account.getEmailVerifiedAt() ==null)
                .roles("ADMIN")
                .build();
    }

}
