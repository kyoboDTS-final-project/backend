package com.kyobo.backend.api.examcategory.service;

import com.kyobo.backend.api.examcategory.domain.ExamCategory;
import com.kyobo.backend.api.examcategory.repository.ExamCategoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ExamCategoryService {

    private final ExamCategoryRepository examCategoryRepository;

    public ExamCategoryService(ExamCategoryRepository examCategoryRepository) {
        this.examCategoryRepository = examCategoryRepository;
    }

    public ExamCategory create(Long orgId, String name) {
        ExamCategory category = new ExamCategory(orgId, name);
        return examCategoryRepository.save(category);
    }

    @Transactional
    public ExamCategory rename(Long orgId, Long examCategoryId, String newName) {
        ExamCategory category = examCategoryRepository
                .findByIdAndOrgIdAndDeletedFalse(examCategoryId, orgId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "시험 분류를 찾을 수 없습니다."));

        category.rename(newName);
        return category;
    }
    @Transactional
    public void delete(Long orgId, Long examCategoryId) {
        ExamCategory category = examCategoryRepository
                .findByIdAndOrgIdAndDeletedFalse(examCategoryId, orgId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "시험 분류를 찾을 수 없습니다."));

        category.markDeleted();
    }
}