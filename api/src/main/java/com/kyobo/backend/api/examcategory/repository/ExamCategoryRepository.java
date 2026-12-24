package com.kyobo.backend.api.examcategory.repository;

import com.kyobo.backend.api.examcategory.domain.ExamCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ExamCategoryRepository extends JpaRepository<ExamCategory, Long> {
    boolean existsByIdAndOrgIdAndDeletedFalse(Long id, Long orgId);
    Optional<ExamCategory> findByIdAndOrgIdAndDeletedFalse(Long id, Long orgId);
}
