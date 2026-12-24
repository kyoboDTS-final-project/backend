package com.kyobo.backend.api.examcategory.service;

import com.kyobo.backend.api.examcategory.domain.Subject;
import com.kyobo.backend.api.examcategory.repository.ExamCategoryRepository;
import com.kyobo.backend.api.examcategory.repository.SubjectRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SubjectService {

    private final ExamCategoryRepository examCategoryRepository;
    private final SubjectRepository subjectRepository;

    public SubjectService(
            ExamCategoryRepository examCategoryRepository,
            SubjectRepository subjectRepository
    ) {
        this.examCategoryRepository = examCategoryRepository;
        this.subjectRepository = subjectRepository;
    }

    public Subject create(Long orgId, Long examCategoryId, String name, short displayOrder) {
        if (!examCategoryRepository.existsByIdAndOrgIdAndDeletedFalse(examCategoryId, orgId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "시험 분류를 찾을 수 없습니다.");
        }

        Subject subject = new Subject(examCategoryId, name, displayOrder);
        return subjectRepository.save(subject);
    }

    @Transactional
    public Subject rename(Long orgId, Long examCategoryId, Long subjectId, String newName) {
        if (!examCategoryRepository.existsByIdAndOrgIdAndDeletedFalse(examCategoryId, orgId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "시험 분류를 찾을 수 없습니다.");
        }

        Subject subject = subjectRepository
                .findByIdAndExamCategoryIdAndDeletedFalse(subjectId, examCategoryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "세부 과목을 찾을 수 없습니다."));

        subject.rename(newName);
        return subject;
    }

    @Transactional
    public void delete(Long orgId, Long examCategoryId, Long subjectId) {
        if (!examCategoryRepository.existsByIdAndOrgIdAndDeletedFalse(examCategoryId, orgId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "시험 분류를 찾을 수 없습니다.");
        }

        Subject subject = subjectRepository
                .findByIdAndExamCategoryIdAndDeletedFalse(subjectId, examCategoryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "세부 과목을 찾을 수 없습니다."));

        subject.markDeleted();
    }
}