package com.kyobo.backend.api.examcategory;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ExamCategoryRepository extends JpaRepository<ExamCategory, Long> {
    boolean existsByIdAndOrgIdAndDeletedFalse(Long id, Long orgId);
    Optional<ExamCategory> findByIdAndOrgIdAndDeletedFalse(Long id, Long orgId);
    @Query("""
            select new com.kyobo.backend.api.examcategory.ExamCategoryListItem(
                category.id, category.name, count(subject.id))
            from ExamCategory category
            left join Subject subject on subject.examCategoryId = category.id and subject.deleted = false
            where category.orgId = :orgId and category.deleted = false
            group by category.id, category.name
            order by category.id
            """)
    List<ExamCategoryListItem> findActiveListByOrgId(@Param("orgId") Long orgId);
}
