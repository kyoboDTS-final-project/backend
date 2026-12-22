package com.kyobo.backend.auth.verification;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.server.ResponseStatusException;

class EmailVerificationControllerTest {

	private EmailVerificationService emailVerificationService;
	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		emailVerificationService = mock(EmailVerificationService.class);
		LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
		validator.afterPropertiesSet();
		mockMvc = MockMvcBuilders.standaloneSetup(new EmailVerificationController(emailVerificationService))
				.setValidator(validator)
				.build();
	}

	@Test
	void send_returnsNoContent() throws Exception {
		mockMvc.perform(post("/email-verifications")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"user@example.com\"}"))
				.andExpect(status().isNoContent());
		verify(emailVerificationService).sendCode("user@example.com");
	}

	@Test
	void send_rejectsMalformedEmail() throws Exception {
		mockMvc.perform(post("/email-verifications")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"not-an-email\"}"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void send_returnsTooManyRequestsWhenCodeStillValid() throws Exception {
		doThrow(new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "잠시 후 다시 요청해주세요."))
				.when(emailVerificationService)
				.sendCode("user@example.com");

		mockMvc.perform(post("/email-verifications")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"user@example.com\"}"))
				.andExpect(status().isTooManyRequests());
	}
}
