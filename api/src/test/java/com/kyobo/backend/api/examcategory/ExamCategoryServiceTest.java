package com.kyobo.backend.api.examcategory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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

	private ExamCategoryService service;

	@BeforeEach
	void setUp() {
		service = new ExamCategoryService(repository);
	}

	@Test
	void create_savesOrgIdAndName() {
		when(repository.save(any(ExamCategory.class))).thenAnswer(invocation -> {
			ExamCategory category = invocation.getArgument(0);
			ReflectionTestUtils.setField(category, "id", 7L);
			return category;
		});

		ExamCategory created = service.create(3L, "정보처리기사");

		assertThat(created.getId()).isEqualTo(7L);
		ArgumentCaptor<ExamCategory> saved = ArgumentCaptor.forClass(ExamCategory.class);
		verify(repository).save(saved.capture());
		assertThat(saved.getValue()).hasFieldOrPropertyWithValue("orgId", 3L)
				.hasFieldOrPropertyWithValue("name", "정보처리기사")
				.hasFieldOrPropertyWithValue("deleted", false);
	}

	@Test
	void rename_keepsIdAndChangesName() {
		ExamCategory category = category(7L, 3L, "이전 이름");
		when(repository.findByIdAndOrgIdAndDeletedFalse(7L, 3L)).thenReturn(Optional.of(category));

		ExamCategory renamed = service.rename(3L, 7L, "새 이름");

		assertThat(renamed).isSameAs(category);
		assertThat(renamed.getId()).isEqualTo(7L);
		assertThat(renamed).hasFieldOrPropertyWithValue("name", "새 이름")
				.hasFieldOrPropertyWithValue("orgId", 3L);
	}

	@Test
	void rename_returnsNotFoundWhenCategoryMissing() {
		when(repository.findByIdAndOrgIdAndDeletedFalse(99L, 3L)).thenReturn(Optional.empty());

		assertNotFound(() -> service.rename(3L, 99L, "새 이름"));
	}

	@Test
	void rename_returnsNotFoundForOtherOrganization() {
		// 분류 7은 조직 3의 것이라 조직 4로 조회하면 결과가 없다.
		when(repository.findByIdAndOrgIdAndDeletedFalse(7L, 4L)).thenReturn(Optional.empty());

		assertNotFound(() -> service.rename(4L, 7L, "새 이름"));
		verify(repository).findByIdAndOrgIdAndDeletedFalse(7L, 4L);
	}

	@Test
	void delete_marksDeleted() {
		ExamCategory category = category(7L, 3L, "정보처리기사");
		when(repository.findByIdAndDeletedFalse(7L)).thenReturn(Optional.of(category));

		service.delete(7L);

		assertThat(category).hasFieldOrPropertyWithValue("deleted", true);
	}

	@Test
	void delete_returnsNotFoundWhenAlreadyDeleted() {
		ExamCategory category = category(7L, 3L, "정보처리기사");
		when(repository.findByIdAndDeletedFalse(7L)).thenAnswer(invocation -> findIfNotDeleted(category));
		service.delete(7L);

		assertNotFound(() -> service.delete(7L));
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
}
