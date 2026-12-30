package com.kyobo.backend.api.organization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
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

import com.kyobo.backend.api.organization.OrganizationController.CreateOrganizationResponse;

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
		ReflectionTestUtils.setField(newer, "organizationId", 7L);
		ReflectionTestUtils.setField(older, "organizationId", 2L);
		when(repository.findAllByAdminIdOrderByLastVisitedAtDesc(1L)).thenReturn(List.of(newer, older));

		List<CreateOrganizationResponse> result = service.findAll(1L);

		assertThat(result).containsExactly(
				new CreateOrganizationResponse(7L, "나중"),
				new CreateOrganizationResponse(2L, "먼저"));
	}

	@Test
	void create_savesTrimmedNameAndAdminRelation() {
		when(repository.existsByName("교보")).thenReturn(false);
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
		assertThat(created.getCreatedAt()).isBeforeOrEqualTo(Instant.now());

		ArgumentCaptor<OrganizationAdmin> relation = ArgumentCaptor.forClass(OrganizationAdmin.class);
		verify(organizationAdminRepository).save(relation.capture());
		assertThat(relation.getValue().getOrganizationId()).isEqualTo(7L);
		assertThat(relation.getValue().getAdminId()).isEqualTo(3L);
	}

	@Test
	void create_returnsConflictWhenNameAlreadyExists() {
		when(repository.existsByName("교보")).thenReturn(true);

		assertThatThrownBy(() -> service.create("교보", "password1", 3L))
				.isInstanceOfSatisfying(ResponseStatusException.class, ex -> {
					assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
					assertThat(ex.getReason()).isEqualTo("이미 사용중인 조직명입니다");
				});
		verify(repository, never()).save(any());
		verify(organizationAdminRepository, never()).save(any());
	}

	@Test
	void create_mapsUniqueViolationToConflict() {
		when(repository.existsByName("교보")).thenReturn(false);
		when(passwordEncoder.encode("password1")).thenReturn("{bcrypt}hash");
		when(repository.save(any(Organization.class))).thenThrow(new DataIntegrityViolationException("unique"));

		assertThatThrownBy(() -> service.create("교보", "password1", 3L))
				.isInstanceOf(ResponseStatusException.class)
				.extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
				.isEqualTo(HttpStatus.CONFLICT);
		verify(organizationAdminRepository, never()).save(any());
	}

	@Test
	void checkPassword_matchesEncodedPasswordWhenAdminBelongsToOrg() {
		when(organizationAdminRepository.existsByOrganizationIdAndAdminId(7L, 1L)).thenReturn(true);
		Organization organization = new Organization("교보", "{bcrypt}hash", Instant.now(), 3L);
		when(repository.findById(7L)).thenReturn(java.util.Optional.of(organization));
		when(passwordEncoder.matches("Password1!", "{bcrypt}hash")).thenReturn(true);

		service.checkPassword(7L, "Password1!", 1L);
	}

	@Test
	void checkPassword_returnsForbiddenWhenAdminNotInOrg() {
		when(organizationAdminRepository.existsByOrganizationIdAndAdminId(7L, 1L)).thenReturn(false);

		assertThatThrownBy(() -> service.checkPassword(7L, "Password1!", 1L))
				.isInstanceOfSatisfying(ResponseStatusException.class, ex -> {
					assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
					assertThat(ex.getReason()).isEqualTo("이 조직에 대한 권한이 없습니다");
				});
		verify(repository, never()).findById(7L);
	}

	@Test
	void updatePassword_encodesNewPasswordWhenAdminBelongsToOrg() {
		when(organizationAdminRepository.existsByOrganizationIdAndAdminId(7L, 1L)).thenReturn(true);
		when(passwordEncoder.encode("Password2!")).thenReturn("{bcrypt}new");

		service.updatePassword(7L, "Password2!", 1L);

		verify(repository).updatePassword(org.mockito.ArgumentMatchers.eq(7L),
				org.mockito.ArgumentMatchers.eq("{bcrypt}new"), any());
		verify(repository, never()).existsById(7L);
	}

	@Test
	void updatePassword_returnsForbiddenWhenAdminNotInOrg() {
		when(organizationAdminRepository.existsByOrganizationIdAndAdminId(7L, 1L)).thenReturn(false);

		assertThatThrownBy(() -> service.updatePassword(7L, "Password2!", 1L))
				.isInstanceOfSatisfying(ResponseStatusException.class, ex -> {
					assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
					assertThat(ex.getReason()).isEqualTo("이 조직에 대한 권한이 없습니다");
				});
		verify(repository, never()).updatePassword(any(), any(), any());
	}
}
