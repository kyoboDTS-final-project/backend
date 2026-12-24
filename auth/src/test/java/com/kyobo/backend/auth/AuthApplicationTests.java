package com.kyobo.backend.auth;

import com.kyobo.backend.auth.account.AdminAccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.kyobo.backend.auth.verification.EmailVerificationRepository;
import com.kyobo.backend.auth.account.AdminRepository;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(properties = "spring.autoconfigure.exclude="
		+ "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,"
		+ "org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration,"
		+ "org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration")
class AuthApplicationTests {

    @MockitoBean
    AdminAccountRepository adminAccountRepository;
	@MockitoBean
	EmailVerificationRepository emailVerificationRepository;
    @MockitoBean
    AdminRepository adminRepository;

	@Test
	void contextLoads() {
	}

}
