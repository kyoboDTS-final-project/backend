package com.kyobo.backend.api.subject;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kyobo.backend.common.response.ApiExceptionHandler;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.server.ResponseStatusException;

class SubjectControllerTest {

	private SubjectService subjectService;
	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		subjectService = mock(SubjectService.class);
		LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
		validator.afterPropertiesSet();
		mockMvc = MockMvcBuilders.standaloneSetup(new SubjectController(subjectService))
				.setControllerAdvice(new ApiExceptionHandler())
				.setValidator(validator)
				.setCustomArgumentResolvers(jwtResolver(adminJwt(1L)))
				.build();
	}

	@Test
	void findAll_returnsSubjectWithDisplayOrder() throws Exception {
		when(subjectService.findAll(7L, 1L)).thenReturn(List.of(subject(11L, "데이터베이스")));

		mockMvc.perform(get("/subjects").param("examCategoryId", "7"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data[0].id").value(11))
				.andExpect(jsonPath("$.data[0].name").value("데이터베이스"))
				.andExpect(jsonPath("$.data[0].displayOrder").value(2));
	}

	@Test
	void findAll_returnsEmptyArrayWhenNoSubjectsExist() throws Exception {
		when(subjectService.findAll(7L, 1L)).thenReturn(List.of());

		mockMvc.perform(get("/subjects").param("examCategoryId", "7"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data").isEmpty());
	}

	@Test
	void findAll_rejectsMissingInvalidAndNegativeCategoryId() throws Exception {
		mockMvc.perform(get("/subjects"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("BAD_REQUEST"));
		for (String examCategoryId : List.of("abc", "-1")) {
			mockMvc.perform(get("/subjects").param("examCategoryId", examCategoryId))
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.code").value("BAD_REQUEST"));
		}
		verifyNoInteractions(subjectService);
	}

	@Test
	void create_returnsCreatedIdNameAndDisplayOrder() throws Exception {
		when(subjectService.create(3L, 7L, "데이터베이스", (short) 2, 1L)).thenReturn(subject(11L, "데이터베이스"));

		create("{\"orgId\":3,\"examCategoryId\":7,\"name\":\"데이터베이스\",\"displayOrder\":2}")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.id").value(11))
				.andExpect(jsonPath("$.data.name").value("데이터베이스"))
				.andExpect(jsonPath("$.data.displayOrder").value(2));
		verify(subjectService).create(3L, 7L, "데이터베이스", (short) 2, 1L);
	}

	@Test
	void create_stripsName() throws Exception {
		when(subjectService.create(3L, 7L, "데이터베이스", (short) 2, 1L)).thenReturn(subject(11L, "데이터베이스"));

		create("{\"orgId\":3,\"examCategoryId\":7,\"name\":\"  데이터베이스  \",\"displayOrder\":2}")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.name").value("데이터베이스"));
		verify(subjectService).create(3L, 7L, "데이터베이스", (short) 2, 1L);
	}

	@Test
	void create_acceptsNameOf100Characters() throws Exception {
		String name = "가".repeat(100);
		when(subjectService.create(3L, 7L, name, (short) 2, 1L)).thenReturn(subject(11L, name));

		create("{\"orgId\":3,\"examCategoryId\":7,\"name\":\"" + name + "\",\"displayOrder\":2}")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.name").value(name));
	}

	@Test
	void create_rejectsNameOf101Characters() throws Exception {
		expectBadRequest(create("{\"orgId\":3,\"examCategoryId\":7,\"name\":\"" + "가".repeat(101)
				+ "\",\"displayOrder\":2}"), "과목명은 100자 이하여야 합니다.");
	}

	@Test
	void create_rejectsMissingName() throws Exception {
		expectBadRequest(create("{\"orgId\":3,\"examCategoryId\":7,\"displayOrder\":2}"),
				"과목명을 입력해 주세요.");
	}

	@Test
	void create_rejectsMissingDisplayOrder() throws Exception {
		expectBadRequest(create("{\"orgId\":3,\"examCategoryId\":7,\"name\":\"데이터베이스\"}"),
				"표시 순서를 입력해 주세요.");
	}

	@Test
	void create_rejectsNegativeDisplayOrder() throws Exception {
		expectBadRequest(create("{\"orgId\":3,\"examCategoryId\":7,\"name\":\"데이터베이스\",\"displayOrder\":-5}"),
				"표시 순서는 0 이상이어야 합니다.");
	}

	@Test
	void create_rejectsMissingOrgId() throws Exception {
		expectBadRequest(create("{\"examCategoryId\":7,\"name\":\"데이터베이스\",\"displayOrder\":2}"),
				"조직 번호를 입력해 주세요.");
	}

	@Test
	void create_rejectsMissingExamCategoryId() throws Exception {
		expectBadRequest(create("{\"orgId\":3,\"name\":\"데이터베이스\",\"displayOrder\":2}"),
				"시험 분류 번호를 입력해 주세요.");
	}

	@Test
	void rename_returnsIdAndNewName() throws Exception {
		when(subjectService.rename(3L, 11L, "새 이름", 1L)).thenReturn(subject(11L, "새 이름"));

		mockMvc.perform(patch("/subjects")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"orgId\":3,\"id\":11,\"name\":\"새 이름\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.id").value(11))
				.andExpect(jsonPath("$.data.name").value("새 이름"));
		verify(subjectService).rename(3L, 11L, "새 이름", 1L);
	}

	@Test
	void delete_returnsNullData() throws Exception {
		mockMvc.perform(delete("/subjects").param("orgId", "3").param("id", "11"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data").value(nullValue()));
		verify(subjectService).delete(3L, 11L, 1L);
	}

	@Test
	void create_returnsForbiddenWhenAdminNotInOrg() throws Exception {
		when(subjectService.create(3L, 7L, "데이터베이스", (short) 2, 1L))
				.thenThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "이 조직에 대한 권한이 없습니다"));

		create("{\"orgId\":3,\"examCategoryId\":7,\"name\":\"데이터베이스\",\"displayOrder\":2}")
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.code").value("FORBIDDEN"))
				.andExpect(jsonPath("$.message").value("이 조직에 대한 권한이 없습니다"));
	}

	@Test
	void delete_returnsNotFoundWhenAlreadyDeleted() throws Exception {
		doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "세부 과목을 찾을 수 없습니다."))
				.when(subjectService).delete(3L, 11L, 1L);

		mockMvc.perform(delete("/subjects").param("orgId", "3").param("id", "11"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.code").value("NOT_FOUND"))
				.andExpect(jsonPath("$.message").value("세부 과목을 찾을 수 없습니다."));
	}

	@Test
	void delete_returnsBadRequestWhenIdMissing() throws Exception {
		mockMvc.perform(delete("/subjects").param("orgId", "3"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.code").value("BAD_REQUEST"))
				.andExpect(jsonPath("$.message").value("요청 값이 올바르지 않습니다"));
		verifyNoInteractions(subjectService);
	}

	@Test
	void delete_returnsBadRequestWhenOrgIdMissing() throws Exception {
		mockMvc.perform(delete("/subjects").param("id", "11"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.code").value("BAD_REQUEST"))
				.andExpect(jsonPath("$.message").value("요청 값이 올바르지 않습니다"));
		verifyNoInteractions(subjectService);
	}

	@Test
	void delete_returnsBadRequestWhenIdIsNotANumber() throws Exception {
		mockMvc.perform(delete("/subjects").param("orgId", "3").param("id", "abc"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.code").value("BAD_REQUEST"))
				.andExpect(jsonPath("$.message").value("요청 값이 올바르지 않습니다"));
		verifyNoInteractions(subjectService);
	}

	private ResultActions create(String body) throws Exception {
		return mockMvc.perform(post("/subjects")
				.contentType(MediaType.APPLICATION_JSON)
				.content(body));
	}

	private void expectBadRequest(ResultActions result, String message) throws Exception {
		result.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.code").value("BAD_REQUEST"))
				.andExpect(jsonPath("$.message").value(message));
		verifyNoInteractions(subjectService);
	}

	private static Subject subject(Long id, String name) {
		Subject subject = new Subject(7L, name, (short) 2);
		ReflectionTestUtils.setField(subject, "id", id);
		return subject;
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
