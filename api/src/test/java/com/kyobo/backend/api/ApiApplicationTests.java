package com.kyobo.backend.api;

import com.kyobo.backend.api.examcategory.ExamCategoryRepository;
import com.kyobo.backend.api.organization.OrganizationAdminRepository;
import com.kyobo.backend.api.subject.SubjectRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(properties = "spring.autoconfigure.exclude="
		+ "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,"
		+ "org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration,"
		+ "org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration,"
		+ "org.mybatis.spring.boot.autoconfigure.MybatisAutoConfiguration")
class ApiApplicationTests {

	@MockitoBean
	private ExamCategoryRepository examCategoryRepository;

	@MockitoBean
	private SubjectRepository subjectRepository;

	@MockitoBean
	private OrganizationAdminRepository organizationAdminRepository;

	@MockitoBean
	private JwtDecoder jwtDecoder;

	@Test
	void contextLoads() {
	}

}
