package com.kyobo.backend.api.subject;

import com.kyobo.backend.api.examcategory.ExamCategory;
import com.kyobo.backend.api.examcategory.ExamCategoryRepository;
import com.kyobo.backend.api.organization.OrganizationAdminRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SubjectService {

    private static final String FORBIDDEN_ORG = "이 조직에 대한 권한이 없습니다";

    private final ExamCategoryRepository examCategoryRepository;
    private final SubjectRepository subjectRepository;
    private final OrganizationAdminRepository organizationAdminRepository;

    @Transactional(readOnly = true)
    public List<Subject> findAll(Long examCategoryId, Long adminId) {
        ExamCategory category = examCategoryRepository.findById(examCategoryId)
                .filter(candidate -> !candidate.isDeleted())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "시험 분류를 찾을 수 없습니다."));
        requireOrgAdmin(category.getOrgId(), adminId);
        return subjectRepository.findAllByExamCategoryIdAndDeletedFalseOrderByDisplayOrderAscIdAsc(examCategoryId);
    }

    public Subject create(Long orgId, Long examCategoryId, String name, short displayOrder, Long adminId) {
        requireOrgAdmin(orgId, adminId);
        if (!examCategoryRepository.existsByIdAndOrgIdAndDeletedFalse(examCategoryId, orgId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "시험 분류를 찾을 수 없습니다.");
        }

        Subject subject = new Subject(examCategoryId, name, displayOrder);
        return subjectRepository.save(subject);
    }

    @Transactional
    public Subject rename(Long orgId, Long subjectId, String newName, Long adminId) {
        requireOrgAdmin(orgId, adminId);
        Subject subject = subjectRepository
                .findByIdAndDeletedFalse(subjectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "세부 과목을 찾을 수 없습니다."));

        if (!examCategoryRepository.existsByIdAndOrgIdAndDeletedFalse(subject.getExamCategoryId(), orgId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "시험 분류를 찾을 수 없습니다.");
        }

        subject.rename(newName);
        return subject;
    }

    @Transactional
    public void delete(Long orgId, Long subjectId, Long adminId) {
        requireOrgAdmin(orgId, adminId);
        Subject subject = subjectRepository
                .findByIdAndDeletedFalse(subjectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "세부 과목을 찾을 수 없습니다."));

        if (!examCategoryRepository.existsByIdAndOrgIdAndDeletedFalse(subject.getExamCategoryId(), orgId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "시험 분류를 찾을 수 없습니다.");
        }

        subject.markDeleted();
    }

    private void requireOrgAdmin(Long orgId, Long adminId) {
        if (adminId == null
                || !organizationAdminRepository.existsByOrganizationIdAndAdminId(orgId, adminId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, FORBIDDEN_ORG);
        }
    }
}
