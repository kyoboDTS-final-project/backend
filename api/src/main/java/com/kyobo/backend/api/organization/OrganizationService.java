package com.kyobo.backend.api.organization;

import java.time.Instant;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OrganizationService {

	private final OrganizationRepository repository;
	private final PasswordEncoder passwordEncoder;

	public Organization create(String name, String password, Integer adminId) {
		String trimmedName = name.trim();

		try {
			return repository.save(new Organization(trimmedName, passwordEncoder.encode(password), Instant.now(), adminId));
		} catch (DataIntegrityViolationException ex) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 사용중인 조직명입니다");
		}
	}

	public void checkPassword(Integer organizationId, String password) {
		Organization organization = repository.findById(organizationId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "존재하지 않는 조직입니다"));

		if (!passwordEncoder.matches(password, organization.getPassword())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "비밀번호가 일치하지 않습니다");
		}
	}

	@Transactional
	public void updatePassword(Integer organizationId, String password) {
		if (!repository.existsById(organizationId)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "존재하지 않는 조직입니다");
		}

		repository.updatePassword(organizationId, passwordEncoder.encode(password), Instant.now());
	}
}
