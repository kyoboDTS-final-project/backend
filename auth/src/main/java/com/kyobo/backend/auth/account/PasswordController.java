package com.kyobo.backend.auth.account;


import com.kyobo.backend.common.response.ApiSuccess;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class PasswordController {

    private final PasswordService passwordService;

    @PatchMapping("/password")
    public ApiSuccess<Void> change(@Valid @RequestBody PasswordChangeRequest request, Authentication authentication){
        UUID accountId = UUID.fromString(authentication.getName());

        passwordService.change(accountId, request);
        return ApiSuccess.ok();
    }

}
