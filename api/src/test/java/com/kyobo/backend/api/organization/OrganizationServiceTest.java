package com.kyobo.backend.api.organization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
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
	void findAll_returnsEmptyWhenAdminHasNoOrganizations() {
		when(repository.findAllByAdminIdOrderByLastVisitedAtDesc(1L)).thenReturn(List.of());

		assertThat(service.findAll(1L)).isEmpty();
	}

	@Test
	void findAll_mapsJoinedOrganizationsInVisitOrder() {
		Organization newer = new Organization("나중", "secret", Instant.now());
		Organization older = new Organization("먼저", "secret", Instant.now());
		ReflectionTestUtils.setField(newer, "organizationId", 7);
		ReflectionTestUtils.setField(older, "organizationId", 2);
		when(repository.findAllByAdminIdOrderByLastVisitedAtDesc(1L)).thenReturn(List.of(newer, older));

		List<CreateOrganizationResponse> result = service.findAll(1L);

		assertThat(result).containsExactly(
				new CreateOrganizationResponse(7, "나중"),
				new CreateOrganizationResponse(2, "먼저"));
	}

	@Test
	void create_savesTrimmedNameAndReturnsGeneratedId() {
		when(repository.save(any(Organization.class))).thenAnswer(invocation -> {
			Organization organization = invocation.getArgument(0);
			ReflectionTestUtils.setField(organization, "organizationId", 7);
			return organization;
		});

		Organization created = service.create("  교보  ", "password1");

		assertThat(created.getOrganizationId()).isEqualTo(7);
		assertThat(created.getName()).isEqualTo("교보");
		assertThat(created.getPassword()).isEqualTo("password1");
		assertThat(created.getSuperAdminId()).isNull();
		assertThat(created.getCreatedAt()).isBeforeOrEqualTo(Instant.now());

		ArgumentCaptor<Organization> captor = ArgumentCaptor.forClass(Organization.class);
		verify(repository).save(captor.capture());
		assertThat(captor.getValue().getName()).isEqualTo("교보");
	}

	@Test
	void create_mapsUniqueViolationToConflict() {
		when(repository.save(any(Organization.class))).thenThrow(new DataIntegrityViolationException("unique"));

		assertThatThrownBy(() -> service.create("교보", "password1"))
				.isInstanceOf(ResponseStatusException.class)
				.extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
				.isEqualTo(HttpStatus.CONFLICT);
	}
}
