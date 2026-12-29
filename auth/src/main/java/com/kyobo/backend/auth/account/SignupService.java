package com.kyobo.backend.auth.account;

import com.kyobo.backend.common.crypto.AesGcmCipher;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class SignupService {
    private final AdminAccountRepository accountRepository;
    private final AdminRepository adminRepository;
    private final AesGcmCipher cipher;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public void signup(SignupRequest request, String verifiedEmail) {

        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (!email.equals(verifiedEmail)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "이메일 인증이 필요합니다.");
        }

        String encryptedEmail = cipher.encryptDeterministic(email);
        if (accountRepository.findByEmail(encryptedEmail).isPresent()) {
            throw duplicateEmail();
        }

        String passwordHash = passwordEncoder.encode(request.password());
        byte[] encryptedName =
                cipher.encrypt(request.name().trim()).getBytes(StandardCharsets.UTF_8);
        Instant now = Instant.now();

        try{
            AdminAccount account = accountRepository.saveAndFlush(
                    new AdminAccount(encryptedEmail, passwordHash, now));

            adminRepository.saveAndFlush(
                    new Admin(account.getAccountId(), encryptedEmail, encryptedName, now));
        }catch (DataIntegrityViolationException e){
            throw duplicateEmail();
        }
    }


    private ResponseStatusException duplicateEmail() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "이미 가입된 이메일입니다");
    }


}
