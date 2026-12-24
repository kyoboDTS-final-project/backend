package com.kyobo.backend.auth.account;

import com.kyobo.backend.common.response.ApiSuccess;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CsrfController {

    @GetMapping("/csrf")
    public ApiSuccess<CsrfResponse> csrf(CsrfToken token) {
        return ApiSuccess.of(new CsrfResponse(token.getToken()));
    }

    public record CsrfResponse(String token) {
    }

}
