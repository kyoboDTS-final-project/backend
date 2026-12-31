package com.kyobo.backend.auth.account;


import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PasswordService {
    private final PasswordEncoder passwordEncoder;
    private final AdminAccountRepository accountRepository;

    @Transactional
    public void change(UUID accountId, PasswordChangeRequest request) {
        AdminAccount account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "로그인이 필요합니다"));
        if (!passwordEncoder.matches(request.currentPassword(),  account.getPassword())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "현재 비밀번호가 일치하지 않습니다");
        }
        if (passwordEncoder.matches(request.newPassword(), account.getPassword())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "기존 비밀번호와 다른 비밀번호를 입력해 주세요");
        }

        account.changePassword(passwordEncoder.encode(request.newPassword()), Instant.now());
    }



}
