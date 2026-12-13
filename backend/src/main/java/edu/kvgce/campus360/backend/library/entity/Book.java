package edu.kvgce.campus360.backend.library.entity;

import edu.kvgce.campus360.backend.institution.entity.College;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "books")
public class Book {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "college_id", nullable = false)
    private College college;

    @Column(length = 32)
    private String isbn;

    @Column(nullable = false, length = 300)
    private String title;

    @Column(nullable = false, length = 255)
    private String author;

    @Column(length = 200)
    private String publisher;

    @Column(length = 64)
    private String edition;

    @Column(name = "department_id")
    private Long departmentId;

    @Column(name = "subject_category", length = 120)
    private String subjectCategory;

    @Column(name = "is_digital", nullable = false)
    private boolean digital = false;

    @Column(name = "digital_resource_url", length = 500)
    private String digitalResourceUrl;

    public Long getId() { return id; }
    public College getCollege() { return college; }
    public void setCollege(College college) { this.college = college; }
    public String getIsbn() { return isbn; }
    public void setIsbn(String isbn) { this.isbn = isbn; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }
    public String getPublisher() { return publisher; }
    public void setPublisher(String publisher) { this.publisher = publisher; }
    public String getEdition() { return edition; }
    public void setEdition(String edition) { this.edition = edition; }
    public Long getDepartmentId() { return departmentId; }
    public void setDepartmentId(Long departmentId) { this.departmentId = departmentId; }
    public String getSubjectCategory() { return subjectCategory; }
    public void setSubjectCategory(String subjectCategory) { this.subjectCategory = subjectCategory; }
    public boolean isDigital() { return digital; }
    public void setDigital(boolean digital) { this.digital = digital; }
    public String getDigitalResourceUrl() { return digitalResourceUrl; }
    public void setDigitalResourceUrl(String digitalResourceUrl) { this.digitalResourceUrl = digitalResourceUrl; }
}
