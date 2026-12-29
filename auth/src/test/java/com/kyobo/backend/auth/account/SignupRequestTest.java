package com.kyobo.backend.auth.account;

import static org.assertj.core.api.Assertions.assertThat;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

public class SignupRequestTest {

    private final Validator validator =
            Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void validRequest_passes() {
        SignupRequest request = new SignupRequest("user@example.com", "password1!", "박형준");
        assertThat(validator.validate(request)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "pass1!", "password!!", "password12", "12345678!", "password 1!", "비밀번호pass1!"})
    void invalidPassword_isRejected(String password) {
        assertThat(validator.validateValue(SignupRequest.class, "password", password)).isNotEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "user", "user@"})
    void invalidEmail_isRejected(String email) {
        assertThat(validator.validateValue(SignupRequest.class, "email", email)).isNotEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void blankName_isRejected(String name) {
        assertThat(validator.validateValue(SignupRequest.class, "name", name)).isNotEmpty();
    }
}
