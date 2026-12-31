package com.kyobo.backend.api.subject;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kyobo.backend.api.examcategory.ExamCategory;
import com.kyobo.backend.api.examcategory.ExamCategoryRepository;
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
class SubjectServiceTest {

	@Mock
	private ExamCategoryRepository examCategoryRepository;
	@Mock
	private SubjectRepository subjectRepository;
	@Mock
	private OrganizationAdminRepository organizationAdminRepository;

	private SubjectService service;

	@BeforeEach
	void setUp() {
		service = new SubjectService(examCategoryRepository, subjectRepository, organizationAdminRepository);
	}

	@Test
	void findAll_returnsSubjectsAfterCheckingCategoryOrganization() {
		Subject subject = subject(11L, 7L, "데이터베이스", (short) 2);
		when(examCategoryRepository.findById(7L))
				.thenReturn(Optional.of(new ExamCategory(3L, "정보처리기사")));
		when(organizationAdminRepository.existsByOrganizationIdAndAdminId(3L, 1L)).thenReturn(true);
		when(subjectRepository.findAllByExamCategoryIdAndDeletedFalseOrderByDisplayOrderAscIdAsc(7L))
				.thenReturn(List.of(subject));

		assertThat(service.findAll(7L, 1L)).containsExactly(subject);
	}

	@Test
	void findAll_rejectsNonMemberBeforeReadingSubjects() {
		when(examCategoryRepository.findById(7L))
				.thenReturn(Optional.of(new ExamCategory(3L, "정보처리기사")));

		assertForbidden(() -> service.findAll(7L, 1L));
		verify(subjectRepository, never()).findAllByExamCategoryIdAndDeletedFalseOrderByDisplayOrderAscIdAsc(7L);
	}

	@Test
	void findAll_rejectsMissingAdminIdWithoutCheckingMembership() {
		when(examCategoryRepository.findById(7L))
				.thenReturn(Optional.of(new ExamCategory(3L, "정보처리기사")));

		assertForbidden(() -> service.findAll(7L, null));
		verify(organizationAdminRepository, never()).existsByOrganizationIdAndAdminId(3L, null);
		verify(subjectRepository, never()).findAllByExamCategoryIdAndDeletedFalseOrderByDisplayOrderAscIdAsc(7L);
	}

	@Test
	void findAll_returnsNotFoundWhenCategoryDoesNotExist() {
		when(examCategoryRepository.findById(7L)).thenReturn(Optional.empty());

		assertNotFound(() -> service.findAll(7L, 1L), "시험 분류를 찾을 수 없습니다.");
		verify(subjectRepository, never()).findAllByExamCategoryIdAndDeletedFalseOrderByDisplayOrderAscIdAsc(7L);
	}

	@Test
	void findAll_returnsNotFoundWhenCategoryIsDeleted() {
		ExamCategory category = new ExamCategory(3L, "정보처리기사");
		category.markDeleted();
		when(examCategoryRepository.findById(7L)).thenReturn(Optional.of(category));

		assertNotFound(() -> service.findAll(7L, 1L), "시험 분류를 찾을 수 없습니다.");
		verify(subjectRepository, never()).findAllByExamCategoryIdAndDeletedFalseOrderByDisplayOrderAscIdAsc(7L);
	}

	@Test
	void create_savesNameAndDisplayOrderWhenAdminBelongsToOrg() {
		when(organizationAdminRepository.existsByOrganizationIdAndAdminId(3L, 1L)).thenReturn(true);
		when(examCategoryRepository.existsByIdAndOrgIdAndDeletedFalse(7L, 3L)).thenReturn(true);
		when(subjectRepository.save(any(Subject.class))).thenAnswer(invocation -> {
			Subject subject = invocation.getArgument(0);
			ReflectionTestUtils.setField(subject, "id", 11L);
			return subject;
		});

		Subject created = service.create(3L, 7L, "데이터베이스", (short) 2, 1L);

		assertThat(created.getId()).isEqualTo(11L);
		ArgumentCaptor<Subject> saved = ArgumentCaptor.forClass(Subject.class);
		verify(subjectRepository).save(saved.capture());
		assertThat(saved.getValue().getExamCategoryId()).isEqualTo(7L);
		assertThat(saved.getValue().getName()).isEqualTo("데이터베이스");
		assertThat(saved.getValue().getDisplayOrder()).isEqualTo((short) 2);
		assertThat(saved.getValue()).hasFieldOrPropertyWithValue("deleted", false);
	}

	@Test
	void create_returnsForbiddenWithoutSavingWhenAdminNotInOrg() {
		when(organizationAdminRepository.existsByOrganizationIdAndAdminId(3L, 1L)).thenReturn(false);

		assertForbidden(() -> service.create(3L, 7L, "데이터베이스", (short) 1, 1L));
		verify(subjectRepository, never()).save(any(Subject.class));
		verify(examCategoryRepository, never()).existsByIdAndOrgIdAndDeletedFalse(7L, 3L);
	}

	@Test
	void create_returnsNotFoundWithoutSavingWhenCategoryMissing() {
		when(organizationAdminRepository.existsByOrganizationIdAndAdminId(3L, 1L)).thenReturn(true);
		when(examCategoryRepository.existsByIdAndOrgIdAndDeletedFalse(99L, 3L)).thenReturn(false);

		assertNotFound(() -> service.create(3L, 99L, "데이터베이스", (short) 1, 1L), "시험 분류를 찾을 수 없습니다.");
		verify(subjectRepository, never()).save(any(Subject.class));
	}

	@Test
	void rename_changesNameAndKeepsDisplayOrder() {
		Subject subject = subject(11L, 7L, "이전 이름", (short) 2);
		when(organizationAdminRepository.existsByOrganizationIdAndAdminId(3L, 1L)).thenReturn(true);
		when(subjectRepository.findByIdAndDeletedFalse(11L)).thenReturn(Optional.of(subject));
		when(examCategoryRepository.existsByIdAndOrgIdAndDeletedFalse(7L, 3L)).thenReturn(true);

		Subject renamed = service.rename(3L, 11L, "새 이름", 1L);

		assertThat(renamed).isSameAs(subject);
		assertThat(renamed.getId()).isEqualTo(11L);
		assertThat(renamed.getExamCategoryId()).isEqualTo(7L);
		assertThat(renamed.getName()).isEqualTo("새 이름");
		assertThat(renamed.getDisplayOrder()).isEqualTo((short) 2);
	}

	@Test
	void rename_returnsForbiddenBeforeLookupWhenAdminNotInOrg() {
		when(organizationAdminRepository.existsByOrganizationIdAndAdminId(3L, 1L)).thenReturn(false);

		assertForbidden(() -> service.rename(3L, 11L, "새 이름", 1L));
		verify(subjectRepository, never()).findByIdAndDeletedFalse(11L);
	}

	@Test
	void rename_returnsNotFoundWhenSubjectMissing() {
		when(organizationAdminRepository.existsByOrganizationIdAndAdminId(3L, 1L)).thenReturn(true);
		when(subjectRepository.findByIdAndDeletedFalse(99L)).thenReturn(Optional.empty());

		assertNotFound(() -> service.rename(3L, 99L, "새 이름", 1L), "세부 과목을 찾을 수 없습니다.");
	}

	@Test
	void rename_returnsNotFoundWhenCategoryDeleted() {
		Subject subject = subject(11L, 7L, "이전 이름", (short) 2);
		when(organizationAdminRepository.existsByOrganizationIdAndAdminId(3L, 1L)).thenReturn(true);
		when(subjectRepository.findByIdAndDeletedFalse(11L)).thenReturn(Optional.of(subject));
		when(examCategoryRepository.existsByIdAndOrgIdAndDeletedFalse(7L, 3L)).thenReturn(false);

		assertNotFound(() -> service.rename(3L, 11L, "새 이름", 1L), "시험 분류를 찾을 수 없습니다.");
	}

	@Test
	void delete_marksDeletedWhenAdminBelongsToOrg() {
		Subject subject = subject(11L, 7L, "데이터베이스", (short) 2);
		when(organizationAdminRepository.existsByOrganizationIdAndAdminId(3L, 1L)).thenReturn(true);
		when(subjectRepository.findByIdAndDeletedFalse(11L)).thenReturn(Optional.of(subject));
		when(examCategoryRepository.existsByIdAndOrgIdAndDeletedFalse(7L, 3L)).thenReturn(true);

		service.delete(3L, 11L, 1L);

		assertThat(subject).hasFieldOrPropertyWithValue("deleted", true);
	}

	@Test
	void delete_returnsForbiddenBeforeLookupWhenAdminNotInOrg() {
		when(organizationAdminRepository.existsByOrganizationIdAndAdminId(3L, 1L)).thenReturn(false);

		assertForbidden(() -> service.delete(3L, 11L, 1L));
		verify(subjectRepository, never()).findByIdAndDeletedFalse(11L);
	}

	@Test
	void delete_returnsNotFoundWhenAlreadyDeleted() {
		Subject subject = subject(11L, 7L, "데이터베이스", (short) 2);
		when(organizationAdminRepository.existsByOrganizationIdAndAdminId(3L, 1L)).thenReturn(true);
		when(subjectRepository.findByIdAndDeletedFalse(11L)).thenAnswer(invocation -> findIfNotDeleted(subject));
		when(examCategoryRepository.existsByIdAndOrgIdAndDeletedFalse(7L, 3L)).thenReturn(true);
		service.delete(3L, 11L, 1L);

		assertNotFound(() -> service.delete(3L, 11L, 1L), "세부 과목을 찾을 수 없습니다.");
	}

	@Test
	void delete_returnsNotFoundWhenCategoryDeleted() {
		Subject subject = subject(11L, 7L, "데이터베이스", (short) 2);
		when(organizationAdminRepository.existsByOrganizationIdAndAdminId(3L, 1L)).thenReturn(true);
		when(subjectRepository.findByIdAndDeletedFalse(11L)).thenReturn(Optional.of(subject));
		when(examCategoryRepository.existsByIdAndOrgIdAndDeletedFalse(7L, 3L)).thenReturn(false);

		assertNotFound(() -> service.delete(3L, 11L, 1L), "시험 분류를 찾을 수 없습니다.");
		assertThat(subject).hasFieldOrPropertyWithValue("deleted", false);
	}

	private static Subject subject(Long id, Long examCategoryId, String name, short displayOrder) {
		Subject subject = new Subject(examCategoryId, name, displayOrder);
		ReflectionTestUtils.setField(subject, "id", id);
		return subject;
	}

	private static Optional<Subject> findIfNotDeleted(Subject subject) {
		boolean deleted = (boolean) ReflectionTestUtils.getField(subject, "deleted");
		return deleted ? Optional.empty() : Optional.of(subject);
	}

	private static void assertNotFound(ThrowingCallable call, String reason) {
		assertThatThrownBy(call)
				.isInstanceOfSatisfying(ResponseStatusException.class, ex -> {
					assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
					assertThat(ex.getReason()).isEqualTo(reason);
				});
	}

	private static void assertForbidden(ThrowingCallable call) {
		assertThatThrownBy(call)
				.isInstanceOfSatisfying(ResponseStatusException.class, ex -> {
					assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
					assertThat(ex.getReason()).isEqualTo("이 조직에 대한 권한이 없습니다");
				});
	}
}
