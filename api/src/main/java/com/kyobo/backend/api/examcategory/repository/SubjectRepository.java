package com.kyobo.backend.api.examcategory.repository;

import com.kyobo.backend.api.examcategory.domain.Subject;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface SubjectRepository extends JpaRepository<Subject, Long> {
    Optional<Subject> findByIdAndExamCategoryIdAndDeletedFalse(Long id, Long examCategoryId);
}