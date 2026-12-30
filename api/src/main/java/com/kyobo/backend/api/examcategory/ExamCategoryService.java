package com.kyobo.backend.api.examcategory;

import com.kyobo.backend.api.organization.OrganizationAdminRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ExamCategoryService {

    private static final String FORBIDDEN_ORG = "이 조직에 대한 권한이 없습니다";

    private final ExamCategoryRepository examCategoryRepository;
    private final OrganizationAdminRepository organizationAdminRepository;

    @Transactional(readOnly = true)
    public List<ExamCategoryListItem> findAll(Long orgId, Long adminId) {
        requireOrgAdmin(orgId, adminId);
        return examCategoryRepository.findActiveListByOrgId(orgId);
    }

    public ExamCategory create(Long orgId, String name, Long adminId) {
        requireOrgAdmin(orgId, adminId);
        ExamCategory category = new ExamCategory(orgId, name);
        return examCategoryRepository.save(category);
    }

    @Transactional
    public ExamCategory rename(Long orgId, Long examCategoryId, String newName, Long adminId) {
        requireOrgAdmin(orgId, adminId);
        ExamCategory category = examCategoryRepository
                .findByIdAndOrgIdAndDeletedFalse(examCategoryId, orgId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "시험 분류를 찾을 수 없습니다."));

        category.rename(newName);
        return category;
    }

    @Transactional
    public void delete(Long orgId, Long examCategoryId, Long adminId) {
        requireOrgAdmin(orgId, adminId);
        ExamCategory category = examCategoryRepository
                .findByIdAndOrgIdAndDeletedFalse(examCategoryId, orgId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "시험 분류를 찾을 수 없습니다."));

        category.markDeleted();
    }

    private void requireOrgAdmin(Long orgId, Long adminId) {
        if (adminId == null
                || !organizationAdminRepository.existsByOrganizationIdAndAdminId(orgId, adminId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, FORBIDDEN_ORG);
        }
    }
}
