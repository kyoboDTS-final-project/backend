package com.kyobo.backend.api.subject;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubjectRepository extends JpaRepository<Subject, Long> {
    Optional<Subject> findByIdAndDeletedFalse(Long id);
    List<Subject> findAllByExamCategoryIdAndDeletedFalseOrderByDisplayOrderAscIdAsc(Long examCategoryId);
}
