package com.kyobo.backend.auth.account;

import com.kyobo.backend.auth.verification.EmailVerificationController;
import com.kyobo.backend.common.response.ApiSuccess;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class SignupController {
    private final SignupService signupService;

    @PostMapping("/signup")
    public ApiSuccess<Void> signup(@Valid @RequestBody SignupRequest request ,
                                   HttpSession session) {
        String verifiedEmail = (String)
                session.getAttribute(EmailVerificationController.VERIFIED_EMAIL);

        signupService.signup(request, verifiedEmail);

        session.removeAttribute(EmailVerificationController.VERIFIED_EMAIL);
        return ApiSuccess.ok();
    }

}
