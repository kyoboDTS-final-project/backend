package com.kyobo.backend.api;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import org.springframework.security.oauth2.jwt.JwtDecoder;

import com.kyobo.backend.api.organization.OrganizationAdminRepository;
import com.kyobo.backend.api.organization.OrganizationRepository;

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
	JwtDecoder jwtDecoder;

	@Test
	void contextLoads() {
	}

}
