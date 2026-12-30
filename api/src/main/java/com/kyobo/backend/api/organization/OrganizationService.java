package com.kyobo.backend.api.organization;

import java.time.Instant;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.kyobo.backend.api.organization.OrganizationController.CreateOrganizationResponse;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OrganizationService {

	private static final String FORBIDDEN_ORG = "이 조직에 대한 권한이 없습니다";

	private final OrganizationRepository repository;
	private final OrganizationAdminRepository organizationAdminRepository;
	private final PasswordEncoder passwordEncoder;

	public List<CreateOrganizationResponse> findAll(Long adminId) {
		if (adminId == null) {
			return List.of();
		}
		return repository.findAllByAdminIdOrderByLastVisitedAtDesc(adminId).stream()
				.map(organization -> new CreateOrganizationResponse(
						organization.getOrganizationId(),
						organization.getName()))
				.toList();
	}

	@Transactional
	public Organization create(String name, String password, Long adminId) {
		if (adminId == null) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, FORBIDDEN_ORG);
		}
		String trimmedName = name.trim();
		if (repository.existsByName(trimmedName)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 사용중인 조직명입니다");
		}

		try {
			Organization organization = repository.save(new Organization(
					trimmedName, passwordEncoder.encode(password), Instant.now(), adminId));
			organizationAdminRepository.save(new OrganizationAdmin(
					organization.getOrganizationId(), adminId, Instant.now()));
			return organization;
		} catch (DataIntegrityViolationException ex) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 사용중인 조직명입니다");
		}
	}

	public void checkPassword(Long organizationId, String password, Long adminId) {
		requireOrgAdmin(organizationId, adminId);
		Organization organization = repository.findById(organizationId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, FORBIDDEN_ORG));

		if (!passwordEncoder.matches(password, organization.getPassword())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "비밀번호가 일치하지 않습니다");
		}
	}

	@Transactional
	public void updatePassword(Long organizationId, String password, Long adminId) {
		requireOrgAdmin(organizationId, adminId);
		repository.updatePassword(organizationId, passwordEncoder.encode(password), Instant.now());
	}

	private void requireOrgAdmin(Long organizationId, Long adminId) {
		if (adminId == null
				|| !organizationAdminRepository.existsByOrganizationIdAndAdminId(organizationId, adminId)) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, FORBIDDEN_ORG);
		}
	}
}
