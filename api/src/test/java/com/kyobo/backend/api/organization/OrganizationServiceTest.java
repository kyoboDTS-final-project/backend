package com.kyobo.backend.api.organization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class OrganizationServiceTest {

	@Mock
	private OrganizationRepository repository;
	@Mock
	private OrganizationAdminRepository organizationAdminRepository;
	@Mock
	private PasswordEncoder passwordEncoder;

	private OrganizationService service;

	@BeforeEach
	void setUp() {
		service = new OrganizationService(repository, organizationAdminRepository, passwordEncoder);
	}

	@Test
	void create_savesOrganizationAndAdminRelation() {
		when(passwordEncoder.encode("password1")).thenReturn("{bcrypt}hash");
		when(repository.save(any(Organization.class))).thenAnswer(invocation -> {
			Organization organization = invocation.getArgument(0);
			ReflectionTestUtils.setField(organization, "organizationId", 7L);
			return organization;
		});

		Organization created = service.create("  교보  ", "password1", 3L);

		assertThat(created.getOrganizationId()).isEqualTo(7L);
		assertThat(created.getName()).isEqualTo("교보");
		assertThat(created.getPassword()).isEqualTo("{bcrypt}hash");
		assertThat(created.getSuperAdminId()).isEqualTo(3L);

		ArgumentCaptor<OrganizationAdmin> relation = ArgumentCaptor.forClass(OrganizationAdmin.class);
		verify(organizationAdminRepository).save(relation.capture());
		assertThat(relation.getValue().getOrganizationId()).isEqualTo(7L);
		assertThat(relation.getValue().getAdminId()).isEqualTo(3L);
	}

	@Test
	void create_mapsIntegrityViolationToServerError() {
		when(passwordEncoder.encode("password1")).thenReturn("{bcrypt}hash");
		when(repository.save(any(Organization.class))).thenThrow(new DataIntegrityViolationException("unique"));

		assertThatThrownBy(() -> service.create("교보", "password1", 1L))
				.isInstanceOf(ResponseStatusException.class)
				.extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
				.isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
		verify(organizationAdminRepository, never()).save(any());
	}
}
