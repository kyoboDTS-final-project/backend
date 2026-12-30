package com.kyobo.backend.api;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.kyobo.backend.api.examcategory.ExamCategoryRepository;
import com.kyobo.backend.api.organization.OrganizationAdminRepository;
import com.kyobo.backend.api.organization.OrganizationRepository;
import com.kyobo.backend.api.subject.SubjectRepository;

@SpringBootTest(properties = "spring.autoconfigure.exclude="
		+ "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,"
		+ "org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration,"
		+ "org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration,"
		+ "org.mybatis.spring.boot.autoconfigure.MybatisAutoConfiguration")
class ApiApplicationTests {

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

	@Test
	void contextLoads() {
	}
}
