package com.kyobo.backend.api.examcategory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kyobo.backend.api.organization.OrganizationAdminRepository;
import java.util.List;
import java.util.Optional;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class ExamCategoryServiceTest {

	@Mock
	private ExamCategoryRepository repository;

	@Mock
	private OrganizationAdminRepository organizationAdminRepository;

	private ExamCategoryService service;

	@BeforeEach
	void setUp() {
		service = new ExamCategoryService(repository, organizationAdminRepository);
	}

	@Test
	void findAll_returnsOrgCategoriesForMember() {
		var items = List.of(new ExamCategoryListItem(7L, "정보처리기사", 5L));
		when(organizationAdminRepository.existsByOrganizationIdAndAdminId(3L, 1L)).thenReturn(true);
		when(repository.findActiveListByOrgId(3L)).thenReturn(items);

		assertThat(service.findAll(3L, 1L)).containsExactlyElementsOf(items);
	}

	@Test
	void findAll_rejectsNonMemberBeforeReadingCategories() {
		assertForbidden(() -> service.findAll(3L, 1L));
		verify(repository, never()).findActiveListByOrgId(3L);
	}

	@Test
	void findAll_rejectsMissingAdminIdWithoutCheckingMembership() {
		assertForbidden(() -> service.findAll(3L, null));
		verify(organizationAdminRepository, never()).existsByOrganizationIdAndAdminId(3L, null);
		verify(repository, never()).findActiveListByOrgId(3L);
	}

	@Test
	void create_savesOrgIdAndNameWhenAdminBelongsToOrg() {
		when(organizationAdminRepository.existsByOrganizationIdAndAdminId(3L, 1L)).thenReturn(true);
		when(repository.save(any(ExamCategory.class))).thenAnswer(invocation -> {
			ExamCategory category = invocation.getArgument(0);
			ReflectionTestUtils.setField(category, "id", 7L);
			return category;
		});

		ExamCategory created = service.create(3L, "정보처리기사", 1L);

		assertThat(created.getId()).isEqualTo(7L);
		ArgumentCaptor<ExamCategory> saved = ArgumentCaptor.forClass(ExamCategory.class);
		verify(repository).save(saved.capture());
		assertThat(saved.getValue()).hasFieldOrPropertyWithValue("orgId", 3L)
				.hasFieldOrPropertyWithValue("name", "정보처리기사")
				.hasFieldOrPropertyWithValue("deleted", false);
	}

	@Test
	void create_returnsForbiddenWhenAdminNotInOrg() {
		when(organizationAdminRepository.existsByOrganizationIdAndAdminId(3L, 1L)).thenReturn(false);

		assertForbidden(() -> service.create(3L, "정보처리기사", 1L));
		verify(repository, never()).save(any());
	}

	@Test
	void rename_keepsIdAndChangesName() {
		when(organizationAdminRepository.existsByOrganizationIdAndAdminId(3L, 1L)).thenReturn(true);
		ExamCategory category = category(7L, 3L, "이전 이름");
		when(repository.findByIdAndOrgIdAndDeletedFalse(7L, 3L)).thenReturn(Optional.of(category));

		ExamCategory renamed = service.rename(3L, 7L, "새 이름", 1L);

		assertThat(renamed).isSameAs(category);
		assertThat(renamed.getId()).isEqualTo(7L);
		assertThat(renamed).hasFieldOrPropertyWithValue("name", "새 이름")
				.hasFieldOrPropertyWithValue("orgId", 3L);
	}

	@Test
	void rename_returnsForbiddenBeforeLookupWhenAdminNotInOrg() {
		when(organizationAdminRepository.existsByOrganizationIdAndAdminId(3L, 1L)).thenReturn(false);

		assertForbidden(() -> service.rename(3L, 7L, "새 이름", 1L));
		verify(repository, never()).findByIdAndOrgIdAndDeletedFalse(7L, 3L);
	}

	@Test
	void rename_returnsNotFoundWhenCategoryMissing() {
		when(organizationAdminRepository.existsByOrganizationIdAndAdminId(3L, 1L)).thenReturn(true);
		when(repository.findByIdAndOrgIdAndDeletedFalse(99L, 3L)).thenReturn(Optional.empty());

		assertNotFound(() -> service.rename(3L, 99L, "새 이름", 1L));
	}

	@Test
	void rename_returnsNotFoundForOtherOrganization() {
		when(organizationAdminRepository.existsByOrganizationIdAndAdminId(4L, 1L)).thenReturn(true);
		when(repository.findByIdAndOrgIdAndDeletedFalse(7L, 4L)).thenReturn(Optional.empty());

		assertNotFound(() -> service.rename(4L, 7L, "새 이름", 1L));
		verify(repository).findByIdAndOrgIdAndDeletedFalse(7L, 4L);
	}

	@Test
	void delete_marksDeletedWhenAdminBelongsToOrg() {
		ExamCategory category = category(7L, 3L, "정보처리기사");
		when(organizationAdminRepository.existsByOrganizationIdAndAdminId(3L, 1L)).thenReturn(true);
		when(repository.findByIdAndOrgIdAndDeletedFalse(7L, 3L)).thenReturn(Optional.of(category));

		service.delete(3L, 7L, 1L);

		assertThat(category).hasFieldOrPropertyWithValue("deleted", true);
	}

	@Test
	void delete_returnsForbiddenBeforeLookupWhenAdminNotInOrg() {
		when(organizationAdminRepository.existsByOrganizationIdAndAdminId(3L, 1L)).thenReturn(false);

		assertForbidden(() -> service.delete(3L, 7L, 1L));
		verify(repository, never()).findByIdAndOrgIdAndDeletedFalse(7L, 3L);
	}

	@Test
	void delete_returnsNotFoundWhenAlreadyDeleted() {
		ExamCategory category = category(7L, 3L, "정보처리기사");
		when(organizationAdminRepository.existsByOrganizationIdAndAdminId(3L, 1L)).thenReturn(true);
		when(repository.findByIdAndOrgIdAndDeletedFalse(7L, 3L)).thenAnswer(invocation -> findIfNotDeleted(category));
		service.delete(3L, 7L, 1L);

		assertNotFound(() -> service.delete(3L, 7L, 1L));
	}

	@Test
	void delete_returnsNotFoundForOtherOrganization() {
		when(organizationAdminRepository.existsByOrganizationIdAndAdminId(4L, 1L)).thenReturn(true);
		when(repository.findByIdAndOrgIdAndDeletedFalse(7L, 4L)).thenReturn(Optional.empty());

		assertNotFound(() -> service.delete(4L, 7L, 1L));
		verify(repository).findByIdAndOrgIdAndDeletedFalse(7L, 4L);
	}

	private static ExamCategory category(Long id, Long orgId, String name) {
		ExamCategory category = new ExamCategory(orgId, name);
		ReflectionTestUtils.setField(category, "id", id);
		return category;
	}

	private static Optional<ExamCategory> findIfNotDeleted(ExamCategory category) {
		boolean deleted = (boolean) ReflectionTestUtils.getField(category, "deleted");
		return deleted ? Optional.empty() : Optional.of(category);
	}

	private static void assertNotFound(ThrowingCallable call) {
		assertThatThrownBy(call)
				.isInstanceOf(ResponseStatusException.class)
				.extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
				.isEqualTo(HttpStatus.NOT_FOUND);
	}

	private static void assertForbidden(ThrowingCallable call) {
		assertThatThrownBy(call)
				.isInstanceOf(ResponseStatusException.class)
				.satisfies(ex -> {
					ResponseStatusException status = (ResponseStatusException) ex;
					assertThat(status.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
					assertThat(status.getReason()).isEqualTo("이 조직에 대한 권한이 없습니다");
				});
	}
}
