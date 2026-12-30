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
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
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
				.setCustomArgumentResolvers(jwtResolver(adminJwt(1L)))
				.build();
	}

	@Test
	void findAll_returnsOrganizationNamesWithoutPassword() throws Exception {
		when(organizationService.findAll(3L)).thenReturn(List.of(new CreateOrganizationResponse(7, "교보")));

		mockMvc.perform(get("/organizations"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data[0].organizationId").value(7))
				.andExpect(jsonPath("$.data[0].name").value("교보"))
				.andExpect(jsonPath("$.data[0].password").doesNotExist());
		verify(organizationService).findAll(3L);
	}

	@Test
	void create_returnsOrganizationId() throws Exception {
		Organization organization = new Organization("교보", "password1", Instant.now(), 1L);
		ReflectionTestUtils.setField(organization, "organizationId", 7L);
		when(organizationService.create("교보", "Password1!", 1L)).thenReturn(organization);

		mockMvc.perform(post("/organizations")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"교보\",\"password\":\"Password1!\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.organizationId").value(7))
				.andExpect(jsonPath("$.data.name").value("교보"));
		verify(organizationService).create("교보", "Password1!", 1L);
	}

	@Test
	void create_usesAdminIdFromToken() throws Exception {
		Organization organization = new Organization("교보", "password1", Instant.now(), 3L);
		ReflectionTestUtils.setField(organization, "organizationId", 7L);
		when(organizationService.create("교보", "Password1!", 3L)).thenReturn(organization);

		MockMvc tokenMvc = MockMvcBuilders.standaloneSetup(new OrganizationController(organizationService))
				.setControllerAdvice(new ApiExceptionHandler())
				.setCustomArgumentResolvers(jwtResolver(adminJwt(3L)))
				.build();

		tokenMvc.perform(post("/organizations")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"교보\",\"password\":\"Password1!\"}"))
				.andExpect(status().isOk());
		verify(organizationService).create("교보", "Password1!", 3L);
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
		when(organizationService.create("교보", "Password1!", 1L))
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

	private static Jwt adminJwt(long adminId) {
		Instant now = Instant.now();
		return Jwt.withTokenValue("test")
				.header("alg", "none")
				.subject("account")
				.claim("admin_id", adminId)
				.claim("roles", List.of("ROLE_ADMIN"))
				.issuedAt(now)
				.expiresAt(now.plusSeconds(300))
				.build();
	}

	private static HandlerMethodArgumentResolver jwtResolver(Jwt jwt) {
		return new HandlerMethodArgumentResolver() {
			@Override
			public boolean supportsParameter(MethodParameter parameter) {
				return Jwt.class.equals(parameter.getParameterType());
			}

			@Override
			public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
					NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
				return jwt;
			}
		};
	}

	private static Jwt adminJwt(long adminId) {
		Instant now = Instant.now();
		return Jwt.withTokenValue("test")
				.header("alg", "none")
				.subject("account")
				.claim("admin_id", adminId)
				.claim("roles", List.of("ROLE_ADMIN"))
				.issuedAt(now)
				.expiresAt(now.plusSeconds(300))
				.build();
	}

	private static HandlerMethodArgumentResolver jwtResolver(Jwt jwt) {
		return new HandlerMethodArgumentResolver() {
			@Override
			public boolean supportsParameter(MethodParameter parameter) {
				return Jwt.class.equals(parameter.getParameterType());
			}

			@Override
			public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
					NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
				return jwt;
			}
		};
	}
}
