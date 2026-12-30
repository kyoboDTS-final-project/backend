package com.kyobo.backend.api.subject;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "subjects")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Subject {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "subject_id")
    private Long id;

    @Column(name = "exam_category_id", nullable = false)
    private Long examCategoryId;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "display_order", nullable = false)
    private short displayOrder;

    @Column(name = "is_archived", nullable = false)
    private boolean archived = false;

    @Column(name = "is_deleted", nullable = false)
    private boolean deleted;

    public Subject(Long examCategoryId, String name, short displayOrder) {
        this.examCategoryId = examCategoryId;
        this.name = name;
        this.displayOrder = displayOrder;
        this.deleted = false;
    }

    public void rename(String newName) {
        this.name = newName;
    }

    public void markDeleted() {
        this.deleted = true;
    }
}
