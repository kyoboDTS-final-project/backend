package com.kyobo.backend.api.organization;

import java.time.Instant;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.crypto.password.PasswordEncoder;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OrganizationService {

	private final OrganizationRepository repository;
	private final OrganizationAdminRepository organizationAdminRepository;
	private final PasswordEncoder passwordEncoder;

	// TODO: admin id — 토큰의 admin_id 또는 sub를 super_admin_id에 넣는다.
	@Transactional
	public Organization create(String name, String password, Long adminId) {
		String trimmedName = name.trim();

		try {
			Organization organization = repository
					.save(new Organization(trimmedName, passwordEncoder.encode(password), Instant.now(), adminId));
			organizationAdminRepository.save(new OrganizationAdmin(organization.getOrganizationId(), adminId));
			return organization;
		} catch (DataIntegrityViolationException ex) {
			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "조직 생성에 실패했습니다");
		}
	}
}
