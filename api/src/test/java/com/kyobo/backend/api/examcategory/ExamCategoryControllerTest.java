package com.kyobo.backend.api.examcategory;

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

class ExamCategoryControllerTest {

	private ExamCategoryService examCategoryService;
	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		examCategoryService = mock(ExamCategoryService.class);
		LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
		validator.afterPropertiesSet();
		mockMvc = MockMvcBuilders.standaloneSetup(new ExamCategoryController(examCategoryService))
				.setControllerAdvice(new ApiExceptionHandler())
				.setValidator(validator)
				.setCustomArgumentResolvers(jwtResolver(adminJwt(1L)))
				.build();
	}

	@Test
	void findAll_returnsCategoryWithSubjectCount() throws Exception {
		when(examCategoryService.findAll(3L, 1L))
				.thenReturn(List.of(new ExamCategoryListItem(7L, "정보처리기사", 5L)));

		mockMvc.perform(get("/exam-categories").param("orgId", "3"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data[0].id").value(7))
				.andExpect(jsonPath("$.data[0].name").value("정보처리기사"))
				.andExpect(jsonPath("$.data[0].subjectCount").value(5));
	}

	@Test
	void findAll_returnsEmptyArrayWhenNoCategoriesExist() throws Exception {
		when(examCategoryService.findAll(3L, 1L)).thenReturn(List.of());

		mockMvc.perform(get("/exam-categories").param("orgId", "3"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data").isEmpty());
	}

	@Test
	void findAll_rejectsMissingInvalidAndZeroOrgId() throws Exception {
		mockMvc.perform(get("/exam-categories"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("BAD_REQUEST"));
		for (String orgId : List.of("abc", "0")) {
			mockMvc.perform(get("/exam-categories").param("orgId", orgId))
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.code").value("BAD_REQUEST"));
		}
		verifyNoInteractions(examCategoryService);
	}

	@Test
	void create_returnsCreatedIdAndName() throws Exception {
		when(examCategoryService.create(3L, "정보처리기사", 1L)).thenReturn(category(7L, "정보처리기사"));

		create("{\"orgId\":3,\"name\":\"정보처리기사\"}")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.id").value(7))
				.andExpect(jsonPath("$.data.name").value("정보처리기사"));
		verify(examCategoryService).create(3L, "정보처리기사", 1L);
	}

	@Test
	void create_stripsName() throws Exception {
		when(examCategoryService.create(3L, "정보처리기사", 1L)).thenReturn(category(7L, "정보처리기사"));

		create("{\"orgId\":3,\"name\":\"  정보처리기사  \"}")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.name").value("정보처리기사"));
		verify(examCategoryService).create(3L, "정보처리기사", 1L);
	}

	@Test
	void create_acceptsNameOf100Characters() throws Exception {
		String name = "가".repeat(100);
		when(examCategoryService.create(3L, name, 1L)).thenReturn(category(7L, name));

		create("{\"orgId\":3,\"name\":\"" + name + "\"}")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.name").value(name));
	}

	@Test
	void create_rejectsNameOf101Characters() throws Exception {
		expectBadRequest(create("{\"orgId\":3,\"name\":\"" + "가".repeat(101) + "\"}"),
				"시험 분류명은 100자 이하여야 합니다.");
	}

	@Test
	void create_rejectsMissingName() throws Exception {
		expectBadRequest(create("{\"orgId\":3}"), "시험 분류명을 입력해 주세요.");
	}

	@Test
	void create_rejectsBlankName() throws Exception {
		expectBadRequest(create("{\"orgId\":3,\"name\":\"   \"}"), "시험 분류명을 입력해 주세요.");
	}

	@Test
	void create_rejectsMissingOrgId() throws Exception {
		expectBadRequest(create("{\"name\":\"정보처리기사\"}"), "조직 번호를 입력해 주세요.");
	}

	@Test
	void rename_returnsIdAndNewName() throws Exception {
		when(examCategoryService.rename(3L, 7L, "새 이름", 1L)).thenReturn(category(7L, "새 이름"));

		mockMvc.perform(patch("/exam-categories")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"orgId\":3,\"id\":7,\"name\":\"새 이름\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.id").value(7))
				.andExpect(jsonPath("$.data.name").value("새 이름"));
		verify(examCategoryService).rename(3L, 7L, "새 이름", 1L);
	}

	@Test
	void delete_returnsNullData() throws Exception {
		mockMvc.perform(delete("/exam-categories").param("orgId", "3").param("id", "7"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data").value(nullValue()));
		verify(examCategoryService).delete(3L, 7L, 1L);
	}

	@Test
	void create_returnsForbiddenWhenAdminNotInOrg() throws Exception {
		when(examCategoryService.create(3L, "정보처리기사", 1L))
				.thenThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "이 조직에 대한 권한이 없습니다"));

		create("{\"orgId\":3,\"name\":\"정보처리기사\"}")
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.code").value("FORBIDDEN"))
				.andExpect(jsonPath("$.message").value("이 조직에 대한 권한이 없습니다"));
	}

	@Test
	void delete_returnsNotFoundWhenAlreadyDeleted() throws Exception {
		doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "시험 분류를 찾을 수 없습니다."))
				.when(examCategoryService).delete(3L, 7L, 1L);

		mockMvc.perform(delete("/exam-categories").param("orgId", "3").param("id", "7"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.code").value("NOT_FOUND"))
				.andExpect(jsonPath("$.message").value("시험 분류를 찾을 수 없습니다."));
	}

	@Test
	void delete_returnsBadRequestWhenIdMissing() throws Exception {
		mockMvc.perform(delete("/exam-categories").param("orgId", "3"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.code").value("BAD_REQUEST"))
				.andExpect(jsonPath("$.message").value("요청 값이 올바르지 않습니다"));
		verifyNoInteractions(examCategoryService);
	}

	@Test
	void delete_returnsBadRequestWhenOrgIdMissing() throws Exception {
		mockMvc.perform(delete("/exam-categories").param("id", "7"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.code").value("BAD_REQUEST"))
				.andExpect(jsonPath("$.message").value("요청 값이 올바르지 않습니다"));
		verifyNoInteractions(examCategoryService);
	}

	@Test
	void delete_returnsBadRequestWhenIdIsNotANumber() throws Exception {
		mockMvc.perform(delete("/exam-categories").param("orgId", "1").param("id", "abc"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.code").value("BAD_REQUEST"))
				.andExpect(jsonPath("$.message").value("요청 값이 올바르지 않습니다"));
		verifyNoInteractions(examCategoryService);
	}

	private ResultActions create(String body) throws Exception {
		return mockMvc.perform(post("/exam-categories")
				.contentType(MediaType.APPLICATION_JSON)
				.content(body));
	}

	private void expectBadRequest(ResultActions result, String message) throws Exception {
		result.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.code").value("BAD_REQUEST"))
				.andExpect(jsonPath("$.message").value(message));
		verifyNoInteractions(examCategoryService);
	}

	private static ExamCategory category(Long id, String name) {
		ExamCategory category = new ExamCategory(3L, name);
		ReflectionTestUtils.setField(category, "id", id);
		return category;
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
