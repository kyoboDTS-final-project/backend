package com.kyobo.backend.api.examcategory;

import static org.assertj.core.api.Assertions.assertThat;

import com.kyobo.backend.api.subject.Subject;
import com.kyobo.backend.api.subject.SubjectRepository;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;

class ExamCategoryLookupRepositoryTest {

    private static SessionFactory sessionFactory;

    @BeforeAll
    static void setUpDatabase() {
        sessionFactory = new Configuration()
                .addAnnotatedClass(ExamCategory.class)
                .addAnnotatedClass(Subject.class)
                .setProperty("jakarta.persistence.jdbc.url", "jdbc:h2:mem:exam_category_lookup;MODE=PostgreSQL")
                .setProperty("jakarta.persistence.jdbc.user", "sa")
                .setProperty("hibernate.hbm2ddl.auto", "create-drop")
                .buildSessionFactory();
    }

    @AfterAll
    static void closeDatabase() {
        if (sessionFactory != null) {
            sessionFactory.close();
        }
    }

    @Test
    void findsCategoriesForOneOrganizationAndCountsOnlyActiveSubjects() {
        sessionFactory.inTransaction(session -> {
            ExamCategory category = persistCategory(session, 11L, "컴활", false);
            ExamCategory emptyCategory = persistCategory(session, 11L, "전산회계", false);
            ExamCategory deletedCategory = persistCategory(session, 11L, "삭제된 분류", true);
            ExamCategory otherOrgCategory = persistCategory(session, 12L, "다른 조직", false);
            persistSubject(session, category, "계산작업", (short) 2, false);
            persistSubject(session, category, "분석작업", (short) 3, true);
            persistSubject(session, deletedCategory, "삭제된 분류의 과목", (short) 1, false);
            persistSubject(session, otherOrgCategory, "다른 조직 과목", (short) 1, false);

            ExamCategoryRepository repository =
                    new JpaRepositoryFactory(session).getRepository(ExamCategoryRepository.class);

            assertThat(repository.findActiveListByOrgId(11L)).containsExactly(
                    new ExamCategoryListItem(category.getId(), "컴활", 1L),
                    new ExamCategoryListItem(emptyCategory.getId(), "전산회계", 0L));
            assertThat(repository.findActiveListByOrgId(99L)).isEmpty();
        });
    }

    @Test
    void findsOnlyActiveSubjectsInSelectedCategoryAndOrdersByDisplayOrderThenId() {
        sessionFactory.inTransaction(session -> {
            ExamCategory category = persistCategory(session, 21L, "컴활", false);
            ExamCategory otherCategory = persistCategory(session, 21L, "정보처리기사", false);
            Subject later = persistSubject(session, category, "계산작업", (short) 2, false);
            Subject first = persistSubject(session, category, "기본작업", (short) 1, false);
            Subject second = persistSubject(session, category, "분석작업", (short) 1, false);
            persistSubject(session, category, "삭제된 과목", (short) 1, true);
            persistSubject(session, otherCategory, "다른 분류의 과목", (short) 1, false);

            SubjectRepository repository = new JpaRepositoryFactory(session).getRepository(SubjectRepository.class);

            assertThat(repository.findAllByExamCategoryIdAndDeletedFalseOrderByDisplayOrderAscIdAsc(category.getId()))
                    .extracting(Subject::getId)
                    .containsExactly(first.getId(), second.getId(), later.getId());
        });
    }

    private static ExamCategory persistCategory(Session session, Long orgId, String name, boolean deleted) {
        ExamCategory category = new ExamCategory(orgId, name);
        if (deleted) {
            category.markDeleted();
        }
        session.persist(category);
        return category;
    }

    private static Subject persistSubject(
            Session session, ExamCategory category, String name, short displayOrder, boolean deleted) {
        Subject subject = new Subject(category.getId(), name, displayOrder);
        if (deleted) {
            subject.markDeleted();
        }
        session.persist(subject);
        return subject;
    }
}
