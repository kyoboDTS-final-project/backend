package com.kyobo.backend.auth.verification;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.server.ResponseStatusException;

import com.kyobo.backend.common.response.ApiExceptionHandler;

class EmailVerificationControllerTest {

	private EmailVerificationService emailVerificationService;
	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		emailVerificationService = mock(EmailVerificationService.class);
		LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
		validator.afterPropertiesSet();
		mockMvc = MockMvcBuilders.standaloneSetup(new EmailVerificationController(emailVerificationService))
				.setControllerAdvice(new ApiExceptionHandler())
				.setValidator(validator)
				.build();
	}

	@Test
	void send_returnsSuccessBody() throws Exception {
		mockMvc.perform(post("/email-verifications/send")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"user@example.com\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true));
		verify(emailVerificationService).sendCode("user@example.com");
	}

	@Test
	void send_rejectsMalformedEmail() throws Exception {
		mockMvc.perform(post("/email-verifications/send")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"not-an-email\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.code").value("BAD_REQUEST"))
				.andExpect(jsonPath("$.message").value("올바른 이메일 형식이 아닙니다"));
	}

	@Test
	void send_returnsTooManyRequestsWhenCodeStillValid() throws Exception {
		doThrow(new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "잠시 후 다시 요청해주세요."))
				.when(emailVerificationService)
				.sendCode("user@example.com");

		mockMvc.perform(post("/email-verifications/send")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"user@example.com\"}"))
				.andExpect(status().isTooManyRequests())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));
	}

	@Test
	void send_rejectsEmptyBody() throws Exception {
		mockMvc.perform(post("/email-verifications/send")
						.contentType(MediaType.APPLICATION_JSON))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.code").value("BAD_REQUEST"))
				.andExpect(jsonPath("$.message").value("요청 본문이 올바르지 않습니다"));
	}

	@Test
	void verify_returnsSuccessBody() throws Exception {
		mockMvc.perform(post("/email-verifications/verify")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"user@example.com\",\"code\":\"123456\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true));
		verify(emailVerificationService).verifyCode("user@example.com", "123456");
	}

	@Test
	void verify_returnsBadRequestWhenCodeInvalid() throws Exception {
		doThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "인증 코드가 유효하지 않습니다"))
				.when(emailVerificationService)
				.verifyCode("user@example.com", "123456");

		mockMvc.perform(post("/email-verifications/verify")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"user@example.com\",\"code\":\"123456\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.code").value("BAD_REQUEST"));
	}

	@Test
	void verify_rejectsNonNumericCode() throws Exception {
		mockMvc.perform(post("/email-verifications/verify")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"user@example.com\",\"code\":\"12ab\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.message").value("인증 코드가 유효하지 않습니다"));
	}
    @Test
    void verify_savesNormalizedEmailInSession() throws Exception {
        given(emailVerificationService.verifyCode("User@Example.com", "123456"))
                .willReturn("user@example.com");

        mockMvc.perform(post("/email-verifications/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"User@Example.com\",\"code\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(request().sessionAttribute(EmailVerificationController.VERIFIED_EMAIL, "user@example.com"));
    }
    @Test
    void verify_doesNotSaveEmailWhenCodeInvalid() throws Exception {
        given(emailVerificationService.verifyCode("user@example.com", "000000"))
                .willThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "인증 코드가 유효하지 않습니다"));

        mockMvc.perform(post("/email-verifications/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"user@example.com\",\"code\":\"000000\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(request().sessionAttributeDoesNotExist(EmailVerificationController.VERIFIED_EMAIL));
    }
}
