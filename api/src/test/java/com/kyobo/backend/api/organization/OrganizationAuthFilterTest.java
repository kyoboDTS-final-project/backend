package com.kyobo.backend.api.organization;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.kyobo.backend.api.examcategory.ExamCategoryRepository;
import com.kyobo.backend.api.subject.SubjectRepository;

@SpringBootTest(properties = "spring.autoconfigure.exclude="
		+ "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,"
		+ "org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration,"
		+ "org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration,"
		+ "org.mybatis.spring.boot.autoconfigure.MybatisAutoConfiguration")
class OrganizationAuthFilterTest {

	@Autowired
	WebApplicationContext context;

	@MockitoBean
	OrganizationRepository organizationRepository;

	@MockitoBean
	OrganizationAdminRepository organizationAdminRepository;

	@MockitoBean
	ExamCategoryRepository examCategoryRepository;

	@MockitoBean
	SubjectRepository subjectRepository;

	@MockitoBean
	JwtDecoder jwtDecoder;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.webAppContextSetup(context)
				.apply(springSecurity())
				.build();
	}

	@Test
	void create_withoutToken_returnsUnauthorizedJson() throws Exception {
		mockMvc.perform(post("/organizations")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"교보\",\"password\":\"Password1!\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.message").value("로그인이 필요합니다"));
	}
}
