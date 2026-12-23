package com.kyobo.backend.api.organization;

import java.time.Instant;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OrganizationService {

	private final OrganizationRepository repository;

	// TODO: encrypt password
	// TODO: admin id
	public Organization create(String name, String password) {
		String trimmedName = name.trim();

		try {
			return repository.save(new Organization(trimmedName, password, Instant.now()));
		} catch (DataIntegrityViolationException ex) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 사용중인 조직명입니다");
		}
	}
}
