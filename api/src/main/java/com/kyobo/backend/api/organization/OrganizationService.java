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

	// TODO: encrypt password
	// TODO: admin id
	public Organization create(String name, String password) {
		String trimmedName = name.trim();
		PasswordEncoder encoder = new PasswordEncoder();

		try {
			return repository.save(new Organization(trimmedName, encoder.encode(password), Instant.now()));
		} catch (DataIntegrityViolationException ex) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "조직면 겹쳐도 되게 기획 수정됨");
		}
	}
}
