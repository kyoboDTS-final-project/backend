package com.kyobo.backend.api.organization;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.server.ResponseStatusException;

import com.kyobo.backend.common.response.ApiExceptionHandler;

class OrganizationControllerTest {

	private OrganizationService organizationService;
	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		organizationService = mock(OrganizationService.class);
		LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
		validator.afterPropertiesSet();
		mockMvc = MockMvcBuilders.standaloneSetup(new OrganizationController(organizationService))
				.setControllerAdvice(new ApiExceptionHandler())
				.setValidator(validator)
				.build();
	}

	@Test
	void findAll_returnsOrganizationNamesWithoutPassword() throws Exception {
		when(organizationService.findAll(null)).thenReturn(List.of(new CreateOrganizationResponse(7, "교보")));

		mockMvc.perform(get("/organizations"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data[0].organizationId").value(7))
				.andExpect(jsonPath("$.data[0].name").value("교보"))
				.andExpect(jsonPath("$.data[0].password").doesNotExist());
		verify(organizationService).findAll(null);
	}

	@Test
	void create_returnsOrganizationId() throws Exception {
		Organization organization = new Organization("교보", "password1", Instant.now());
		ReflectionTestUtils.setField(organization, "organizationId", 7);
		when(organizationService.create("교보", "Password1!")).thenReturn(organization);

		mockMvc.perform(post("/organizations")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"교보\",\"password\":\"Password1!\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.organizationId").value(7))
				.andExpect(jsonPath("$.data.name").value("교보"));
		verify(organizationService).create("교보", "Password1!");
	}

	@Test
	void create_rejectsBlankName() throws Exception {
		mockMvc.perform(post("/organizations")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"\",\"password\":\"Password1!\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.message").value("조직명을 입력해주세요"));
	}

	@Test
	void create_rejectsPasswordWithoutCombination() throws Exception {
		mockMvc.perform(post("/organizations")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"교보\",\"password\":\"password1\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.message").value("비밀번호는 영문, 숫자, 특수문자를 포함해야 합니다"));
	}

	@Test
	void create_rejectsShortPassword() throws Exception {
		mockMvc.perform(post("/organizations")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"교보\",\"password\":\"Ab1!cd\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.message").value("비밀번호는 8자 이상이어야 합니다"));
	}

	@Test
	void create_returnsConflictWhenNameTaken() throws Exception {
		when(organizationService.create("교보", "Password1!"))
				.thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "이미 사용중인 조직명입니다"));

		mockMvc.perform(post("/organizations")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"교보\",\"password\":\"Password1!\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.code").value("CONFLICT"))
				.andExpect(jsonPath("$.message").value("이미 사용중인 조직명입니다"));
	}

	@Test
	void create_rejectsEmptyBody() throws Exception {
		mockMvc.perform(post("/organizations")
						.contentType(MediaType.APPLICATION_JSON))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.message").value("요청 본문이 올바르지 않습니다"));
	}
}
